package hosting.play.agent.protect;

import java.net.URI;

/**
 * A link to the tunnel's page on the play.hosting dashboard
 * @param url the link to open in a browser
 * @param claimed whether the tunnel already belongs to an account, otherwise the link claims it once opened
 * @author santio
 */
public record ClaimLink(URI url, boolean claimed) {}
