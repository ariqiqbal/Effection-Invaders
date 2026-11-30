package engine;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.awt.event.KeyEvent;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.Test;

/** the two players never share a key. */
public class PlayerControlsTest {

    private static List<Integer> keys(final PlayerControls c) {
        return Arrays.asList(c.getLeftKey(), c.getRightKey(), c.getFireKey());
    }

    @Test
    public void playersShareNoKeys() {
        Set<Integer> all = new HashSet<Integer>(keys(PlayerControls.P1));
        for (int key : keys(PlayerControls.P2)) {
            assertTrue("Key shared by P1 and P2: " + KeyEvent.getKeyText(key), all.add(key));
        }
    }

    @Test
    public void eachPlayerHasThreeDifferentKeys() {
        assertTrue(new HashSet<Integer>(keys(PlayerControls.P1)).size() == 3);
        assertTrue(new HashSet<Integer>(keys(PlayerControls.P2)).size() == 3);
    }

    @Test
    public void noPlayerKeyIsUsedToPauseOrQuit() {
        for (PlayerControls c : new PlayerControls[] {PlayerControls.P1, PlayerControls.P2}) {
            assertFalse(keys(c).contains(KeyEvent.VK_ESCAPE));
            assertFalse(keys(c).contains(KeyEvent.VK_P));
        }
    }
}