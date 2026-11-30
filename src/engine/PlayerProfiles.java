package engine;

import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/**
 * Rules and save keys for player profiles (WBS 3.9, design in
 * docs/player-profiles.md). Works on the keys of the whole save file, with
 * no Swing and no file access, so every rule can be unit tested.
 *
 * Each profile has a fixed ID (p1, p2, ...). The name can change, so the
 * data is stored under the ID: "p1.currency.coins", "p1.shop.*", ...
 *
 * AUTHORED BY: VFX TEAM (Effection)
 */
public final class PlayerProfiles {

	/** Most profiles that fit on the profile screen. */
	public static final int MAX_PROFILES = 4;
	/** Longest profile name. */
	public static final int MAX_NAME_LENGTH = 8;

	/** Save sections that belong to one profile. Others are shared. */
	private static final String[] PER_PROFILE_SECTIONS = { "profile",
			"currency", "shop", "equipment" };
	/** Key with the profile IDs, comma separated. */
	private static final String IDS_KEY = "player.ids";
	/** Key with the ID of the active profile. */
	private static final String ACTIVE_KEY = "player.active";
	/** Key of the single name saved before profiles existed (VFX-98). */
	private static final String LEGACY_NAME_KEY = "player.name";
	/** Name used if an old saved name breaks the rules. */
	private static final String LEGACY_FALLBACK_NAME = "PLAYER1";

	/** Result of a name check. */
	public enum NameCheck {
		/** The name can be used. */
		OK,
		/** No name typed. */
		EMPTY,
		/** Characters other than A-Z and 0-9, or too long. */
		INVALID,
		/** Another profile already has this name. */
		DUPLICATE
	}

	/** Static rules only. */
	private PlayerProfiles() {
	}

	/**
	 * @param all Every key of the save file.
	 * @return Profile IDs in creation order. A new list, safe to change.
	 */
	public static List<String> ids(final Properties all) {
		List<String> ids = new ArrayList<String>();
		for (String id : all.getProperty(IDS_KEY, "").split(","))
			if (!id.trim().isEmpty())
				ids.add(id.trim());
		return ids;
	}

	/**
	 * @param all Every key of the save file.
	 * @return ID of the active profile, or null when there is none.
	 */
	public static String activeId(final Properties all) {
		String id = all.getProperty(ACTIVE_KEY, "");
		return ids(all).contains(id) ? id : null;
	}

	/**
	 * @param all Every key of the save file.
	 * @param id  Profile ID.
	 * @return Name of the profile, or "" when the ID is unknown.
	 */
	public static String name(final Properties all, final String id) {
		return all.getProperty("player." + id + ".name", "");
	}

	/**
	 * Checks a name against the profile rules.
	 *
	 * @param all      Every key of the save file.
	 * @param name     Name to check.
	 * @param exceptId Profile being renamed (may keep its own name), or null.
	 * @return Result of the check.
	 */
	public static NameCheck checkName(final Properties all, final String name,
			final String exceptId) {
		if (name == null || name.isEmpty())
			return NameCheck.EMPTY;
		if (name.length() > MAX_NAME_LENGTH || !name.matches("[A-Z0-9]+"))
			return NameCheck.INVALID;
		for (String id : ids(all))
			if (!id.equals(exceptId) && name(all, id).equalsIgnoreCase(name))
				return NameCheck.DUPLICATE;
		return NameCheck.OK;
	}

	/**
	 * Save file prefix of a section: per-profile sections get the active
	 * ID in front ("currency" becomes "p1.currency"). Shared sections, or
	 * any section before the first profile exists, stay as they are.
	 *
	 * @param all     Every key of the save file.
	 * @param section Section name, e.g. "shop".
	 * @return Section name to use in the file.
	 */
	public static String sectionKey(final Properties all,
			final String section) {
		String active = activeId(all);
		if (active == null || !isPerProfile(section))
			return section;
		return active + "." + section;
	}

	/**
	 * Turns a save from before profiles (only "player.name") into profile
	 * p1, with all progress kept.
	 *
	 * @param all Every key of the save file. Changed in place.
	 * @return True if the keys changed and should be written.
	 */
	public static boolean migrate(final Properties all) {
		if (!ids(all).isEmpty())
			return false;
		String legacy = all.getProperty(LEGACY_NAME_KEY, "").trim()
				.toUpperCase();
		if (legacy.isEmpty())
			return false;
		all.remove(LEGACY_NAME_KEY);
		if (checkName(all, legacy, null) != NameCheck.OK)
			legacy = LEGACY_FALLBACK_NAME;
		return create(all, legacy) != null;
	}

	/**
	 * Creates a profile. The first profile becomes active and takes over
	 * the progress saved before it.
	 *
	 * @param all  Every key of the save file. Changed in place.
	 * @param name Name of the new profile.
	 * @return ID of the new profile, or null when the name breaks a rule or
	 *         there are already {@link #MAX_PROFILES} profiles.
	 */
	public static String create(final Properties all, final String name) {
		List<String> ids = ids(all);
		if (ids.size() >= MAX_PROFILES
				|| checkName(all, name, null) != NameCheck.OK)
			return null;
		String id = nextId(ids);
		if (ids.isEmpty())
			moveSharedSections(all, id);
		ids.add(id);
		all.setProperty(IDS_KEY, String.join(",", ids));
		all.setProperty("player." + id + ".name", name);
		if (activeId(all) == null)
			all.setProperty(ACTIVE_KEY, id);
		return id;
	}

	/**
	 * Renames a profile. Its data stays, because it is stored by ID.
	 *
	 * @param all  Every key of the save file. Changed in place.
	 * @param id   Profile to rename.
	 * @param name New name.
	 * @return Result of the name check; the name changes only on OK.
	 */
	public static NameCheck rename(final Properties all, final String id,
			final String name) {
		if (!ids(all).contains(id))
			return NameCheck.INVALID;
		NameCheck check = checkName(all, name, id);
		if (check == NameCheck.OK)
			all.setProperty("player." + id + ".name", name);
		return check;
	}

	/**
	 * @param all Every key of the save file.
	 * @param id  Profile to delete.
	 * @return True unless the profile is unknown, active or the last one.
	 */
	public static boolean canDelete(final Properties all, final String id) {
		List<String> ids = ids(all);
		return ids.contains(id) && ids.size() > 1 && !id.equals(activeId(all));
	}

	/**
	 * Deletes a profile and all its data. High scores stay.
	 *
	 * @param all Every key of the save file. Changed in place.
	 * @param id  Profile to delete.
	 * @return True if deleted; false when {@link #canDelete} says no.
	 */
	public static boolean delete(final Properties all, final String id) {
		if (!canDelete(all, id))
			return false;
		List<String> ids = ids(all);
		ids.remove(id);
		all.setProperty(IDS_KEY, String.join(",", ids));
		String ownKeys = id + ".";
		String nameKeys = "player." + id + ".";
		for (String key : all.stringPropertyNames())
			if (key.startsWith(ownKeys) || key.startsWith(nameKeys))
				all.remove(key);
		return true;
	}

	/**
	 * Makes a profile the active one.
	 *
	 * @param all Every key of the save file. Changed in place.
	 * @param id  Profile to make active.
	 * @return False when the ID is unknown.
	 */
	public static boolean setActive(final Properties all, final String id) {
		if (!ids(all).contains(id))
			return false;
		all.setProperty(ACTIVE_KEY, id);
		return true;
	}

	/**
	 * @param section Section name.
	 * @return True if each profile has its own copy of the section.
	 */
	private static boolean isPerProfile(final String section) {
		for (String own : PER_PROFILE_SECTIONS)
			if (own.equals(section))
				return true;
		return false;
	}

	/**
	 * @param ids IDs in use.
	 * @return Lowest free ID: p1, p2, ...
	 */
	private static String nextId(final List<String> ids) {
		int number = 1;
		while (ids.contains("p" + number))
			number++;
		return "p" + number;
	}

	/**
	 * Moves progress saved before the first profile ("shop.*") to that
	 * profile ("p1.shop.*").
	 *
	 * @param all Every key of the save file. Changed in place.
	 * @param id  ID of the first profile.
	 */
	private static void moveSharedSections(final Properties all,
			final String id) {
		for (String key : all.stringPropertyNames()) {
			String section = key.substring(0, Math.max(0, key.indexOf('.')));
			if (isPerProfile(section)) {
				all.setProperty(id + "." + key, all.getProperty(key));
				all.remove(key);
			}
		}
	}
}
