package hosting.play.agent.command.message;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;

/**
 * The colors a message can use, from the play.hosting gold and the ENDESGA 64 palette
 * @author polar
 */
@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor
public enum MessageColor {
    GOLD(0xE8B04A),
    TEXT(0xFFFFFF),
    MUTED(0xC7CFDD),
    SUCCESS(0x5AC54F),
    WARNING(0xFFA214),
    ERROR(0xF5555D),
    ;

    private final int rgb;
}
