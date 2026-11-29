package screen;

import java.awt.Color;
import java.awt.event.KeyEvent;

import engine.DrawManager;
import engine.UiFont;
import engine.VersusMatch;

/**
 * Results of a versus match: the winner, then score, kills,
 * lives and accuracy for both players. SPACE starts a rematch, ESC goes
 * back to the main menu.
 */
public class VersusResultScreen extends Screen {

    /** Screen code that starts another versus match. */
    private static final int REMATCH_CODE = 9;
    /** Screen code of the main menu. */
    private static final int MENU_CODE = 1;
    /** X of the P1 column, as a share of the screen width. */
    private static final double P1_COLUMN = 0.55;
    /** X of the P2 column, as a share of the screen width. */
    private static final double P2_COLUMN = 0.8;
    /** Gap between table rows. */
    private static final int ROW_GAP = 28;

    /** The finished match. */
    private final VersusMatch match;

    /**
     * @param width  screen width
     * @param height screen height
     * @param fps    frames per second
     * @param match  the finished match
     */
    public VersusResultScreen(final int width, final int height, final int fps,
            final VersusMatch match) {
        super(width, height, fps);
        this.match = match;
        this.returnCode = MENU_CODE;
    }

    /**
     * Shows the results until SPACE or ESC.
     *
     * @return 9 for a rematch, 1 for the main menu
     */
    public final int run() {
        super.run();
        return this.returnCode;
    }

    /** Draws the results and waits for SPACE or ESC. */
    protected final void update() {
        super.update();
        draw();
        if (!this.inputDelay.checkFinished()) {
            return;
        }
        if (this.inputManager.isKeyDown(KeyEvent.VK_SPACE)) {
            this.returnCode = REMATCH_CODE;
            this.isRunning = false;
        } else if (this.inputManager.isKeyDown(KeyEvent.VK_ESCAPE)) {
            this.returnCode = MENU_CODE;
            this.isRunning = false;
        }
    }

    /** Winner title, the stats table and the key hint. */
    private void draw() {
        drawManager.initDrawing(this);

        VersusMatch.Result result = this.match.result();
        Color titleColour = result == VersusMatch.Result.P1_WINS
                ? DrawManager.VERSUS_P1_COLOR
                : result == VersusMatch.Result.P2_WINS
                        ? DrawManager.VERSUS_P2_COLOR : Color.WHITE;
        drawCentred(result.getText(), UiFont.TITLE, titleColour, this.height / 4);

        int y = this.height / 2 - ROW_GAP * 2;
        drawRow("", "P1", "P2", y, true);
        drawRow("SCORE", Integer.toString(this.match.getScore(VersusMatch.P1)),
                Integer.toString(this.match.getScore(VersusMatch.P2)), y + ROW_GAP, false);
        drawRow("KILLS", Integer.toString(this.match.getKills(VersusMatch.P1)),
                Integer.toString(this.match.getKills(VersusMatch.P2)), y + ROW_GAP * 2, false);
        drawRow("LIVES", Integer.toString(this.match.getLives(VersusMatch.P1)),
                Integer.toString(this.match.getLives(VersusMatch.P2)), y + ROW_GAP * 3, false);
        drawRow("ACCURACY", accuracy(VersusMatch.P1), accuracy(VersusMatch.P2),
                y + ROW_GAP * 4, false);

        if (this.inputDelay.checkFinished()) {
            drawManager.drawKeyHints(this, "SPACE REMATCH | ESC MENU");
        }
        drawManager.completeDrawing(this);
    }

    /**
     * One table row: a grey label on the left, then P1 and P2 values.
     *
     * @param label  row name
     * @param p1     P1 value
     * @param p2     P2 value
     * @param y      baseline
     * @param header true for the "P1 / P2" header row
     */
    private void drawRow(final String label, final String p1, final String p2,
            final int y, final boolean header) {
        drawManager.drawString(label, UiFont.MENU, Color.GRAY, this.width / 10, y);
        drawCentredAt(p1, header ? DrawManager.VERSUS_P1_COLOR : Color.WHITE,
                (int) (this.width * P1_COLUMN), y);
        drawCentredAt(p2, header ? DrawManager.VERSUS_P2_COLOR : Color.WHITE,
                (int) (this.width * P2_COLUMN), y);
    }

    /**
     * @param player VersusMatch.P1 or P2
     * @return kills per shot as a percentage, e.g. "42%", or "-" if no shots
     */
    private String accuracy(final int player) {
        int shots = this.match.getShots(player);
        if (shots == 0) {
            return "-";
        }
        return Math.round(100.0 * this.match.getKills(player) / shots) + "%";
    }

    /**
     * @param text   text to draw
     * @param role   text style
     * @param colour text colour
     * @param y      baseline
     */
    private void drawCentred(final String text, final UiFont role,
            final Color colour, final int y) {
        int w = drawManager.stringWidth(text, role);
        drawManager.drawString(text, role, colour, (this.width - w) / 2, y);
    }

    /**
     * @param text    text to draw
     * @param colour  text colour
     * @param centreX x the text is centred on
     * @param y       baseline
     */
    private void drawCentredAt(final String text, final Color colour,
            final int centreX, final int y) {
        int w = drawManager.stringWidth(text, UiFont.MENU);
        drawManager.drawString(text, UiFont.MENU, colour, centreX - w / 2, y);
    }
}