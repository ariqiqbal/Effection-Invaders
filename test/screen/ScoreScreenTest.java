package screen;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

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
}
