package hosting.play.agent.tunnel;

import hosting.play.agent.api.Pop;
import hosting.play.agent.api.SunException;
import hosting.play.agent.api.Ticket;
import hosting.play.agent.protocol.ErrorCode;
import hosting.play.agent.protocol.Frame;
import hosting.play.agent.protocol.FrameDecoder;
import hosting.play.agent.protocol.FrameEncoder;
import hosting.play.agent.protocol.FrameType;
import hosting.play.agent.protocol.Protocol;
import hosting.play.agent.protocol.message.ErrorMessage;
import hosting.play.agent.protocol.message.GoAway;
import hosting.play.agent.protocol.message.Status;
import hosting.play.agent.protocol.message.Welcome;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.EventLoop;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.handler.timeout.IdleStateHandler;
import java.time.Duration;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import lombok.Getter;
import lombok.experimental.Accessors;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.slf4j.Logger;

/**
 * Keeps a control connection to a single PoP alive, and dials data connections for it
 * @author santio
 */
@Accessors(fluent = true)
final class PopConnection {
    static final String DECODER = "decoder";
    static final String ENCODER = "encoder";

    private static final Duration IDLE_RENEWAL = Protocol.IDLE_CONNECTION_TTL.minusSeconds(30);
    private static final Duration REFILL_DELAY = Duration.ofSeconds(1);
    private static final long MAX_GO_AWAY_DELAY_MILLIS = 5_000;

    @Getter private final TunnelAgent agent;
    @Getter private final Pop pop;
    @Getter private final Logger logger;

    private volatile @Nullable String session;
    private volatile Ticket.@Nullable Target target;
    private @Nullable Channel control;
    private @Nullable ScheduledFuture<?> reconnect;

    private final Set<Channel> idle = new HashSet<>();
    private final Backoff backoff = new Backoff();

    private final EventLoop loop;
    private int poolSize;
    private int dialing;
    private boolean connectedBefore;
    private boolean draining;
    private boolean replaced;
    private boolean closed;

    PopConnection(TunnelAgent agent, Pop pop) {
        this.agent = agent;
        this.pop = pop;
        this.logger = agent.logger();
        this.loop = agent.group().next();
    }

    void start() {
        this.loop.execute(this::connect);
    }

    boolean connected() {
        return this.session != null;
    }

    void close() {
        this.loop.execute(() -> {
            this.closed = true;

            if (this.reconnect != null) this.reconnect.cancel(false);

            final @Nullable Channel channel = this.control;
            this.reset();

            if (channel != null) channel.close();
        });
    }

    void sendStatus(Status status) {
        this.loop.execute(() -> {
            if (this.session == null || this.control == null) return;

            this.control.writeAndFlush(Frame.json(FrameType.STATUS, status));
        });
    }

    private void connect() {
        this.reconnect = null;
        if (this.closed || this.replaced) return;

        this.draining = false;
        this.agent.ticket(this.pop.id()).whenCompleteAsync((ticket, error) -> {
            if (error != null) {
                this.ticketFailed(error);
                return;
            }

            this.target = ticket.pop();
            this.dial(ticket.ticket());
        }, this.loop);
    }

    private void ticketFailed(Throwable error) {
        if (this.closed) return;

        final int status = Objects.requireNonNullElse(SunException.statusOf(error), 0);
        switch (status) {
            case SunException.UNAUTHORIZED -> this.agent.fail(TunnelAgent.TOKEN_INVALID);
            case SunException.SUSPENDED -> this.agent.fail(TunnelAgent.TUNNEL_SUSPENDED);
            case SunException.NOT_FOUND -> {
                this.logger.warn("PoP {} no longer exists, dropping it until the next refresh", this.pop.displayName());
                this.agent.drop(this);
            }
            default -> {
                this.agent.retrying("Failed to request a ticket for PoP " + this.pop.displayName() + ": " + SunException.unwrap(error).getMessage());
                this.retry();
            }
        }
    }

    private void dial(String ticket) {
        if (this.closed) return;

        final ChannelFuture future = this.dialPop(this.loop, () -> new ControlHandler(this, ticket), true);
        final Channel channel = future.channel();
        this.control = channel;

        future.addListener((ChannelFuture result) -> {
            if (result.isSuccess()) return;

            this.agent.retrying("Failed to connect to PoP " + this.pop.displayName() + ": " + result.cause().getMessage());
            this.closed(channel);
        });
    }

    private ChannelFuture dialPop(EventLoopGroup group, Supplier<ChannelHandler> handler, boolean control) {
        final PopTrust trust = Objects.requireNonNull(this.agent.trust(), "PoP trust is not loaded");

        final Ticket.Target target = this.target();
        final String host = target.host();
        final int port = target.port();

        return Sockets.bootstrap(group)
            .handler(new ChannelInitializer<SocketChannel>() {
                @Override
                protected void initChannel(SocketChannel channel) {
                    channel.pipeline().addLast("tls", trust.handler(channel.alloc(), host, port));

                    if (control) {
                        final long timeout = Protocol.IDLE_TIMEOUT.toSeconds();
                        channel.pipeline().addLast("idle", new IdleStateHandler(timeout, 0, 0, TimeUnit.SECONDS));
                    }

                    channel.pipeline()
                        .addLast(DECODER, new FrameDecoder())
                        .addLast(ENCODER, FrameEncoder.INSTANCE)
                        .addLast("handler", handler.get());
                }
            })
            .connect(host, port);
    }

    /**
     * Gets the instance address the current control connection was issued for, falling back to the assigned PoP
     * @return the address to dial
     */
    private Ticket.Target target() {
        final Ticket.@Nullable Target target = this.target;
        if (target != null) return target;

        return new Ticket.Target(this.pop.id(), this.pop.host(), this.pop.port());
    }

    void welcomed(Channel channel, Welcome welcome) {
        if (channel != this.control) return;

        this.session = welcome.session();
        this.backoff.reset();

        final Ticket.Target target = this.target();
        this.logger.info(
            this.connectedBefore ? "Reconnected to PoP {} ({}:{})" : "Connected to PoP {} ({}:{})",
            this.pop.displayName(),
            target.host(),
            target.port()
        );
        this.connectedBefore = true;
        this.agent.connected();

        final @Nullable Status status = this.agent.status();
        if (status != null) channel.writeAndFlush(Frame.json(FrameType.STATUS, status));
    }

    void errored(ErrorMessage error) {
        final @Nullable ErrorCode code = ErrorCode.of(error.code());
        final String name = this.pop.displayName();

        if (code == null) {
            this.logger.warn("PoP {} closed the connection: {}", name, error.message());
            return;
        }

        switch (code) {
            case INVALID_TICKET -> this.logger.info("PoP {} rejected the ticket ({}), reconnecting", name, error.message());
            case UNKNOWN_TUNNEL -> this.agent.fail("The tunnel was deleted or suspended");
            case UNSUPPORTED_VERSION -> this.agent.fail("This version of the agent is no longer supported, please update the plugin");
            case UNAVAILABLE -> this.logger.info("PoP {} is unavailable ({}), retrying later", name, error.message());
            case REPLACED -> {
                this.replaced = true;
                this.logger.warn("Another server using the same tunnel token took over the connection to PoP {}, every server needs its own tunnel", name);
            }
            case PROTOCOL -> this.logger.warn("PoP {} reported a protocol violation: {}", name, error.message());
        }
    }

    void open(long id) {
        if (this.session == null || this.draining) return;

        this.dialData(this.session, id);
    }

    void pool(int size) {
        this.poolSize = Math.clamp(size, 0, Protocol.MAX_IDLE_CONNECTIONS);
        this.refill();
    }

    void goAway(GoAway message) {
        this.draining = true;
        this.closeIdle();

        final long delay = ThreadLocalRandom.current().nextLong(MAX_GO_AWAY_DELAY_MILLIS + 1);
        this.logger.info("PoP {} is going away ({}), reconnecting", this.pop.displayName(), message.reason());

        if (this.reconnect != null) this.reconnect.cancel(false);
        this.reconnect = this.loop.schedule(this::reconnectAfterGoAway, delay, TimeUnit.MILLISECONDS);
    }

    private void reconnectAfterGoAway() {
        final @Nullable Channel channel = this.control;
        this.reset();

        if (channel != null) channel.close();

        this.connect();
    }

    void closed(Channel channel) {
        if (channel != this.control) return;

        final boolean welcomed = this.session != null;
        this.reset();

        if (this.closed || this.replaced || this.draining) return;
        if (welcomed) this.logger.warn("Lost connection to PoP {}", this.pop.displayName());

        this.retry();
    }

    private void retry() {
        if (this.closed || this.replaced || this.reconnect != null) return;

        final Duration delay = this.backoff.next();
        this.logger.debug("Reconnecting to PoP {} in {}ms", this.pop.displayName(), delay.toMillis());
        this.reconnect = this.loop.schedule(this::connect, delay.toMillis(), TimeUnit.MILLISECONDS);
    }

    private void reset() {
        this.control = null;
        this.session = null;
        this.poolSize = 0;
        this.closeIdle();
    }

    private void closeIdle() {
        for (final Channel channel : this.idle) {
            channel.close();
        }

        this.idle.clear();
        this.dialing = 0;
    }

    private void refill() {
        final @Nullable String current = this.session;
        if (current == null || this.draining || this.closed) return;

        while (this.idle.size() + this.dialing < this.poolSize) {
            this.dialing++;
            this.dialData(current, 0);
        }
    }

    private void dialData(String session, long open) {
        final ChannelFuture future = this.dialPop(this.agent.group(), () -> new DataHandler(this, session, open), false);

        future.addListener((ChannelFuture result) -> {
            if (result.isSuccess()) return;

            this.logger.debug("Failed to open a data connection to PoP {}", this.pop.displayName(), result.cause());
            if (open == 0) this.loop.execute(this::dialFailed);
        });
    }

    private void dialFailed() {
        this.dialing = Math.max(0, this.dialing - 1);
        this.loop.schedule(this::refill, REFILL_DELAY.toMillis(), TimeUnit.MILLISECONDS);
    }

    void attached(Channel channel, String session) {
        this.loop.execute(() -> {
            this.dialing = Math.max(0, this.dialing - 1);

            if (this.closed || !session.equals(this.session)) {
                channel.close();
                return;
            }

            this.idle.add(channel);
            this.loop.schedule(() -> this.retire(channel), IDLE_RENEWAL.toMillis(), TimeUnit.MILLISECONDS);
        });
    }

    void streamed(Channel channel) {
        this.loop.execute(() -> {
            if (this.idle.remove(channel)) this.refill();
        });
    }

    void idleClosed(Channel channel) {
        this.loop.execute(() -> {
            if (!this.idle.remove(channel)) return;

            this.loop.schedule(this::refill, REFILL_DELAY.toMillis(), TimeUnit.MILLISECONDS);
        });
    }

    private void retire(Channel channel) {
        if (!this.idle.remove(channel)) return;

        channel.close();
        this.refill();
    }
}
