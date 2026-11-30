package engine;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** who wins a versus match. */
public class VersusResultTest {

    @Test
    public void higherScoreWins() {
        VersusMatch m = new VersusMatch();
        m.creditKill(VersusMatch.P1, 30);
        m.creditKill(VersusMatch.P2, 10);
        assertEquals(VersusMatch.Result.P1_WINS, m.result());

        m.creditKill(VersusMatch.P2, 40);
        assertEquals(VersusMatch.Result.P2_WINS, m.result());
    }

    @Test
    public void scoreBeatsLives() {
        VersusMatch m = new VersusMatch();
        m.creditKill(VersusMatch.P1, 10);
        m.loseLife(VersusMatch.P1);
        m.loseLife(VersusMatch.P1);
        assertEquals(VersusMatch.Result.P1_WINS, m.result());
    }

    @Test
    public void equalScoreGoesToMoreLives() {
        VersusMatch m = new VersusMatch();
        m.creditKill(VersusMatch.P1, 20);
        m.creditKill(VersusMatch.P2, 20);
        m.loseLife(VersusMatch.P1);
        assertEquals(VersusMatch.Result.P2_WINS, m.result());
    }

    @Test
    public void sameScoreAndLivesIsADraw() {
        VersusMatch m = new VersusMatch();
        assertEquals(VersusMatch.Result.DRAW, m.result());
        m.creditKill(VersusMatch.P1, 10);
        m.creditKill(VersusMatch.P2, 10);
        assertEquals(VersusMatch.Result.DRAW, m.result());
    }

    @Test
    public void resultTextIsReadable() {
        assertEquals("P1 WINS", VersusMatch.Result.P1_WINS.getText());
        assertEquals("P2 WINS", VersusMatch.Result.P2_WINS.getText());
        assertEquals("DRAW", VersusMatch.Result.DRAW.getText());
    }
}