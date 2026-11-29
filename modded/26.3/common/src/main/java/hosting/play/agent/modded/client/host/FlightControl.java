package hosting.play.agent.modded.client.host;

/**
 * Lets the host of a singleplayer world decide whether players are kicked for flying, implemented on the integrated
 * server through a mixin
 * @author santio
 */
public interface FlightControl {

    /**
     * @return whether players are allowed to fly without being kicked
     */
    boolean playhosting$flightAllowed();

    /**
     * @param allowed whether players are allowed to fly without being kicked
     */
    void playhosting$flightAllowed(boolean allowed);
}
