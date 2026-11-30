package engine;

/**
 * Score, lives and kills for both players in versus mode.
 *
 * Rules:
 * - Both players fight the same enemy wave; player bullets never hit the
 *   other player.
 * - Each kill scores for the player whose bullet made it.
 * - Each player has {@link #START_LIVES} lives; a player with 0 lives is out.
 * - The match ends when the wave is cleared or both players are out.
 *  Higher score wins; equal scores go to the player with more lives
 *   left; still equal is a draw.
 */
public final class VersusMatch {

    /** Player 1 number (also the Bullet owner value). */
    public static final int P1 = 1;
    /** Player 2 number (also the Bullet owner value). */
    public static final int P2 = 2;
    /** Lives each player starts with. */
    public static final int START_LIVES = 3;

    /** how a match ended. */
    public enum Result {
        /** Player 1 won. */
        P1_WINS("P1 WINS"),
        /** Player 2 won. */
        P2_WINS("P2 WINS"),
        /** Same score and same lives. */
        DRAW("DRAW");

        /** Text for the results screen. */
        private final String text;

        /** @param text text for the results screen */
        Result(final String text) {
            this.text = text;
        }

        /** @return text for the results screen, e.g. "P1 WINS" */
        public String getText() {
            return this.text;
        }
    }

    /** Score per player, index 0 = P1, 1 = P2. */
    private final int[] score = new int[2];
    /** Lives left per player. */
    private final int[] lives = {START_LIVES, START_LIVES};
    /** Enemies destroyed per player. */
    private final int[] kills = new int[2];
    /** Bullets fired per player. */
    private final int[] shots = new int[2];

    /**
     * Credits a destroyed enemy to the player who fired the bullet.
     * Bullets with no player owner (enemy or unknown) score nothing.
     *
     * @param owner  Bullet.getOwner() of the bullet that hit
     * @param points the enemy's point value
     * @return true if a player was credited
     */
    public boolean creditKill(final int owner, final int points) {
        if (!isPlayer(owner)) {
            return false;
        }
        this.score[owner - 1] += points;
        this.kills[owner - 1]++;
        return true;
    }

    /**
     * Takes one life from a player who was hit. Does nothing if the
     * player is already out.
     *
     * @param player P1 or P2
     * @return lives the player has left
     */
    public int loseLife(final int player) {
        check(player);
        if (this.lives[player - 1] > 0) {
            this.lives[player - 1]--;
        }
        return this.lives[player - 1];
    }

    /**
     * Adds fired bullets to a player's shot count.
     *
     * @param player P1 or P2
     * @param count  bullets fired (Two Way ships fire 2)
     */
    public void recordShots(final int player, final int count) {
        check(player);
        this.shots[player - 1] += Math.max(0, count);
    }

    /**
     * @param player P1 or P2
     * @return true if the player has no lives left
     */
    public boolean isOut(final int player) {
        check(player);
        return this.lives[player - 1] == 0;
    }

    /**
     * @param waveCleared true when every enemy is destroyed
     * @return true when the match is finished
     */
    public boolean isOver(final boolean waveCleared) {
        return waveCleared || (isOut(P1) && isOut(P2));
    }

    /**
     * @param player P1 or P2
     * @return the player's score
     */
    public int getScore(final int player) {
        check(player);
        return this.score[player - 1];
    }

    /**
     * @param player P1 or P2
     * @return the player's lives left
     */
    public int getLives(final int player) {
        check(player);
        return this.lives[player - 1];
    }

    /**
     * @param player P1 or P2
     * @return enemies the player destroyed
     */
    public int getKills(final int player) {
        check(player);
        return this.kills[player - 1];
    }

    /**
     * @param player P1 or P2
     * @return bullets the player fired
     */
    public int getShots(final int player) {
        check(player);
        return this.shots[player - 1];
    }

    /**
     * @param n a player number
     * @return true if {@code n} is P1 or P2
     */
    private static boolean isPlayer(final int n) {
        return n == P1 || n == P2;
    }

    /**
     * Rejects player numbers other than P1 / P2.
     *
     * @param player the number to check
     */
    private static void check(final int player) {
        if (!isPlayer(player)) {
            throw new IllegalArgumentException("Player must be 1 or 2, got " + player);
        }
    }

    /**
     * decides the winner. Higher score wins; equal scores go
     * to the player with more lives left; otherwise it is a draw.
     *
     * @return P1_WINS, P2_WINS or DRAW
     */
    public Result result() {
        int byScore = Integer.compare(this.score[0], this.score[1]);
        int decider = byScore != 0 ? byScore
                : Integer.compare(this.lives[0], this.lives[1]);
        if (decider > 0) {
            return Result.P1_WINS;
        }
        if (decider < 0) {
            return Result.P2_WINS;
        }
        return Result.DRAW;
    }
}