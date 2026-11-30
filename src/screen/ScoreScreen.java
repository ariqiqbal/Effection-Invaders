package screen;

import java.awt.event.KeyEvent;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import engine.Cooldown;
import engine.Core;
import engine.GameState;
import engine.Score;
import engine.soundEngine.Sound;
import engine.soundEngine.SoundManager;

/**
 * Implements the score screen.
 * 
 * @author <a href="mailto:RobertoIA1987@gmail.com">Roberto Izquierdo Amo</a>
 * 
 */
public class ScoreScreen extends Screen {

	/** Milliseconds between changes in user selection. */
	private static final int SELECTION_TIME = 200;
	/** Maximum number of high scores. */
	private static final int MAX_HIGH_SCORE_NUM = 7;
	/** Code of first mayus character. */
	private static final int FIRST_CHAR = 65;
	/** Code of last mayus character. */
	private static final int LAST_CHAR = 90;

	/** Current score. */
	private int score;
	/** Player lives left. */
	private int livesRemaining;
	/** Total bullets shot by the player. */
	private int bulletsShot;
	/** Total ships destroyed by the player. */
	private int shipsDestroyed;
	/** List of past high scores. */
	private List<Score> highScores;
	/** Checks if current score is a new high score. */
	private boolean isNewRecord;
	/** Player name for record input. */
	private char[] name;
	/** Character of players name selected for change. */
	private int nameCharSelected;
	/** Active profile name used for a new record, or null (WBS 3.9.4). */
	private final String profileName;
	/** Time between changes in user selection. */
	private Cooldown selectionCooldown;
	/** Diamonds the player earned and kept this run. */
	private final int diamondsKept;

	/**
	 * Constructor, establishes the properties of the screen.
	 * 
	 * @param width
	 *            Screen width.
	 * @param height
	 *            Screen height.
	 * @param fps
	 *            Frames per second, frame rate at which the game is run.
	 * @param gameState
	 *            Current game state.
	 */

	public ScoreScreen(final int width, final int height, final int fps,
			final GameState gameState) {
		this(width, height, fps, gameState, 0);
	}

	public ScoreScreen(final int width, final int height, final int fps,
			final GameState gameState, final int diamondsKept) {
		super(width, height, fps);

		this.diamondsKept = Math.max(0, diamondsKept);
	
		this.score = gameState.getScore();
		this.livesRemaining = gameState.getLivesRemaining();
		this.bulletsShot = gameState.getBulletsShot();
		this.shipsDestroyed = gameState.getShipsDestroyed();
		Core.getAchievementManager().recordAccuracy(this.bulletsShot,
				this.shipsDestroyed, gameState.getLevelsCompletedRun());
		this.isNewRecord = false;
		this.name = "AAA".toCharArray();
		this.nameCharSelected = 0;
		this.profileName = Core.getFileManager().loadPlayerName();
		this.selectionCooldown = Core.getCooldown(SELECTION_TIME);
		this.selectionCooldown.reset();

		try {
			this.highScores = Core.getFileManager().loadHighScores();
			Score candidate = new Score(recordName(this.profileName,
					this.name), this.score);
			this.isNewRecord = withRecord(this.highScores, candidate,
					this.profileName != null, MAX_HIGH_SCORE_NUM)
					.contains(candidate);

		} catch (IOException e) {
			logger.warning("Couldn't load high scores!");
		}
	}

	/**
	 * Starts the action.
	 * 
	 * @return Next screen code.
	 */
	public final int run() {
		super.run();

		return this.returnCode;
	}

	/**
	 * Updates the elements on screen and checks for events.
	 */
	protected final void update() {
		super.update();

		draw();
		if (this.inputDelay.checkFinished()) {
			if (inputManager.isKeyDown(KeyEvent.VK_ESCAPE)) {
				// Return to main menu.
				SoundManager.getInstance().playSfx(Sound.MENU_CANCEL);
				this.returnCode = 1;
				this.isRunning = false;
				if (this.isNewRecord)
					saveScore();
			} else if (inputManager.isKeyDown(KeyEvent.VK_SPACE)) {
				// Play again.
				SoundManager.getInstance().playSfx(Sound.MENU_SELECT);
				this.returnCode = 2;
				this.isRunning = false;
				if (this.isNewRecord)
					saveScore();
			}

			if (this.isNewRecord && this.profileName == null
					&& this.selectionCooldown.checkFinished()) {
				if (inputManager.isKeyDown(KeyEvent.VK_RIGHT)) {
					this.nameCharSelected = this.nameCharSelected == 2 ? 0
							: this.nameCharSelected + 1;
					this.selectionCooldown.reset();
				}
				if (inputManager.isKeyDown(KeyEvent.VK_LEFT)) {
					this.nameCharSelected = this.nameCharSelected == 0 ? 2
							: this.nameCharSelected - 1;
					this.selectionCooldown.reset();
				}
				if (inputManager.isKeyDown(KeyEvent.VK_UP)) {
					this.name[this.nameCharSelected] =
							(char) (this.name[this.nameCharSelected]
									== LAST_CHAR ? FIRST_CHAR
							: this.name[this.nameCharSelected] + 1);
					this.selectionCooldown.reset();
				}
				if (inputManager.isKeyDown(KeyEvent.VK_DOWN)) {
					this.name[this.nameCharSelected] =
							(char) (this.name[this.nameCharSelected]
									== FIRST_CHAR ? LAST_CHAR
							: this.name[this.nameCharSelected] - 1);
					this.selectionCooldown.reset();
				}
			}
		}

	}

	/**
	 * Name saved with a new record (WBS 3.9.4): the active profile name, so
	 * the player does not type one. Without a profile, the typed letters.
	 *
	 * @param profileName
	 *            Active profile name, or null.
	 * @param typed
	 *            Letters typed on this screen.
	 * @return Name for the high score table.
	 */
	static String recordName(final String profileName, final char[] typed) {
		if (profileName != null && !profileName.isEmpty())
			return profileName;
		return new String(typed);
	}

	/**
	 * High score table with a new score added (WBS 3.9.4). With a profile,
	 * each name keeps one row: a better score replaces the old one, a lower
	 * score changes nothing. The table stays sorted and at most
	 * {@code max} rows long.
	 *
	 * @param scores
	 *            Current table. Not changed.
	 * @param record
	 *            New score.
	 * @param onePerName
	 *            True when the name is a profile name (one row each).
	 * @param max
	 *            Most rows in the table.
	 * @return New table; contains {@code record} only if it made the table.
	 */
	static List<Score> withRecord(final List<Score> scores, final Score record,
			final boolean onePerName, final int max) {
		List<Score> table = new ArrayList<Score>(scores);
		if (onePerName) {
			for (Score old : scores)
				if (old.getName().equalsIgnoreCase(record.getName())
						&& old.getScore() >= record.getScore())
					return table;
			table.removeIf(old -> old.getName()
					.equalsIgnoreCase(record.getName()));
		}
		table.add(record);
		Collections.sort(table);
		while (table.size() > max)
			table.remove(table.size() - 1);
		return table;
	}

	/**
	 * Saves the score as a high score.
	 */
	private void saveScore() {
		highScores = withRecord(highScores,
				new Score(recordName(this.profileName, this.name), score),
				this.profileName != null, MAX_HIGH_SCORE_NUM);

		try {
			Core.getFileManager().saveHighScores(highScores);
		} catch (IOException e) {
			logger.warning("Couldn't load high scores!");
		}
	}

	/**
	 * Draws the elements associated with the screen.
	 */
	private void draw() {
		drawManager.initDrawing(this);

		drawManager.drawGameOver(this, this.inputDelay.checkFinished(),
				this.isNewRecord);
		drawManager.drawResults(this, this.score, this.livesRemaining,
				this.shipsDestroyed, (float) this.shipsDestroyed
						/ this.bulletsShot, this.isNewRecord);
		drawManager.drawDiamondsKept(this, this.diamondsKept,
				this.isNewRecord);

		if (this.isNewRecord && this.profileName != null)
			drawManager.drawRecordName(this, this.profileName);
		else if (this.isNewRecord)
			drawManager.drawNameInput(this, this.name, this.nameCharSelected);
		drawManager.completeDrawing(this);
	}
}
