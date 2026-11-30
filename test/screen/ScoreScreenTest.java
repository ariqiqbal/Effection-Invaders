package screen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Test;

import engine.Score;

/**
 * Tests the name saved with a new high score (WBS 3.9.4, VFX-148).
 *
 * AUTHORED BY: VFX TEAM (Effection)
 */
public class ScoreScreenTest {

	@Test
	public void recordUsesTheActiveProfileName() {
		assertEquals("ARIQ",
				ScoreScreen.recordName("ARIQ", "AAA".toCharArray()));
	}

	@Test
	public void recordUsesTypedLettersWithoutAProfile() {
		assertEquals("XYZ", ScoreScreen.recordName(null, "XYZ".toCharArray()));
		assertEquals("XYZ", ScoreScreen.recordName("", "XYZ".toCharArray()));
	}

	/** @return ROB 6500, ARIQ 5250, BYR 5000. */
	private static List<Score> table() {
		return new ArrayList<Score>(Arrays.asList(new Score("ROB", 6500),
				new Score("ARIQ", 5250), new Score("BYR", 5000)));
	}

	@Test
	public void betterScoreReplacesOwnRow() {
		Score better = new Score("ARIQ", 6000);
		List<Score> result = ScoreScreen.withRecord(table(), better, true, 7);
		assertEquals(3, result.size());
		assertEquals(better, result.get(1));
		assertEquals(5000, result.get(2).getScore());
	}

	@Test
	public void lowerScoreKeepsOwnBest() {
		Score lower = new Score("ARIQ", 450);
		List<Score> result = ScoreScreen.withRecord(table(), lower, true, 7);
		assertFalse(result.contains(lower));
		assertEquals(3, result.size());
		assertEquals(5250, result.get(1).getScore());
	}

	@Test
	public void newProfileGetsItsOwnRow() {
		Score sufi = new Score("SUFI", 100);
		assertTrue(ScoreScreen.withRecord(table(), sufi, true, 7)
				.contains(sufi));
	}

	@Test
	public void withoutProfileEveryScoreIsAdded() {
		Score again = new Score("ARIQ", 450);
		List<Score> result = ScoreScreen.withRecord(table(), again, false, 7);
		assertEquals(4, result.size());
		assertTrue(result.contains(again));
	}

	@Test
	public void tableStaysAtMaxRows() {
		Score low = new Score("KAI", 10);
		List<Score> result = ScoreScreen.withRecord(table(), low, true, 3);
		assertEquals(3, result.size());
		assertFalse(result.contains(low));
	}
}
