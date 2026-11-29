package engine;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.Properties;

import org.junit.Test;

import engine.PlayerProfiles.NameCheck;

/**
 * Tests the player profile rules (WBS 3.9.3, VFX-147): names, create,
 * rename, delete, switch and the move of an old save to profile p1.
 *
 * AUTHORED BY: VFX TEAM (Effection)
 */
public class PlayerProfilesTest {

	/** @return A save with profiles ARIQ (p1, active) and SUFI (p2). */
	private static Properties twoProfiles() {
		Properties all = new Properties();
		PlayerProfiles.create(all, "ARIQ");
		PlayerProfiles.create(all, "SUFI");
		return all;
	}

	@Test
	public void firstProfileIsActive() {
		Properties all = twoProfiles();
		assertEquals(Arrays.asList("p1", "p2"), PlayerProfiles.ids(all));
		assertEquals("p1", PlayerProfiles.activeId(all));
	}

	@Test
	public void emptyNameIsRejected() {
		Properties all = new Properties();
		assertEquals(NameCheck.EMPTY, PlayerProfiles.checkName(all, "", null));
		assertNull(PlayerProfiles.create(all, ""));
	}

	@Test
	public void lowerCaseSymbolsAndLongNamesAreRejected() {
		Properties all = new Properties();
		assertEquals(NameCheck.INVALID,
				PlayerProfiles.checkName(all, "ariq", null));
		assertEquals(NameCheck.INVALID,
				PlayerProfiles.checkName(all, "A-B", null));
		assertEquals(NameCheck.INVALID,
				PlayerProfiles.checkName(all, "ABCDEFGHI", null));
	}

	@Test
	public void duplicateNameIsRejected() {
		Properties all = twoProfiles();
		assertEquals(NameCheck.DUPLICATE,
				PlayerProfiles.checkName(all, "ARIQ", null));
		assertNull(PlayerProfiles.create(all, "SUFI"));
	}

	@Test
	public void fifthProfileIsRejected() {
		Properties all = twoProfiles();
		PlayerProfiles.create(all, "DIAN");
		PlayerProfiles.create(all, "ALYA");
		assertNull(PlayerProfiles.create(all, "KAI"));
		assertEquals(PlayerProfiles.MAX_PROFILES,
				PlayerProfiles.ids(all).size());
	}

	@Test
	public void renameKeepsTheData() {
		Properties all = twoProfiles();
		all.setProperty("p1.currency.coins", "120");
		assertEquals(NameCheck.OK, PlayerProfiles.rename(all, "p1", "KAI"));
		assertEquals("KAI", PlayerProfiles.name(all, "p1"));
		assertEquals("120", all.getProperty("p1.currency.coins"));
	}

	@Test
	public void renameToOwnNameIsAllowed() {
		Properties all = twoProfiles();
		assertEquals(NameCheck.OK, PlayerProfiles.rename(all, "p1", "ARIQ"));
		assertEquals(NameCheck.DUPLICATE,
				PlayerProfiles.rename(all, "p1", "SUFI"));
	}

	@Test
	public void activeAndLastProfileCannotBeDeleted() {
		Properties all = twoProfiles();
		assertFalse(PlayerProfiles.delete(all, "p1"));
		Properties one = new Properties();
		PlayerProfiles.create(one, "ARIQ");
		assertFalse(PlayerProfiles.delete(one, "p1"));
	}

	@Test
	public void deleteRemovesAllDataButKeepsHighScores() {
		Properties all = twoProfiles();
		all.setProperty("p2.currency.coins", "50");
		all.setProperty("p2.shop.selected.skin", "red");
		all.setProperty("scores.0.name", "SUFI");
		assertTrue(PlayerProfiles.delete(all, "p2"));
		assertEquals(Arrays.asList("p1"), PlayerProfiles.ids(all));
		assertNull(all.getProperty("p2.currency.coins"));
		assertNull(all.getProperty("p2.shop.selected.skin"));
		assertNull(all.getProperty("player.p2.name"));
		assertEquals("SUFI", all.getProperty("scores.0.name"));
	}

	@Test
	public void sectionsFollowTheActiveProfile() {
		Properties all = twoProfiles();
		assertEquals("p1.currency", PlayerProfiles.sectionKey(all, "currency"));
		assertEquals("scores", PlayerProfiles.sectionKey(all, "scores"));
		assertTrue(PlayerProfiles.setActive(all, "p2"));
		assertEquals("p2.shop", PlayerProfiles.sectionKey(all, "shop"));
		assertFalse(PlayerProfiles.setActive(all, "p9"));
	}

	@Test
	public void oldSaveBecomesProfileOne() {
		Properties all = new Properties();
		all.setProperty("player.name", "ARIQ");
		all.setProperty("currency.coins", "120");
		all.setProperty("shop.selected.skin", "red");
		all.setProperty("scores.0.name", "ARIQ");
		assertTrue(PlayerProfiles.migrate(all));
		assertEquals("ARIQ", PlayerProfiles.name(all, "p1"));
		assertEquals("p1", PlayerProfiles.activeId(all));
		assertEquals("120", all.getProperty("p1.currency.coins"));
		assertEquals("red", all.getProperty("p1.shop.selected.skin"));
		assertNull(all.getProperty("currency.coins"));
		assertEquals("ARIQ", all.getProperty("scores.0.name"));
		assertFalse(PlayerProfiles.migrate(all));
	}

	@Test
	public void newSaveIsNotMigrated() {
		assertFalse(PlayerProfiles.migrate(new Properties()));
	}
}
