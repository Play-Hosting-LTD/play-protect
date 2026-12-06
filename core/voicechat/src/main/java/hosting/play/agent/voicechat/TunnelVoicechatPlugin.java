package hosting.play.agent.voicechat;

import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatSocket;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.VoiceHostEvent;
import de.maxhenkel.voicechat.api.events.VoicechatServerStartingEvent;
import hosting.play.agent.voice.VoiceChat;
import java.net.SocketAddress;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Hooks Simple Voice Chat into the tunnel, so the agent can relay voice traffic to it and players that joined through
 * a tunnel send their voice traffic to play.hosting instead of the server's own address
 * @author santio
 */
public abstract class TunnelVoicechatPlugin implements VoicechatPlugin {
    private static final String DEFAULT_SOCKET = "de.maxhenkel.voicechat.plugins.impl.VoicechatSocketImpl";
    private static final Logger LOGGER = LoggerFactory.getLogger("play.hosting");

    private volatile boolean outdated;

    @Override
    public String getPluginId() {
        return "playhosting";
    }

    @Override
    public void registerEvents(EventRegistration registration) {
        registration.registerEvent(VoicechatServerStartingEvent.class, this::starting, Integer.MIN_VALUE);
        registration.registerEvent(VoiceHostEvent.class, this::voiceHost, Integer.MIN_VALUE);
    }

    /**
     * Looks up the address a player is connected to the server from
     * @param player the platform's player object, as handed out by Simple Voice Chat
     * @return the remote address of the player's connection, or null if it is unknown
     */
    protected abstract @Nullable SocketAddress address(Object player);

    private void starting(VoicechatServerStartingEvent event) {
        final @Nullable VoicechatSocket socket = this.socket(event);
        if (socket == null) return;

        event.setSocketImplementation(new TrackedVoicechatSocket(socket));
    }

    private @Nullable VoicechatSocket socket(VoicechatServerStartingEvent event) {
        final @Nullable VoicechatSocket current = event.getSocketImplementation();
        if (current != null) return current;

        try {
            final Class<?> type = Class.forName(DEFAULT_SOCKET, true, event.getClass().getClassLoader());
            return (VoicechatSocket) type.getDeclaredConstructor().newInstance();
        } catch (ReflectiveOperationException | ClassCastException | LinkageError error) {
            LOGGER.warn("Failed to hook into Simple Voice Chat, voice chat will not work through play.hosting", error);
            return null;
        }
    }

    private void voiceHost(VoiceHostEvent event) {
        if (this.outdated) return;

        final Object player;

        try {
            player = event.getPlayer().getPlayer();
        } catch (LinkageError error) {
            this.outdated = true;
            LOGGER.warn("Simple Voice Chat is outdated, update it so players joining through play.hosting can use voice chat");
            return;
        }

        final @Nullable String host = VoiceChat.instance().voiceHost(this.address(player));
        if (host != null) event.setVoiceHost(host);
    }
}
