import java.awt.Color;
import java.awt.event.KeyEvent;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * GameTest class
 * A standalone JUnit 5 test suite covering the project's core gameplay behaviors
 * (player movement/boundaries, projectile collisions, enemy death and chasing,
 * the coin/upgrade economy, wave progression, the defeat condition, and the
 * save/load round trip).
 *
 * <p>Several behaviors live inside GamePanel's private, timer-driven methods
 * ({@code processCollisions}, {@code processWave}, {@code processWorkbench},
 * {@code nextWave}). To exercise them deterministically each test runs its setup
 * and logic invocation inside a single {@link SwingUtilities#invokeAndWait}
 * block on the Event Dispatch Thread; because the panel's animation {@code Timer}
 * also fires on the EDT, it cannot interleave with our block, so no background
 * frame mutates state mid-test. Every GamePanel built for a test is given an
 * alive player immediately so the wave/death logic never spuriously clears the
 * board or deletes the save file.</p>
 *
 * <p>Note: requirement #12 (Victory condition) is intentionally omitted because
 * the game has no terminal victory state implemented (waves are endless and only
 * a defeat condition exists).</p>
 *
 * @author Purdue CS
 * @version December 1, 2026
 */
class GameTest {

    // Path to the player sprite used to build a real, image-backed PixelSprite.
    private static final String PLAYER_IMG = "Sprites/PlayerIdle/player_idle_01.png";
    // Virtual arena size used for movement/boundary tests (matches the game window).
    private static final int W = 800;
    private static final int H = 600;

    // GamePanel's wave phase constants (private).
    private static final int PHASE_SPAWNING = 0;
    private static final int PHASE_FIGHTING = 1;

    // Workbench economy constants (mirror GamePanel's private values).
    private static final int BASE_BULLET_DAMAGE = 10;
    private static final int DAMAGE_PER_UPGRADE = 5;
    private static final int UPGRADE_COST_STEP = 2;
    private static final int INITIAL_UPGRADE_COST = 5;
    private static final int WORKBENCH_PROMPT_RANGE = 110;

    // ---- Reflection helpers -------------------------------------------------

    /*
     * Finds a declared field by name anywhere in the object's class hierarchy,
     * making it accessible. Throws a checked-style failure if it is absent.
     */
    private static Field findField(Object target, String name) {
        Class<?> c = target.getClass();
        while (c != null) {
            try {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException e) {
                c = c.getSuperclass();
            }
        }
        throw new RuntimeException("No such field: " + name + " on " + target.getClass());
    }

    private static Object getField(Object target, String name) {
        try {
            return findField(target, name).get(target);
        } catch (IllegalAccessException e) {
            throw new RuntimeException(e);
        }
    }

    @SuppressWarnings("unchecked")
    private static ArrayList<Sprite> getSprites(GamePanel panel) {
        return (ArrayList<Sprite>) getField(panel, "sprites");
    }

    @SuppressWarnings("unchecked")
    private static ArrayList<Sprite> getPending(GamePanel panel) {
        return (ArrayList<Sprite>) getField(panel, "pendingSprites");
    }

    @SuppressWarnings("unchecked")
    private static Set<Integer> getPressedKeys(GamePanel panel) {
        return (Set<Integer>) getField(panel, "pressedKeys");
    }

    private static void setField(Object target, String name, Object value) {
        try {
            findField(target, name).set(target, value);
        } catch (IllegalAccessException e) {
            throw new RuntimeException(e);
        }
    }

    private static void setInt(GamePanel panel, String name, int value) {
        setField(panel, name, value);
    }

    private static int getInt(GamePanel panel, String name) {
        return (Integer) getField(panel, name);
    }

    private static boolean getBool(GamePanel panel, String name) {
        return (Boolean) getField(panel, name);
    }

    /*
     * Invokes a no-arg private method on the panel reflectively.
     */
    private static void invoke(GamePanel panel, String method) {
        try {
            Method m = GamePanel.class.getDeclaredMethod(method);
            m.setAccessible(true);
            m.invoke(panel);
        } catch (Exception e) {
            throw new RuntimeException("Failed to invoke " + method, e);
        }
    }

    /** A unit of work that may throw a checked exception. */
    @FunctionalInterface
    private interface EdtTask {
        void run() throws Exception;
    }

    /*
     * Runs the given task on the Event Dispatch Thread, blocking until complete.
     * Any thrown exception/error is propagated to the calling (test) thread.
     */
    private static void onEdt(EdtTask task) throws Exception {
        final Exception[] ex = new Exception[1];
        final Error[] err = new Error[1];
        SwingUtilities.invokeAndWait(() -> {
            try {
                task.run();
            } catch (Exception e) {
                ex[0] = e;
            } catch (Error e) {
                err[0] = e;
            }
        });
        if (ex[0] != null) {
            throw ex[0];
        }
        if (err[0] != null) {
            throw err[0];
        }
    }

    /*
     * Builds a GamePanel on the EDT that already owns an ALIVE player positioned
     * at the center. Returning an alive-player panel prevents the background
     * wave/death logic from clearing the board or deleting the save file.
     */
    private GamePanel freshPanel() throws Exception {
        final GamePanel[] box = new GamePanel[1];
        onEdt(() -> {
            GamePanel p = new GamePanel(Color.decode("#1d2c11"));
            PixelSprite player = new PixelSprite(PLAYER_IMG, 400, 300);
            p.addSprite(player);
            p.setPlayer(player);
            box[0] = p;
        });
        assertNotNull(box[0]);
        return box[0];
    }

    // ---- 1. Player movement -------------------------------------------------

    @Test
    @DisplayName("1. Player moves in the correct direction")
    void test01PlayerMovesInCorrectDirection() {
        // Right (D) increases x, left (A) decreases x, up (W) decreases y,
        // down (S) increases y (screen coordinates have y growing downward).
        Set<Integer> right = new HashSet<>();
        right.add(KeyEvent.VK_D);
        PixelSprite pR = new PixelSprite(PLAYER_IMG, 400, 300);
        double xBefore = pR.getX();
        pR.update(right, W, H);
        assertTrue(pR.getX() > xBefore, "D should move the player right (+x)");

        Set<Integer> left = new HashSet<>();
        left.add(KeyEvent.VK_A);
        PixelSprite pL = new PixelSprite(PLAYER_IMG, 400, 300);
        xBefore = pL.getX();
        pL.update(left, W, H);
        assertTrue(pL.getX() < xBefore, "A should move the player left (-x)");

        Set<Integer> up = new HashSet<>();
        up.add(KeyEvent.VK_W);
        PixelSprite pU = new PixelSprite(PLAYER_IMG, 400, 300);
        double yBefore = pU.getY();
        pU.update(up, W, H);
        assertTrue(pU.getY() < yBefore, "W should move the player up (-y)");

        Set<Integer> down = new HashSet<>();
        down.add(KeyEvent.VK_S);
        PixelSprite pD = new PixelSprite(PLAYER_IMG, 400, 300);
        yBefore = pD.getY();
        pD.update(down, W, H);
        assertTrue(pD.getY() > yBefore, "S should move the player down (+y)");
    }

    // ---- 2. Player boundaries ----------------------------------------------

    @Test
    @DisplayName("2. Player cannot leave the arena")
    void test02PlayerBoundaries() {
        // Start pinned at the top-left and hammer the up/left keys; the player
        // must never go negative, then hammer down/right and stay within bounds.
        PixelSprite player = new PixelSprite(PLAYER_IMG, 0, 0);
        Set<Integer> upLeft = new HashSet<>();
        upLeft.add(KeyEvent.VK_W);
        upLeft.add(KeyEvent.VK_A);
        for (int i = 0; i < 200; i++) {
            player.update(upLeft, W, H);
        }
        assertTrue(player.getX() >= 0.0, "player x must not fall below 0");
        assertTrue(player.getY() >= 0.0, "player y must not fall below 0");

        Set<Integer> downRight = new HashSet<>();
        downRight.add(KeyEvent.VK_S);
        downRight.add(KeyEvent.VK_D);
        for (int i = 0; i < 400; i++) {
            player.update(downRight, W, H);
        }
        assertTrue(player.getX() + player.getHitWidth() <= W,
                "player must stay inside the right edge");
        assertTrue(player.getY() + player.getHitHeight() <= H,
                "player must stay inside the bottom edge");
    }

    // ---- 3. Bullet collision -> zombie loses health -------------------------

    @Test
    @DisplayName("3. Bullet collision causes the zombie to lose health")
    void test03BulletCollisionDamagesZombie() throws Exception {
        final int[] healthBefore = new int[1];
        final int[] healthAfter = new int[1];
        final boolean[] bulletSpent = new boolean[1];
        onEdt(() -> {
            GamePanel p = freshPanelInline();
            Zombie z = new Zombie(100, 100, p);
            Bullet b = new Bullet(100, 100, 101, 100); // overlaps the zombie
            getSprites(p).add(z);
            getSprites(p).add(b);
            healthBefore[0] = z.getHealth();
            invoke(p, "processCollisions");
            healthAfter[0] = z.getHealth();
            bulletSpent[0] = !b.isAlive();
        });
        assertEquals(BASE_BULLET_DAMAGE, healthBefore[0] - healthAfter[0],
                "a bullet hit should deal the base bullet damage");
        assertTrue(bulletSpent[0], "the bullet should be consumed on impact");
    }

    // ---- 4. Enemy death -> removed when health reaches zero -----------------

    @Test
    @DisplayName("4. Enemy is removed when its health reaches zero")
    void test04EnemyDiesAndDropsCoin() throws Exception {
        final boolean[] dead = new boolean[1];
        final boolean[] coinDropped = new boolean[1];
        onEdt(() -> {
            GamePanel p = freshPanelInline();
            Zombie z = new Zombie(100, 100, p);
            // Reduce to a one-shot level so a single bullet is lethal.
            z.damage(z.getHealth() - BASE_BULLET_DAMAGE);
            Bullet b = new Bullet(100, 100, 101, 100);
            getSprites(p).add(z);
            getSprites(p).add(b);
            invoke(p, "processCollisions");
            // The panel prunes any sprite whose isAlive() is false, so the dead
            // enemy reports not-alive and is therefore removed next cycle.
            dead[0] = !z.isAlive();
            // A lethal hit also drops a collectible coin (buffered to pending).
            coinDropped[0] = getPending(p).stream().anyMatch(s -> s instanceof Coin);
        });
        assertTrue(dead[0], "an enemy at zero health must report !isAlive() so it is removed");
        assertTrue(coinDropped[0], "a slain enemy should drop a coin");
    }

    // ---- 5. Zombie movement -> closes on the player -------------------------

    @Test
    @DisplayName("5. Zombie moves closer to the player")
    void test05ZombieMovesCloserToPlayer() throws Exception {
        final double[] distBefore = new double[1];
        final double[] distAfter = new double[1];
        onEdt(() -> {
            GamePanel p = freshPanelInline();
            Sprite player = p.getPlayer();
            Zombie z = new Zombie(740, 560, p); // spawned near the bottom-right
            double dpx = (player.getX() + player.getHitWidth() / 2.0)
                    - (z.getX() + z.getHitWidth() / 2.0);
            double dpy = (player.getY() + player.getHitHeight() / 2.0)
                    - (z.getY() + z.getHitHeight() / 2.0);
            distBefore[0] = Math.hypot(dpx, dpy);
            z.update(new HashSet<>(), W, H); // advance one frame toward the player
            dpx = (player.getX() + player.getHitWidth() / 2.0)
                    - (z.getX() + z.getHitWidth() / 2.0);
            dpy = (player.getY() + player.getHitHeight() / 2.0)
                    - (z.getY() + z.getHitHeight() / 2.0);
            distAfter[0] = Math.hypot(dpx, dpy);
        });
        assertTrue(distAfter[0] < distBefore[0],
                "the zombie should reduce its distance to the player each frame");
    }

    // ---- 6. Wizard fireball collision -> player loses health ----------------

    @Test
    @DisplayName("6. Wizard fireball collision makes the player lose health")
    void test06FireballDamagesPlayer() throws Exception {
        final int[] before = new int[1];
        final int[] after = new int[1];
        final boolean[] spent = new boolean[1];
        onEdt(() -> {
            GamePanel p = freshPanelInline();
            Sprite player = p.getPlayer();
            Fireball f = new Fireball(400, 300, 401, 300, 20); // overlaps player, 20 dmg
            getSprites(p).add(f);
            before[0] = player.getHealth();
            invoke(p, "processCollisions");
            after[0] = player.getHealth();
            spent[0] = !f.isAlive();
        });
        assertEquals(20, before[0] - after[0], "the fireball should deal its configured damage");
        assertTrue(spent[0], "the fireball should be consumed when it hits the player");
    }

    // ---- 7. Coin collection -> balance increases ----------------------------

    @Test
    @DisplayName("7. Coin collection increases the player's balance")
    void test07CoinCollectionIncreasesBalance() throws Exception {
        final int[] coinsBefore = new int[1];
        final int[] coinsAfter = new int[1];
        onEdt(() -> {
            GamePanel p = freshPanelInline();
            Sprite player = p.getPlayer();
            Coin c = new Coin(player.getX(), player.getY()); // overlap the player
            getSprites(p).add(c);
            coinsBefore[0] = getInt(p, "coinCount");
            invoke(p, "processCollisions");
            coinsAfter[0] = getInt(p, "coinCount");
        });
        assertEquals(coinsBefore[0] + 1, coinsAfter[0],
                "collecting a coin should increment the balance by one");
    }

    // ---- 8. Weapon upgrade -> coins decrease, damage increases --------------

    @Test
    @DisplayName("8. Weapon upgrade decreases coins and increases damage")
    void test08WeaponUpgradeApplies() throws Exception {
        final int[] coinsBefore = new int[1];
        final int[] coinsAfter = new int[1];
        final int[] bonusBefore = new int[1];
        final int[] bonusAfter = new int[1];
        final int[] costBefore = new int[1];
        final int[] costAfter = new int[1];
        onEdt(() -> {
            GamePanel p = freshPanelInline();
            placePlayerAtWorkbench(p);
            setInt(p, "coinCount", 100);
            getPressedKeys(p).add(KeyEvent.VK_E);
            setField(p, "upgradeKeyWasDown", false);
            coinsBefore[0] = getInt(p, "coinCount");
            bonusBefore[0] = getInt(p, "damageBonus");
            costBefore[0] = getInt(p, "upgradeCost");
            invoke(p, "processWorkbench");
            coinsAfter[0] = getInt(p, "coinCount");
            bonusAfter[0] = getInt(p, "damageBonus");
            costAfter[0] = getInt(p, "upgradeCost");
        });
        assertEquals(coinsBefore[0] - INITIAL_UPGRADE_COST, coinsAfter[0],
                "the upgrade should spend the current coin cost");
        assertEquals(bonusBefore[0] + DAMAGE_PER_UPGRADE, bonusAfter[0],
                "the upgrade should add its damage bonus");
        assertEquals(costBefore[0] + UPGRADE_COST_STEP, costAfter[0],
                "the next upgrade cost should increase");
    }

    // ---- 9. Insufficient upgrade funds -> purchase rejected -----------------

    @Test
    @DisplayName("9. Upgrade with insufficient funds is rejected")
    void test09InsufficientUpgradeFundsRejected() throws Exception {
        final int[] coinsAfter = new int[1];
        final int[] bonusAfter = new int[1];
        final int[] upgradeCountAfter = new int[1];
        onEdt(() -> {
            GamePanel p = freshPanelInline();
            placePlayerAtWorkbench(p);
            setInt(p, "coinCount", INITIAL_UPGRADE_COST - 1); // one short of the cost
            getPressedKeys(p).add(KeyEvent.VK_E);
            setField(p, "upgradeKeyWasDown", false);
            invoke(p, "processWorkbench");
            coinsAfter[0] = getInt(p, "coinCount");
            bonusAfter[0] = getInt(p, "damageBonus");
            upgradeCountAfter[0] = getInt(p, "upgradeCount");
        });
        assertEquals(INITIAL_UPGRADE_COST - 1, coinsAfter[0],
                "coins should be unchanged when the purchase is rejected");
        assertEquals(0, bonusAfter[0], "no damage bonus should be granted on a rejected upgrade");
        assertEquals(0, upgradeCountAfter[0], "upgrade count should remain zero when rejected");
    }

    // ---- 10. Wave progression -> next wave begins after enemies die ---------

    @Test
    @DisplayName("10. Wave progresses after all enemies are slain")
    void test10WaveProgression() throws Exception {
        final boolean[] overlayShown = new boolean[1];
        final int[] waveBefore = new int[1];
        final int[] waveAfter = new int[1];
        onEdt(() -> {
            GamePanel p = freshPanelInline();
            // Put the panel in the fighting phase with no living enemies left.
            setInt(p, "wavePhase", PHASE_FIGHTING);
            getSprites(p).removeIf(Sprite::isEnemy);
            waveBefore[0] = getInt(p, "waveNumber");
            invoke(p, "processWave");
            overlayShown[0] = getBool(p, "waveCompleteOverlay");
            // Continue from the between-waves menu advances to the next wave.
            invoke(p, "nextWave");
            waveAfter[0] = getInt(p, "waveNumber");
        });
        assertTrue(overlayShown[0],
                "clearing the last enemy should open the wave-complete overlay");
        assertEquals(waveBefore[0] + 1, waveAfter[0],
                "continuing after a cleared wave should increment the wave number");
    }

    // ---- 11. Defeat condition -> player loses at zero health ----------------

    @Test
    @DisplayName("11. Player is defeated when health reaches zero")
    void test11DefeatCondition() throws Exception {
        final boolean[] gameOver = new boolean[1];
        onEdt(() -> {
            GamePanel p = freshPanelInline();
            assertFalse(getBool(p, "gameOver"), "a fresh panel should not be game over");
            p.damagePlayer(1000); // drive the player's health to zero
            assertFalse(p.getPlayer().isAlive(), "the player should be dead");
            invoke(p, "processWave"); // the wave loop doubles as the death detector
            gameOver[0] = getBool(p, "gameOver");
        });
        assertTrue(gameOver[0], "the game should end when the player's health reaches zero");
    }

    // ---- 13. Saving ---------------------------------------------------------

    @Test
    @DisplayName("13. Game state is successfully written to a file")
    void test13SavingWritesFile() {
        Path save = Path.of(SaveData.SAVE_FILE);
        try {
            SaveData.delete(); // start clean
            assertFalse(Files.exists(save), "save file should be absent after delete");
            SaveData.save(7, 3, 42, 19);
            assertTrue(SaveData.exists(), "saving should create the save file");
            String line = Files.readString(save).trim();
            assertEquals("7,3,42,19", line, "the file should contain wave,upgrades,health,coins");
        } catch (Exception e) {
            fail("Saving threw an exception: " + e.getMessage());
        } finally {
            SaveData.delete();
        }
    }

    // ---- 14. Loading --------------------------------------------------------

    @Test
    @DisplayName("14. Saved health, coins, wave and upgrades are restored")
    void test14LoadingRestoresFields() {
        try {
            SaveData.save(5, 2, 77, 30);
            SaveData loaded = SaveData.load();
            assertNotNull(loaded, "load should return a record for an existing save");
            assertEquals(5, loaded.getWave(), "wave should be restored");
            assertEquals(2, loaded.getUpgrades(), "upgrades should be restored");
            assertEquals(77, loaded.getHealth(), "health should be restored");
            assertEquals(30, loaded.getCoins(), "coins should be restored");
        } catch (Exception e) {
            fail("Loading threw an exception: " + e.getMessage());
        } finally {
            SaveData.delete();
        }
    }

    // ---- 15. Save/load round trip ------------------------------------------

    @Test
    @DisplayName("15. A save/load round trip preserves the entire game state")
    void test15SaveLoadRoundTrip() {
        try {
            int wave = 4;
            int upgrades = 6;
            int health = 88;
            int coins = 123;
            SaveData original = new SaveData(wave, upgrades, health, coins);
            SaveData.save(original.getWave(), original.getUpgrades(),
                    original.getHealth(), original.getCoins());
            SaveData restored = SaveData.load();
            assertNotNull(restored);
            assertEquals(original.getWave(), restored.getWave());
            assertEquals(original.getUpgrades(), restored.getUpgrades());
            assertEquals(original.getHealth(), restored.getHealth());
            assertEquals(original.getCoins(), restored.getCoins());
        } catch (Exception e) {
            fail("Round trip threw an exception: " + e.getMessage());
        } finally {
            SaveData.delete();
        }
    }

    // ---- Internal EDT helpers ----------------------------------------------

    /*
     * Like {@link #freshPanel()} but intended to be called while already on the
     * EDT (inside an onEdt block), so it does not re-enter invokeAndWait.
     */
    private GamePanel freshPanelInline() {
        GamePanel p = new GamePanel(Color.decode("#1d2c11"));
        PixelSprite player = new PixelSprite(PLAYER_IMG, 400, 300);
        p.addSprite(player);
        p.setPlayer(player);
        return p;
    }

    /*
     * Co-locates the living player with the workbench (both centers equal) so the
     * proximity check in processWorkbench succeeds without relying on the panel
     * ever having been laid out.
     */
    private void placePlayerAtWorkbench(GamePanel p) {
        Workbench bench = (Workbench) getField(p, "workbench");
        setField(bench, "x", 400.0);
        setField(bench, "y", 300.0);
        Sprite player = p.getPlayer();
        setField(player, "x", 400.0);
        setField(player, "y", 300.0);
        // Sanity: centers coincide, well within the prompt range.
        assertTrue(Math.hypot((player.getX() + player.getHitWidth() / 2.0)
                - (bench.getX() + bench.getHitWidth() / 2.0),
                (player.getY() + player.getHitHeight() / 2.0)
                        - (bench.getY() + bench.getHitHeight() / 2.0))
                <= WORKBENCH_PROMPT_RANGE);
    }
}
