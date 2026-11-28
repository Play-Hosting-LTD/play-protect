package hosting.play.agent.tunnel;

/**
 * The state of the tunnel agent, as shown to the user
 * @author santio
 */
public enum AgentState {
    STOPPED,
    CONNECTING,
    CONNECTED,
    RECONNECTING,
    REPLACED,
    REJECTED,
    SUSPENDED,
    UNAUTHORIZED,
    ;

    /**
     * @return whether the agent gave up and will not reconnect until it is started again
     */
    public boolean failed() {
        return this == REPLACED || this == REJECTED || this == SUSPENDED || this == UNAUTHORIZED;
    }
}
