package hosting.play.agent.modded.host;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;

/**
 * The role of a player in a hosted world
 * @author santio
 */
@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor
public enum PlayerRole {
    HOST("playhosting.panel.role.host"),
    OPERATOR("playhosting.panel.role.operator"),
    PLAYER("playhosting.panel.role.player"),
    ;

    private final String translationKey;
}
