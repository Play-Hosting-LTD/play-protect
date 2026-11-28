package hosting.play.agent.modded.ui;

import lombok.experimental.UtilityClass;

/**
 * The colors the play.hosting interface is drawn with
 * @author santio
 */
@UtilityClass
public class Theme {
    public final int BACKDROP_TOP = 0xB80B0D12;
    public final int BACKDROP_BOTTOM = 0xB81A2030;

    public final int CARD = 0xFF12161B;
    public final int CARD_BORDER = 0xFF262B33;
    public final int ROW_HOVER = 0xFF1A1F26;
    public final int ROW_HIGHLIGHT = 0xFF171C22;
    public final int DIVIDER = 0xFF1E232A;

    public final int INPUT = 0xFF0B0D12;
    public final int INPUT_BORDER = 0xFF2E343D;
    public final int INPUT_FOCUSED_BORDER = 0xFF4B5563;

    public final int TEXT = 0xFFE8EAED;
    public final int TEXT_MUTED = 0xFF8B9099;
    public final int TEXT_FAINT = 0xFF5C626C;

    public final int TOGGLE_ON = 0xFF22C55E;
    public final int TOGGLE_OFF = 0xFF3A3F47;
    public final int TOGGLE_KNOB = 0xFFFFFFFF;

    public final int PING_GOOD = 0xFF4ADE80;
    public final int PING_FAIR = 0xFFFACC15;
    public final int PING_POOR = 0xFFF87171;
}
