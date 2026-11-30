package screen;

import java.awt.Color;
import java.util.HashSet;
import java.util.Set;
import java.awt.event.KeyEvent;

import engine.Cooldown;
import engine.Core;
import engine.DrawManager;
import engine.GameSettings;
import engine.PlayerControls;
import engine.UiFont;
import engine.VersusMatch;
import engine.soundEngine.Sound;
import engine.soundEngine.SoundManager;
import entity.Bullet;
import entity.BulletPool;
import entity.EnemyShip;
import entity.EnemyShipFormation;
import entity.Entity;
import entity.Ship;

/**
 * Two-player versus mode: P1 and P2 fight one enemy wave and
 * race for the higher score. Kept apart from GameScreen so single-player
 * (items, coins, bosses, VFX) is not touched.
 */
public class VersusScreen extends Screen {

    /** Height of the HUD; bullets above it are removed. */
    private static final int SEPARATION_LINE_HEIGHT = 40;
    /** Time from the end of the match to the next screen. */
    private static final int SCREEN_CHANGE_INTERVAL = 1500;
    /** How long the controls hint shows at the start. */
    private static final int HINT_TIME = 4000;

    /** Enemy wave settings. */
    private final GameSettings gameSettings;
    /** Score, lives and kills for both players. */
    private final VersusMatch match = new VersusMatch();
    /** Ships, index 0 = P1, 1 = P2. */
    private final Ship[] ships = new Ship[2];
    /** Keys, index 0 = P1, 1 = P2. */
    private final PlayerControls[] controls = {PlayerControls.P1, PlayerControls.P2};
    /** The enemy wave. */
    private EnemyShipFormation enemyShipFormation;
    /** Every bullet on screen. */
    private Set<Bullet> bullets;
    /** Pause between the end of the match and leaving the screen. */
    private Cooldown screenFinishedCooldown;
    /** Shows the controls hint for the first seconds. */
    private Cooldown hintCooldown;
    /** True once the match is over. */
    private boolean matchFinished;
    /** True if the players left with ESC. */
    private boolean quit;

    /**
     * @param gameSettings enemy wave settings
     * @param width        screen width
     * @param height       screen height
     * @param fps          frames per second
     */
    public VersusScreen(final GameSettings gameSettings, final int width,
            final int height, final int fps) {
        super(width, height, fps);
        this.gameSettings = gameSettings;
        this.returnCode = 1;
    }

    /** Creates the wave and both ships. */
    public final void initialize() {
        super.initialize();
        this.enemyShipFormation = new EnemyShipFormation(this.gameSettings);
        this.enemyShipFormation.attach(this);
        // Both players fly the Standard ship so the match is fair.
        this.ships[0] = new Ship(0, this.height - 30, Ship.ShipType.STANDARD);
        this.ships[1] = new Ship(0, this.height - 30, Ship.ShipType.STANDARD);
        placeShip(this.ships[0], this.width / 3);
        placeShip(this.ships[1], this.width * 2 / 3);
        this.ships[1].setSkinColor(DrawManager.VERSUS_P2_COLOR); // WBS 3.10.4
        this.bullets = new HashSet<Bullet>();
        this.screenFinishedCooldown = Core.getCooldown(SCREEN_CHANGE_INTERVAL);
        this.hintCooldown = Core.getCooldown(HINT_TIME);
        this.hintCooldown.reset();
    }

    /** @return the finished match, for the results screen */
    public final VersusMatch getMatch() {
        return this.match;
    }

    /** @return true if the players left with ESC instead of finishing */
    public final boolean wasQuit() {
        return this.quit;
    }

    /** Runs the match and returns the next screen code. */
    public final int run() {
        super.run();
        BulletPool.recycle(this.bullets);
        return this.returnCode;
    }

    /** One frame: input, enemies, collisions, drawing, end check. */
    protected final void update() {
        super.update();
        if (this.inputDelay.checkFinished()
                && this.inputManager.isKeyDown(KeyEvent.VK_ESCAPE)) {
            this.quit = true;
            this.isRunning = false;
            return;
        }
        if (this.inputDelay.checkFinished() && !this.matchFinished) {
            updatePlayer(VersusMatch.P1);
            updatePlayer(VersusMatch.P2);
            this.enemyShipFormation.update();
            this.enemyShipFormation.shoot(this.bullets);
        }
        this.ships[0].update();
        this.ships[1].update();
        manageCollisions();
        cleanBullets();
        draw();

        if (!this.matchFinished
                && this.match.isOver(this.enemyShipFormation.isEmpty())) {
            this.matchFinished = true;
            this.screenFinishedCooldown.reset();
            this.logger.info("Versus over: P1 " + this.match.getScore(VersusMatch.P1)
                    + ", P2 " + this.match.getScore(VersusMatch.P2));
        }
        if (this.matchFinished && this.screenFinishedCooldown.checkFinished()) {
            this.isRunning = false;
        }
    }

    /**
     * Moves and fires one player's ship, and tags new bullets with the owner.
     *
     * @param player VersusMatch.P1 or P2
     */
    private void updatePlayer(final int player) {
        Ship ship = this.ships[player - 1];
        PlayerControls keys = this.controls[player - 1];
        if (this.match.isOut(player) || ship.isDestroyed()) {
            return;
        }
        boolean isRightBorder = ship.getPositionX() + ship.getWidth()
                + ship.getSpeed() > this.width - 1;
        boolean isLeftBorder = ship.getPositionX() - ship.getSpeed() < 1;
        if (keys.right(this.inputManager) && !isRightBorder) {
            ship.moveRight();
        }
        if (keys.left(this.inputManager) && !isLeftBorder) {
            ship.moveLeft();
        }
        if (keys.fire(this.inputManager)) {
            Set<Bullet> before = new HashSet<Bullet>(this.bullets);
            if (ship.shoot(this.bullets)) {
                int fired = 0;
                for (Bullet bullet : this.bullets) {
                    if (!before.contains(bullet)) {
                        bullet.setOwner(player); // WBS 3.10.3: kill credit
                        fired++;
                    }
                }
                this.match.recordShots(player, fired);
                SoundManager.getInstance().playSfx(Sound.SHOOT);
            }
        }
    }

    /** Enemy bullets hit players; player bullets hit enemies. */
    private void manageCollisions() {
        Set<Bullet> recyclable = new HashSet<Bullet>();
        for (Bullet bullet : this.bullets) {
            if (bullet.getSpeed() > 0) {
                for (int p = VersusMatch.P1; p <= VersusMatch.P2; p++) {
                    Ship ship = this.ships[p - 1];
                    if (!this.matchFinished && !this.match.isOut(p)
                            && !ship.isDestroyed() && checkCollision(bullet, ship)) {
                        recyclable.add(bullet);
                        ship.destroy();
                        this.match.loseLife(p);
                        SoundManager.getInstance().playSfx(Sound.PLAYER_EXPLOSION);
                        break;
                    }
                }
            } else {
                for (EnemyShip enemy : this.enemyShipFormation) {
                    if (!enemy.isDestroyed() && checkCollision(bullet, enemy)) {
                        this.match.creditKill(bullet.getOwner(), enemy.getPointValue());
                        this.enemyShipFormation.destroy(enemy);
                        SoundManager.getInstance().playSfx(Sound.ENEMY_EXPLOSION);
                        recyclable.add(bullet);
                        break;
                    }
                }
            }
        }
        this.bullets.removeAll(recyclable);
        BulletPool.recycle(recyclable);
    }

    /** Moves bullets and removes the ones that left the screen. */
    private void cleanBullets() {
        Set<Bullet> recyclable = new HashSet<Bullet>();
        for (Bullet bullet : this.bullets) {
            bullet.update();
            if (bullet.getPositionY() < SEPARATION_LINE_HEIGHT
                    || bullet.getPositionY() > this.height) {
                recyclable.add(bullet);
            }
        }
        this.bullets.removeAll(recyclable);
        BulletPool.recycle(recyclable);
    }

    /** Draws ships, enemies, bullets and the versus HUD. */
    private void draw() {
        drawManager.initDrawing(this);
        drawManager.setWorldOffset(0, 0);
        for (int p = VersusMatch.P1; p <= VersusMatch.P2; p++) {
            if (!this.match.isOut(p)) {
                Ship ship = this.ships[p - 1];
                drawManager.drawEntity(ship, ship.getPositionX(), ship.getPositionY());
            }
        }
        this.enemyShipFormation.draw();
        for (Bullet bullet : this.bullets) {
            drawManager.drawEntity(bullet, bullet.getPositionX(), bullet.getPositionY());
        }
        drawManager.drawVersusHud(this, this.match); // WBS 3.10.4
        drawManager.drawHorizontalLine(this, SEPARATION_LINE_HEIGHT - 1);
        if (!this.hintCooldown.checkFinished()) {
            drawHint("P1  " + PlayerControls.P1.getHint(), this.height / 2 + 40);
            drawHint("P2  " + PlayerControls.P2.getHint(), this.height / 2 + 56);
            drawHint("ESC QUIT", this.height / 2 + 72);
        }
        drawManager.completeDrawing(this);
    }

    /**
     * Draws one grey, centred hint line in the empty middle of the screen
     * (the bottom is where the ships are).
     *
     * @param text the hint
     * @param y    baseline
     */
    private void drawHint(final String text, final int y) {
        int w = drawManager.stringWidth(text, UiFont.HINT);
        drawManager.drawString(text, UiFont.HINT, Color.GRAY, (this.width - w) / 2, y);
    }

    /**
     * Centres a ship on an x position.
     *
     * @param ship    the ship
     * @param centreX x the ship's centre should sit on
     */
    private static void placeShip(final Ship ship, final int centreX) {
        ship.setPositionX(centreX - ship.getWidth() / 2);
    }

    /**
     * Box collision test, same rule as GameScreen.
     *
     * @param a first entity
     * @param b second entity
     * @return true if they overlap
     */
    private static boolean checkCollision(final Entity a, final Entity b) {
        int distanceX = Math.abs(a.getPositionX() + a.getWidth() / 2
                - (b.getPositionX() + b.getWidth() / 2));
        int distanceY = Math.abs(a.getPositionY() + a.getHeight() / 2
                - (b.getPositionY() + b.getHeight() / 2));
        return distanceX < a.getWidth() / 2 + b.getWidth() / 2
                && distanceY < a.getHeight() / 2 + b.getHeight() / 2;
    }
}