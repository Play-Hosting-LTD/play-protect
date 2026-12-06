package hosting.play.agent.modded.host;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;

/**
 * A server setting the player hosting the world can toggle
 * @author santio
 */
@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor
public enum HostSetting {
    OPERATOR("playhosting.panel.setting.operator"),
    WHITELIST("playhosting.panel.setting.whitelist"),
    PVP("playhosting.panel.setting.pvp"),
    ALLOW_FLIGHT("playhosting.panel.setting.allow_flight"),
    GUEST_COMMANDS("playhosting.panel.setting.guest_commands"),
    ;

    private final String translationKey;
}
