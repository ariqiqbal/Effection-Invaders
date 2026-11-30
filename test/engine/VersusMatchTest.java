package engine;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** per-player score, lives and kill credit. */
public class VersusMatchTest {

    @Test
    public void bothPlayersStartEven() {
        VersusMatch m = new VersusMatch();
        assertEquals(0, m.getScore(VersusMatch.P1));
        assertEquals(0, m.getScore(VersusMatch.P2));
        assertEquals(VersusMatch.START_LIVES, m.getLives(VersusMatch.P1));
        assertEquals(VersusMatch.START_LIVES, m.getLives(VersusMatch.P2));
    }

    @Test
    public void killIsCreditedToTheShooterOnly() {
        VersusMatch m = new VersusMatch();
        assertTrue(m.creditKill(VersusMatch.P2, 20));
        assertEquals(0, m.getScore(VersusMatch.P1));
        assertEquals(20, m.getScore(VersusMatch.P2));
        assertEquals(1, m.getKills(VersusMatch.P2));
        assertEquals(0, m.getKills(VersusMatch.P1));
    }

    @Test
    public void bulletWithoutPlayerOwnerScoresNothing() {
        VersusMatch m = new VersusMatch();
        assertFalse(m.creditKill(entity.Bullet.NO_OWNER, 20));
        assertEquals(0, m.getScore(VersusMatch.P1) + m.getScore(VersusMatch.P2));
    }

    @Test
    public void livesNeverGoBelowZero() {
        VersusMatch m = new VersusMatch();
        for (int i = 0; i < VersusMatch.START_LIVES + 2; i++) {
            m.loseLife(VersusMatch.P1);
        }
        assertEquals(0, m.getLives(VersusMatch.P1));
        assertTrue(m.isOut(VersusMatch.P1));
        assertEquals(VersusMatch.START_LIVES, m.getLives(VersusMatch.P2));
    }

    @Test
    public void matchEndsWhenWaveClearedOrBothOut() {
        VersusMatch m = new VersusMatch();
        assertFalse(m.isOver(false));
        assertTrue(m.isOver(true));
        for (int i = 0; i < VersusMatch.START_LIVES; i++) {
            m.loseLife(VersusMatch.P1);
        }
        assertFalse("P2 still alive", m.isOver(false));
        for (int i = 0; i < VersusMatch.START_LIVES; i++) {
            m.loseLife(VersusMatch.P2);
        }
        assertTrue(m.isOver(false));
    }

    @Test
    public void shotsAreCountedPerPlayer() {
        VersusMatch m = new VersusMatch();
        m.recordShots(VersusMatch.P1, 2);
        m.recordShots(VersusMatch.P1, 1);
        assertEquals(3, m.getShots(VersusMatch.P1));
        assertEquals(0, m.getShots(VersusMatch.P2));
    }

    @Test(expected = IllegalArgumentException.class)
    public void unknownPlayerIsRejected() {
        new VersusMatch().getScore(3);
    }
}