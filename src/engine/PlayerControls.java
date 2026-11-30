package engine;

import java.awt.event.KeyEvent;

/**
 * The keys one player uses in two-player versus mode.
 *
 * P1 plays on the left of the keyboard (A / D + SPACE) and P2 on the right
 * (arrow keys + ENTER), so both can hold keys at the same time.
 */
public final class PlayerControls {

    /** Player 1: A / D to move, SPACE to shoot. */
    public static final PlayerControls P1 = new PlayerControls(
            KeyEvent.VK_A, KeyEvent.VK_D, KeyEvent.VK_SPACE, "A/D MOVE, SPACE SHOOT");
    /** Player 2: LEFT / RIGHT to move, ENTER to shoot. */
    public static final PlayerControls P2 = new PlayerControls(
            KeyEvent.VK_LEFT, KeyEvent.VK_RIGHT, KeyEvent.VK_ENTER,
            "ARROWS MOVE, ENTER SHOOT");

    /** Key that moves left. */
    private final int leftKey;
    /** Key that moves right. */
    private final int rightKey;
    /** Key that shoots. */
    private final int fireKey;
    /** Short text for the key hints. */
    private final String hint;

    /**
     * @param leftKey  key that moves left
     * @param rightKey key that moves right
     * @param fireKey  key that shoots
     * @param hint     short text for the key hints
     */
    private PlayerControls(final int leftKey, final int rightKey,
            final int fireKey, final String hint) {
        this.leftKey = leftKey;
        this.rightKey = rightKey;
        this.fireKey = fireKey;
        this.hint = hint;
    }

    /**
     * @param input the game's input manager
     * @return true while this player's left key is held
     */
    public boolean left(final InputManager input) {
        return input.isKeyDown(this.leftKey);
    }

    /**
     * @param input the game's input manager
     * @return true while this player's right key is held
     */
    public boolean right(final InputManager input) {
        return input.isKeyDown(this.rightKey);
    }

    /**
     * @param input the game's input manager
     * @return true while this player's fire key is held
     */
    public boolean fire(final InputManager input) {
        return input.isKeyDown(this.fireKey);
    }

    /** @return key code that moves left */
    public int getLeftKey() {
        return this.leftKey;
    }

    /** @return key code that moves right */
    public int getRightKey() {
        return this.rightKey;
    }

    /** @return key code that shoots */
    public int getFireKey() {
        return this.fireKey;
    }

    /** @return short text for the key hints, e.g. "A/D MOVE, SPACE SHOOT" */
    public String getHint() {
        return this.hint;
    }
}