package hosting.play.agent.modded.panel.players;

import gg.essential.elementa.constraints.SubtractiveConstraint;
import hosting.play.agent.modded.ui.Layout;
import lombok.experimental.UtilityClass;

/**
 * Where each column of the player lists starts, laid out from the right edge of a row
 * @author polar
 */
@UtilityClass
class Columns {
    static final float ACTION_SIZE = 16F;
    static final float FACE_SIZE = 16F;
    static final float EDGE = 4F;
    static final float NAME_X = EDGE + FACE_SIZE + 6F;

    private static final float ACTION_STEP = ACTION_SIZE + 3F;
    private static final float ACTIONS = EDGE + ACTION_STEP * 2 + ACTION_SIZE;
    private static final float ROLE = ACTIONS + 8F + 60F;
    private static final float PING = ROLE + 48F;

    SubtractiveConstraint ping() {
        return Layout.fromEnd(PING);
    }

    SubtractiveConstraint role() {
        return Layout.fromEnd(ROLE);
    }

    /**
     * @return the left edge of the action at the given index
     */
    SubtractiveConstraint action(int index) {
        return Layout.fromEnd(ACTIONS - ACTION_STEP * index);
    }

    /**
     * @return the width of the name column, up to the ping column
     */
    SubtractiveConstraint nameWidth() {
        return Layout.fillLess(NAME_X + PING + 6F);
    }

    /**
     * @return the width of a name in a row with a single action
     */
    SubtractiveConstraint listedNameWidth() {
        return Layout.fillLess(NAME_X + EDGE + ACTION_SIZE + 6F);
    }

    /**
     * @return the left edge of the single action of a listed row
     */
    SubtractiveConstraint listedAction() {
        return Layout.fromEnd(EDGE + ACTION_SIZE);
    }
}
