package screen;

import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Properties;
import java.util.Set;

import engine.Core;
import engine.FileManager;
import engine.PlayerProfiles;
import engine.PlayerProfiles.NameCheck;

/**
 * Player profile screen (WBS 3.5.7 and 3.9, design in
 * docs/player-profiles.md).
 *
 * On first launch it only asks for a name. From the main menu it lists the
 * profiles: the player can create, rename, switch to and delete them.
 *
 * AUTHORED BY: VFX TEAM (Effection)
 */
public class ProfileScreen extends Screen {

	/** Longest name the player can type. */
	public static final int MAX_NAME_LENGTH = PlayerProfiles.MAX_NAME_LENGTH;
	/** Time the text cursor stays on or off, in milliseconds. */
	private static final long CURSOR_BLINK_MS = 500;
	/** Time a message shows, in milliseconds. */
	private static final long MESSAGE_MS = 2000;
	/** Keys read as single presses. */
	private static final int[] KEYS = { KeyEvent.VK_UP, KeyEvent.VK_DOWN,
			KeyEvent.VK_ENTER, KeyEvent.VK_SPACE, KeyEvent.VK_ESCAPE,
			KeyEvent.VK_R,
			KeyEvent.VK_DELETE, KeyEvent.VK_BACK_SPACE, KeyEvent.VK_Y,
			KeyEvent.VK_N };

	/** What the screen shows. */
	private enum Mode {
		/** List of profiles. */
		LIST,
		/** Typing a name (create or rename). */
		INPUT,
		/** "Delete profile?" question. */
		CONFIRM,
		/** Short message, then back to the list. */
		MESSAGE
	}

	/** True on first launch: only the name input, then close. */
	private final boolean firstLaunch;
	/** Moving stars behind the screen, as on the title screen. */
	private Starfield starfield;
	/** Current mode. */
	private Mode mode;
	/** Every key of the save file, read when the list opens. */
	private Properties profiles = new Properties();
	/** Profile IDs in list order. */
	private List<String> ids = new ArrayList<String>();
	/** Selected row; ids.size() is the "+ NEW PROFILE" row. */
	private int selected;
	/** Profile being renamed, or null when creating one. */
	private String editingId;
	/** Name typed so far. */
	private String name = "";
	/** Error under the name input, or "". */
	private String error = "";
	/** Message text. */
	private String message = "";
	/** Whether the message reports a success. */
	private boolean messageOk;
	/** When the message opened. */
	private long messageAt;
	/** Keys held on the previous update. */
	private final Set<Integer> keysDown = new HashSet<Integer>();
	/** Keys pressed on this update. */
	private final Set<Integer> keysPressed = new HashSet<Integer>();

	/**
	 * Creates the first-launch screen (name input only).
	 *
	 * @param width  Screen width.
	 * @param height Screen height.
	 * @param fps    Frames per second, frame rate at which the game is run.
	 */
	public ProfileScreen(final int width, final int height, final int fps) {
		this(width, height, fps, true);
	}

	/**
	 * Creates the profile screen.
	 *
	 * @param width       Screen width.
	 * @param height      Screen height.
	 * @param fps         Frames per second.
	 * @param firstLaunch True for the first-launch name input only, false
	 *                    for the profile list opened from the main menu.
	 */
	public ProfileScreen(final int width, final int height, final int fps,
			final boolean firstLaunch) {
		super(width, height, fps);
		this.firstLaunch = firstLaunch;
		this.mode = firstLaunch ? Mode.INPUT : Mode.LIST;
		this.returnCode = 1;
	}

	/**
	 * Reads the profiles and ignores keys held when the screen opened.
	 */
	@Override
	public final void initialize() {
		super.initialize();
		this.inputManager.takeTypedChars();
		readKeys();
		this.starfield = new Starfield(this.width, this.height);
		reloadList();
	}

	/**
	 * @return Next screen code: 1 (main menu).
	 */
	@Override
	public final int run() {
		super.run();
		return this.returnCode;
	}

	/**
	 * Handles the keys of the current mode.
	 */
	@Override
	protected final void update() {
		super.update();
		this.starfield.update();
		readKeys();
		if (this.mode == Mode.INPUT)
			updateInput();
		else
			this.inputManager.takeTypedChars();
		if (this.mode == Mode.LIST)
			updateList();
		else if (this.mode == Mode.CONFIRM)
			updateConfirm();
		else if (this.mode == Mode.MESSAGE)
			updateMessage();
		draw();
	}

	/**
	 * Moves the selection, or opens the action of a key. Space or Enter
	 * chooses a row, the same as on the main menu.
	 */
	private void updateList() {
		int rows = rowCount();
		if (pressed(KeyEvent.VK_UP))
			this.selected = (this.selected + rows - 1) % rows;
		if (pressed(KeyEvent.VK_DOWN))
			this.selected = (this.selected + 1) % rows;
		boolean onNew = this.selected >= this.ids.size();
		if (pressed(KeyEvent.VK_ESCAPE))
			this.isRunning = false;
		else if (pressed(KeyEvent.VK_ENTER) || pressed(KeyEvent.VK_SPACE))
			chooseRow(onNew);
		else if (!onNew && pressed(KeyEvent.VK_R))
			openInput(this.ids.get(this.selected));
		else if (!onNew && (pressed(KeyEvent.VK_DELETE)
				|| pressed(KeyEvent.VK_BACK_SPACE)))
			askDelete();
	}

	/**
	 * Enter on a row: "+ NEW PROFILE" opens the name input, a profile
	 * becomes the active one.
	 *
	 * @param onNew Whether the "+ NEW PROFILE" row is selected.
	 */
	private void chooseRow(final boolean onNew) {
		if (onNew) {
			openInput(null);
			return;
		}
		String id = this.ids.get(this.selected);
		boolean ok = Core.getFileManager().switchProfile(id);
		if (ok)
			Core.reloadProfileData();
		showMessage(ok ? "PLAYING AS " + PlayerProfiles.name(this.profiles, id)
				: "COULD NOT SAVE", ok);
	}

	/** Opens the delete question, or says why the profile can't go. */
	private void askDelete() {
		String id = this.ids.get(this.selected);
		if (PlayerProfiles.canDelete(this.profiles, id))
			this.mode = Mode.CONFIRM;
		else
			showMessage(this.ids.size() == 1 ? "CANNOT DELETE LAST PROFILE"
					: "CANNOT DELETE ACTIVE PROFILE", false);
	}

	/** Y deletes the selected profile; N or Esc cancels. */
	private void updateConfirm() {
		if (pressed(KeyEvent.VK_Y)) {
			boolean ok = Core.getFileManager()
					.deleteProfile(this.ids.get(this.selected));
			showMessage(ok ? "PROFILE DELETED" : "COULD NOT SAVE", ok);
		} else if (pressed(KeyEvent.VK_N) || pressed(KeyEvent.VK_ESCAPE)) {
			this.mode = Mode.LIST;
		}
	}

	/** Adds typed characters; Enter saves the name, Esc cancels. */
	private void updateInput() {
		for (char typed : this.inputManager.takeTypedChars().toCharArray()) {
			this.name = typeChar(this.name, typed);
			this.error = "";
		}
		if (pressed(KeyEvent.VK_ESCAPE) && !this.firstLaunch)
			this.mode = Mode.LIST;
		else if (pressed(KeyEvent.VK_ENTER) && !this.name.isEmpty())
			saveName();
	}

	/** Checks the typed name, then creates or renames the profile. */
	private void saveName() {
		NameCheck check = PlayerProfiles.checkName(this.profiles, this.name,
				this.editingId);
		if (check != NameCheck.OK) {
			this.error = check == NameCheck.DUPLICATE ? "NAME ALREADY USED"
					: "INVALID NAME";
			return;
		}
		FileManager files = Core.getFileManager();
		boolean ok = this.editingId == null ? files.createProfile(this.name)
				: files.renameProfile(this.editingId, this.name);
		if (!ok)
			this.logger.warning("Couldn't save the player name.");
		if (this.firstLaunch)
			Core.reloadProfileData();
		String done = this.editingId == null ? "PROFILE CREATED"
				: "PROFILE RENAMED";
		showMessage(ok ? done : "COULD NOT SAVE", ok);
	}

	/** After the message: close on first launch, else back to the list. */
	private void updateMessage() {
		if (System.currentTimeMillis() - this.messageAt < MESSAGE_MS)
			return;
		if (this.firstLaunch) {
			this.isRunning = false;
			return;
		}
		reloadList();
		this.mode = Mode.LIST;
	}

	/**
	 * Opens the name input.
	 *
	 * @param id Profile to rename, or null to create one.
	 */
	private void openInput(final String id) {
		this.editingId = id;
		this.name = id == null ? "" : PlayerProfiles.name(this.profiles, id);
		this.error = "";
		this.inputManager.takeTypedChars();
		this.mode = Mode.INPUT;
	}

	/**
	 * Shows a message for {@link #MESSAGE_MS}.
	 *
	 * @param text Message.
	 * @param ok   True for a success, false for a warning.
	 */
	private void showMessage(final String text, final boolean ok) {
		this.message = text;
		this.messageOk = ok;
		this.messageAt = System.currentTimeMillis();
		this.mode = Mode.MESSAGE;
	}

	/** Reads the profile list again from the save file. */
	private void reloadList() {
		this.profiles = Core.getFileManager().loadProfiles();
		this.ids = PlayerProfiles.ids(this.profiles);
		this.selected = Math.min(this.selected, rowCount() - 1);
	}

	/**
	 * @return Rows in the list: the profiles, plus "+ NEW PROFILE" while
	 *         there is space.
	 */
	private int rowCount() {
		return this.ids.size()
				+ (this.ids.size() < PlayerProfiles.MAX_PROFILES ? 1 : 0);
	}

	/** Reads which keys went down since the last update. */
	private void readKeys() {
		this.keysPressed.clear();
		for (int key : KEYS) {
			boolean down = this.inputManager.isKeyDown(key);
			if (down && this.keysDown.add(key))
				this.keysPressed.add(key);
			else if (!down)
				this.keysDown.remove(key);
		}
	}

	/**
	 * @param key Key code.
	 * @return True if the key went down on this update.
	 */
	private boolean pressed(final int key) {
		return this.keysPressed.remove(key);
	}

	/**
	 * Applies one typed character to a name. Backspace removes the last
	 * character; letters and numbers are added in upper case up to
	 * {@link #MAX_NAME_LENGTH}; anything else is ignored.
	 *
	 * @param name
	 *            Name before the key.
	 * @param typed
	 *            Character typed.
	 * @return Name after the key.
	 */
	static String typeChar(final String name, final char typed) {
		if (typed == '\b')
			return name.isEmpty() ? name : name.substring(0, name.length() - 1);
		boolean letterOrDigit = (typed >= 'a' && typed <= 'z')
				|| (typed >= 'A' && typed <= 'Z')
				|| (typed >= '0' && typed <= '9');
		if (!letterOrDigit || name.length() >= MAX_NAME_LENGTH)
			return name;
		return name + Character.toUpperCase(typed);
	}

	/**
	 * Draws the screen for the current mode.
	 */
	private void draw() {
		drawManager.initDrawing(this);
		drawManager.drawStarfield(this, this.starfield);
		if (this.firstLaunch)
			drawFirstLaunch();
		else
			drawProfiles();
		drawManager.completeDrawing(this);
	}

	/** First launch: the original VFX-98 name input and welcome. */
	private void drawFirstLaunch() {
		if (this.mode == Mode.MESSAGE)
			drawManager.drawProfileSaved(this, this.name, this.messageOk);
		else
			drawManager.drawPlayerProfile(this, this.name, cursorOn());
	}

	/** Profile list, name input, delete question or message. */
	private void drawProfiles() {
		drawManager.drawScreenTitle(this, "Profiles");
		if (this.mode == Mode.LIST) {
			drawList();
			drawManager.drawKeyHints(this, "up/down select | space/enter choose"
					+ " | r rename | del delete | esc back");
		} else if (this.mode == Mode.INPUT) {
			String title = this.editingId == null ? "NEW PROFILE"
					: "RENAME " + PlayerProfiles.name(this.profiles,
							this.editingId);
			drawManager.drawProfileNameInput(this, title, this.name,
					cursorOn(), this.error);
			drawManager.drawKeyHints(this, "type name | enter save | esc cancel");
		} else if (this.mode == Mode.CONFIRM) {
			drawManager.drawProfileConfirm(this, PlayerProfiles.name(
					this.profiles, this.ids.get(this.selected)));
			drawManager.drawKeyHints(this, "y delete | n cancel");
		} else {
			drawManager.drawProfileMessage(this, this.message, this.messageOk);
		}
	}

	/** Profile rows, with the active one marked and the selected row's data. */
	private void drawList() {
		List<String> rows = new ArrayList<String>();
		String active = PlayerProfiles.activeId(this.profiles);
		for (String id : this.ids)
			rows.add(PlayerProfiles.name(this.profiles, id)
					+ (id.equals(active) ? "  (ACTIVE)" : ""));
		if (rows.size() < rowCount())
			rows.add("+ NEW PROFILE");
		String info = "";
		if (this.selected < this.ids.size()) {
			String id = this.ids.get(this.selected);
			info = "COINS " + this.profiles.getProperty(id + ".currency.coins",
					"0") + "   DIAMONDS " + this.profiles.getProperty(
					id + ".currency.diamonds", "0");
		}
		drawManager.drawProfileList(this, rows, this.selected, info);
	}

	/**
	 * @return Whether the blinking text cursor is shown now.
	 */
	private boolean cursorOn() {
		return System.currentTimeMillis() / CURSOR_BLINK_MS % 2 == 0;
	}
}
