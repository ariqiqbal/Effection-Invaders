package screen;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/**
 * Tests the life bonus added to the score when a level ends.
 *
 * AUTHORED BY: VFX TEAM (Effection)
 */
public class GameScreenScoreTest {

	@Test
	public void lostRunGetsNoBonus() {
		assertEquals(0, GameScreen.lifeBonus(0));
	}

	@Test
	public void lastLifeGetsNoBonus() {
		assertEquals(0, GameScreen.lifeBonus(1));
	}

	@Test
	public void eachSpareLifeGivesOneHundred() {
		assertEquals(100, GameScreen.lifeBonus(2));
		assertEquals(200, GameScreen.lifeBonus(3));
	}
}
