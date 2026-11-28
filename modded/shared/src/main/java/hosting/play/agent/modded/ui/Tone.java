package hosting.play.agent.modded.ui;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;

/**
 * The color scheme of a button or badge
 * @author santio
 */
@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor
public enum Tone {
    NEUTRAL(0xFFD5D8DD, 0xFF1F242B, 0xFF2E343D, 0xFF272D35),
    SELECTED(0xFFF4F5F7, 0xFF2A3039, 0xFF4B5563, 0xFF323944),
    MUTED(0xFFC5C9D0, 0xFF262B32, 0xFF262B32, 0xFF2D333B),
    INFO(0xFF38BDF8, 0xFF0C3346, 0xFF0C3346, 0xFF103E55),
    SUCCESS(0xFF4ADE80, 0xFF0F2A1A, 0xFF1F6B42, 0xFF133521),
    WARNING(0xFFF5B80B, 0xFF2E230A, 0xFF6B520F, 0xFF3A2C0C),
    DANGER(0xFFF87171, 0xFF2A1717, 0xFF5C2323, 0xFF351C1C),
    ;

    private final int text;
    private final int background;
    private final int border;
    private final int hover;
}
