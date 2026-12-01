import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Random;
import java.util.Set;

/**
 * GamePanel class
 * A class that extends JPanel
 * Constructor sets background color, initializes the sprite array, and starts an animation timer
 *
 * @author Purdue CS
 * @version April 10, 2026
 */

class GamePanel extends JPanel {
    // A list that contains the sprites to be animated
    private final ArrayList<Sprite> sprites;
    // Buffer for sprites added during update/collision phases to avoid ConcurrentModificationException
    private final ArrayList<Sprite> pendingSprites;
    // The set of key codes currently being held down
    private final Set<Integer> pressedKeys;
    // The player sprite (the one driven by WASD input), if any
    private Sprite player;

    // Health bar geometry (bottom-left corner) and colors
    private static final int BAR_WIDTH = 200;
    private static final int BAR_HEIGHT = 20;
    private static final int BAR_MARGIN = 20;
    private static final Color BAR_FILL_COLOR = Color.GREEN;
    private static final Color BAR_BORDER_COLOR = Color.BLACK;
    private static final Color BAR_TEXT_COLOR = Color.WHITE;

    // Number of coins the player has collected
    private int coinCount;
    // Coin counter HUD geometry (top-left corner)
    private static final int COIN_MARGIN = 20;
    private static final Color COIN_TEXT_COLOR = Color.WHITE;

    // Workbench upgrade system. The workbench is a static sprite placed above
    // the map center; standing near it lets the player press E to buy a
    // permanent +5 damage buff. Each purchase raises the coin cost by 2.
    private Workbench workbench;
    private int upgradeCount;
    private int upgradeCost;
    // Permanent damage bonus added to each bullet from upgrades
    private int damageBonus;
    // Base damage of a player bullet before any upgrade bonus
    private static final int BASE_BULLET_DAMAGE = 10;
    private static final int DAMAGE_PER_UPGRADE = 5;
    private static final int UPGRADE_COST_STEP = 2;
    private static final int INITIAL_UPGRADE_COST = 5;
    // Key code that triggers an upgrade when pressed near the workbench
    private static final int UPGRADE_KEY = KeyEvent.VK_E;
    // Whether the interact key was held last frame (for edge-triggered presses)
    private boolean upgradeKeyWasDown;
    // Timestamp (epoch ms) until which the "+5 damage" confirmation is shown
    private long damageFlashUntil;
    // Proximity (pixels) within which the upgrade prompt appears near the bench
    private static final int WORKBENCH_PROMPT_RANGE = 110;
    private static final Color PROMPT_TEXT_COLOR = Color.WHITE;
    private static final Color DAMAGE_FLASH_COLOR = Color.GREEN;

    // Lucky block spawn scheduling: only one active at a time, reappearing every
    // 10-30 seconds. nextLuckyBlockTime is the System.currentTimeMillis() epoch at
    // which the next block may appear.
    private final Random rand;
    private LuckyBlock activeLuckyBlock;
    private long nextLuckyBlockTime;
    private static final int LUCKY_BLOCK_MIN_DELAY_MS = 10000;
    private static final int LUCKY_BLOCK_MAX_DELAY_MS = 30000;
    // Margin used to keep a spawned lucky block fully on screen
    private static final int LUCKY_BLOCK_MARGIN = 60;

    // ---- Wave progression ----
    // Wave 1 spawns 5 zombies and 1 wizard; each subsequent wave adds 2 zombies
    // and 1 wizard. Enemy max health grows 10% per wave (compounding). During a
    // wave's spawn phase, one enemy appears each second, zombies first, then
    // wizards. Once every enemy in a wave is slain, a 5-second break runs before
    // the next wave begins. Player health, coins, and upgrades persist because
    // they are never reset between waves.
    private int waveNumber;
    // Remaining un-spawned enemies for the current wave's spawn phase
    private int zombiesToSpawn;
    private int wizardsToSpawn;
    // Timestamp of the most recent spawn (for the one-per-second cadence)
    private long lastSpawnTime;
    // Whether the wave/death system has ended (player died)
    private boolean gameOver;
    // Epoch ms at which the between-wave break ends; 0 when not on break
    private long breakUntil;
    // The three phases of the wave state machine
    private static final int PHASE_SPAWNING = 0;
    private static final int PHASE_FIGHTING = 1;
    private static final int PHASE_BREAKING = 2;
    private int wavePhase;
    private static final int STARTING_ZOMBIES = 5;
    private static final int STARTING_WIZARDS = 1;
    private static final int ZOMBIES_PER_WAVE_STEP = 2;
    private static final int WIZARDS_PER_WAVE_STEP = 1;
    private static final double HEALTH_SCALE_PER_WAVE = 1.10;
    private static final long SPAWN_INTERVAL_MS = 1000;
    private static final long BREAK_DURATION_MS = 5000;
    // Margin from the map edge used when spawning enemies
    private static final int ENEMY_SPAWN_MARGIN = 40;

    // Swing components layered on top of the canvas
    private JLabel waveLabel;
    private JLabel deathLabel;
    private JButton restartButton;
    // Invoked by the restart button to tear down this session and start a new one
    private Runnable onRestart;

    // Between-waves save/exit menu. When a wave is cleared the game pauses and
    // layers a "Wave X complete!" overlay with Continue and Save and Exit
    // buttons over the canvas. While this overlay is open, the wave state
    // machine is frozen so enemies do not spawn behind the menu.
    private boolean waveCompleteOverlay;
    private JLabel waveCompleteLabel;
    private JButton continueButton;
    private JButton saveExitButton;
    // Invoked by the Save and Exit button after writing the CSV save file
    private Runnable onSaveExit;

    public GamePanel(Color color) {
        sprites = new ArrayList<>();
        pendingSprites = new ArrayList<>();
        pressedKeys = new HashSet<>();
        this.coinCount = 0;
        this.rand = new Random();
        this.activeLuckyBlock = null;
        this.nextLuckyBlockTime = System.currentTimeMillis() + randomLuckyBlockDelay();
        // Wave state: begin at wave 1 immediately spawning
        this.waveNumber = 1;
        this.zombiesToSpawn = zombiesForWave(this.waveNumber);
        this.wizardsToSpawn = wizardsForWave(this.waveNumber);
        this.lastSpawnTime = 0;
        this.gameOver = false;
        this.breakUntil = 0;
        this.wavePhase = PHASE_SPAWNING;
        setLayout(null);
        this.waveLabel = new JLabel("Wave " + this.waveNumber);
        this.waveLabel.setForeground(Color.WHITE);
        this.waveLabel.setFont(this.waveLabel.getFont().deriveFont(Font.BOLD, 22f));
        this.waveLabel.setHorizontalAlignment(SwingConstants.CENTER);
        add(this.waveLabel);
        // Upgrade economy + workbench sprite (self-anchors above map center)
        this.upgradeCount = 0;
        this.upgradeCost = INITIAL_UPGRADE_COST;
        this.damageBonus = 0;
        this.upgradeKeyWasDown = false;
        this.damageFlashUntil = 0;
        this.workbench = new Workbench();
        sprites.add(this.workbench);
        setFocusable(true);
        setBackground(color);

        // Listen for key presses/releases so the player can move with WASD
        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                pressedKeys.add(e.getKeyCode());
            }

            @Override
            public void keyReleased(KeyEvent e) {
                pressedKeys.remove(e.getKeyCode());
            }
        });

        // Listen for mouse clicks so the player can shoot a bullet toward the cursor
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (gameOver) {
                    return;
                }
                // Fire from the center of the player so the bullet starts at the sprite
                double originX = player != null ? player.getX() + player.getHitWidth() / 2.0 : getWidth() / 2.0;
                double originY = player != null ? player.getY() + player.getHitHeight() / 2.0 : getHeight() / 2.0;
                sprites.add(new Bullet(originX, originY, e.getX(), e.getY()));
            }
        });

        // Sets a basic timer that updates and repaints the sprites on a set interval
        new Timer(16, e -> {
            // Let every sprite react to the current input state first
            for (Sprite s : sprites) {
                s.update(pressedKeys, getWidth(), getHeight());
            }
            // Flush any sprites added during the update phase (e.g. wizard fireballs)
            sprites.addAll(pendingSprites);
            pendingSprites.clear();
            // Schedule/collect the once-at-a-time lucky block power-up
            processLuckyBlock();
            // Handle proximity prompt and E-key upgrades at the workbench
            processWorkbench();
            // Resolve bullet/enemy collisions and prune dead sprites
            processCollisions();
            Iterator<Sprite> it = sprites.iterator();
            while (it.hasNext()) {
                Sprite dead = it.next();
                if (!dead.isAlive()) {
                    // Clear the tracked lucky block reference once its sprite dies
                    if (dead == activeLuckyBlock) {
                        activeLuckyBlock = null;
                    }
                    it.remove();
                }
            }
            // Advance the wave state machine (spawning, breaks, death)
            processWave();
            repaint();
        }).start();
    }

    /*
     * Resolves all projectile and pickup collisions each frame:
     * - Player bullets damage enemies on contact; a slain enemy drops a coin.
     * - Enemy fireballs damage the player on contact.
     * - Coins overlapping the player are collected, incrementing the counter.
     */
    private void processCollisions() {
        for (Sprite projectile : sprites) {
            if (!projectile.isAlive()) {
                continue;
            }

            // Player bullets hitting enemies
            if (projectile instanceof Bullet) {
                for (Sprite target : sprites) {
                    if (!target.isEnemy() || !target.isAlive()) {
                        continue;
                    }
                    if (overlaps(projectile, target)) {
                        ((Bullet) projectile).kill();
                        target.damage(BASE_BULLET_DAMAGE + damageBonus);
                        // A lethal hit drops a coin at the enemy's position
                        if (!target.isAlive()) {
                            spawnCoin(target.getX(), target.getY());
                        }
                        break;
                    }
                }
            }

            // Enemy fireballs hitting the player
            if (projectile instanceof Fireball && player != null && player.isAlive()) {
                if (overlaps(projectile, player)) {
                    ((Fireball) projectile).kill();
                    player.damage(((Fireball) projectile).getDamage());
                }
            }

            // Coins collected by touching the player
            if (projectile instanceof Coin && player != null && player.isAlive()) {
                if (overlaps(projectile, player)) {
                    ((Coin) projectile).kill();
                    this.coinCount++;
                }
            }
        }
    }

    /*
     * Spawns a collectible coin at the given position via the pending buffer, so
     * it is safely added outside the sprites iteration.
     *
     * @param x the coin's x position
     * @param y the coin's y position
     */
    private void spawnCoin(double x, double y) {
        pendingSprites.add(new Coin(x, y));
    }

    /*
     * Handles the once-at-a-time lucky block power-up. When no block is active and
     * its spawn timer has elapsed, a new block appears at a random on-screen
     * position. When the active block overlaps the living player, it is collected:
     * the player's coin counter increases by the block's random 3-7 bonus and the
     * block is removed. After a block is collected (or otherwise dies) a new
     * spawn delay is scheduled.
     */
    private void processLuckyBlock() {
        if (gameOver) {
            return;
        }
        long now = System.currentTimeMillis();

        // No block on screen: spawn one when its timer is up
        if (activeLuckyBlock == null) {
            if (now >= nextLuckyBlockTime) {
                int spawnX = LUCKY_BLOCK_MARGIN
                        + rand.nextInt(Math.max(1, getWidth() - 2 * LUCKY_BLOCK_MARGIN));
                int spawnY = LUCKY_BLOCK_MARGIN
                        + rand.nextInt(Math.max(1, getHeight() - 2 * LUCKY_BLOCK_MARGIN));
                activeLuckyBlock = new LuckyBlock(spawnX, spawnY);
                pendingSprites.add(activeLuckyBlock);
            }
            return;
        }

        // A block is on screen: collect it when the player touches it, then
        // schedule the next one. (Lucky blocks only leave play via collection.)
        if (activeLuckyBlock.isAlive()
                && player != null && player.isAlive()
                && overlaps(activeLuckyBlock, player)) {
            this.coinCount += activeLuckyBlock.getCoinValue();
            activeLuckyBlock.kill();
            activeLuckyBlock = null;
            this.nextLuckyBlockTime = now + randomLuckyBlockDelay();
        }
    }

    // Returns a random lucky block spawn delay between 10 and 30 seconds (ms)
    private int randomLuckyBlockDelay() {
        return LUCKY_BLOCK_MIN_DELAY_MS
                + rand.nextInt(LUCKY_BLOCK_MAX_DELAY_MS - LUCKY_BLOCK_MIN_DELAY_MS + 1);
    }

    /*
     * Handles the workbench upgrade interaction. When the living player is within
     * WORKBENCH_PROMPT_RANGE pixels of the workbench's center, an upgrade prompt
     * is shown (drawn in paintComponent). Pressing the interact key (E) while
     * nearby and able to afford it spends the current cost, grants a permanent
     * +5 damage buff, raises the next cost by 2, and briefly flashes a
     * "+5 damage" confirmation. The key is edge-triggered so holding it buys only
     * one upgrade per press.
     */
    private void processWorkbench() {
        if (gameOver) {
            return;
        }
        long now = System.currentTimeMillis();
        boolean keyDown = pressedKeys.contains(UPGRADE_KEY);
        boolean justPressed = keyDown && !upgradeKeyWasDown;
        upgradeKeyWasDown = keyDown;

        if (justPressed && nearWorkbench() && coinCount >= upgradeCost) {
            this.coinCount -= upgradeCost;
            this.upgradeCount++;
            this.damageBonus += DAMAGE_PER_UPGRADE;
            this.upgradeCost += UPGRADE_COST_STEP;
            this.damageFlashUntil = now + 2000;
        }
    }

    /*
     * Reports whether the living player is within the prompt range of the
     * workbench, measured center-to-center.
     */
    private boolean nearWorkbench() {
        if (workbench == null || player == null || !player.isAlive()) {
            return false;
        }
        double pcx = player.getX() + player.getHitWidth() / 2.0;
        double pcy = player.getY() + player.getHitHeight() / 2.0;
        double wcx = workbench.getX() + workbench.getHitWidth() / 2.0;
        double wcy = workbench.getY() + workbench.getHitHeight() / 2.0;
        return Math.hypot(pcx - wcx, pcy - wcy) <= WORKBENCH_PROMPT_RANGE;
    }

    // Axis-aligned bounding-box overlap test between two sprites
    private boolean overlaps(Sprite a, Sprite b) {
        return a.getX() < b.getX() + b.getHitWidth()
                && a.getX() + a.getHitWidth() > b.getX()
                && a.getY() < b.getY() + b.getHitHeight()
                && a.getY() + a.getHitHeight() > b.getY();
    }

    // Designate a specific sprite as the player that responds to keyboard input
    public void setPlayer(Sprite p) {
        this.player = p;
    }

    // The current player sprite, or null if none has been set
    public Sprite getPlayer() {
        return this.player;
    }

    /*
     * Applies damage to the player, reducing their health shown on the health bar.
     * This does not replenish for now. No-op when there is no player set.
     *
     * @param amount the positive amount of damage to deal to the player
     */
    public void damagePlayer(int amount) {
        if (player != null) {
            player.damage(amount);
        }
    }

    // Method to add sprites to the game panel. Buffers into pendingSprites so it
    // is safe to call during the update/collision phases (e.g. a wizard firing a
    // fireball) without mutating the sprites list while it is being iterated.
    public void addSprite(Sprite s) {
        this.pendingSprites.add(s);
    }

    /*
     * Returns the number of zombies that should spawn during the given wave.
     * Wave 1 has STARTING_ZOMBIES and each subsequent wave adds
     * ZOMBIES_PER_WAVE_STEP.
     */
    private int zombiesForWave(int wave) {
        return STARTING_ZOMBIES + (wave - 1) * ZOMBIES_PER_WAVE_STEP;
    }

    /*
     * Returns the number of wizards that should spawn during the given wave.
     * Wave 1 has STARTING_WIZARDS and each subsequent wave adds
     * WIZARDS_PER_WAVE_STEP.
     */
    private int wizardsForWave(int wave) {
        return STARTING_WIZARDS + (wave - 1) * WIZARDS_PER_WAVE_STEP;
    }

    /*
     * Returns the cumulative max-health multiplier for a wave. Wave 1 uses 1.0;
     * each later wave multiplies by HEALTH_SCALE_PER_WAVE, e.g. wave 3 = 1.10^2.
     */
    private double healthMultiplierForWave(int wave) {
        return Math.pow(HEALTH_SCALE_PER_WAVE, wave - 1);
    }

    /*
     * Picks a random position along one of the four edges of the map, inset by
     * ENEMY_SPAWN_MARGIN so the spawned enemy is fully on screen.
     */
    private int[] randomEdgePosition() {
        int edge = rand.nextInt(4);
        int w = getWidth();
        int h = getHeight();
        switch (edge) {
            case 0: // top
                return new int[]{rand.nextInt(Math.max(1, w - 2 * ENEMY_SPAWN_MARGIN)) + ENEMY_SPAWN_MARGIN,
                        ENEMY_SPAWN_MARGIN};
            case 1: // bottom
                return new int[]{rand.nextInt(Math.max(1, w - 2 * ENEMY_SPAWN_MARGIN)) + ENEMY_SPAWN_MARGIN,
                        h - ENEMY_SPAWN_MARGIN};
            case 2: // left
                return new int[]{ENEMY_SPAWN_MARGIN,
                        rand.nextInt(Math.max(1, h - 2 * ENEMY_SPAWN_MARGIN)) + ENEMY_SPAWN_MARGIN};
            default: // right
                return new int[]{w - ENEMY_SPAWN_MARGIN,
                        rand.nextInt(Math.max(1, h - 2 * ENEMY_SPAWN_MARGIN)) + ENEMY_SPAWN_MARGIN};
        }
    }

    /*
     * Drives the wave state machine each frame. It also serves as the player
     * death detector: when the player dies the game ends (UI shows "YOU DIED"
     * and a restart button). During a wave it spawns enemies once per second
     * (zombies first, then wizards) at random edge positions, transitions to a
     * break once all enemies are slain, and starts the next wave after the
     * break expires.
     */
    private void processWave() {
        if (gameOver) {
            return;
        }
        long now = System.currentTimeMillis();
        // Player death ends the session
        if (player == null || !player.isAlive()) {
            handlePlayerDeath();
            return;
        }
        // Freeze wave progression while the between-waves menu is open
        if (waveCompleteOverlay) {
            return;
        }

        switch (wavePhase) {
            case PHASE_SPAWNING:
                if (now - lastSpawnTime < SPAWN_INTERVAL_MS) {
                    return;
                }
                lastSpawnTime = now;
                // Zombies first, then wizards
                if (zombiesToSpawn > 0) {
                    int[] pos = randomEdgePosition();
                    pendingSprites.add(new Zombie(pos[0], pos[1], this,
                            healthMultiplierForWave(waveNumber)));
                    zombiesToSpawn--;
                } else if (wizardsToSpawn > 0) {
                    int[] pos = randomEdgePosition();
                    pendingSprites.add(new Wizard(pos[0], pos[1], this,
                            healthMultiplierForWave(waveNumber)));
                    wizardsToSpawn--;
                } else {
                    // All enemies have spawned; watch for the wave clear
                    wavePhase = PHASE_FIGHTING;
                }
                return;

            case PHASE_FIGHTING:
                boolean anyEnemyAlive = false;
                for (Sprite s : sprites) {
                    if (s.isEnemy() && s.isAlive()) {
                        anyEnemyAlive = true;
                        break;
                    }
                }
                if (!anyEnemyAlive) {
                    // The last enemy fell: pause and offer Continue / Save and Exit
                    showWaveCompleteOverlay();
                }
                return;

            case PHASE_BREAKING:
                if (now >= breakUntil) {
                    zombiesToSpawn = zombiesForWave(waveNumber);
                    wizardsToSpawn = wizardsForWave(waveNumber);
                    lastSpawnTime = now; // first enemy appears one second after break
                    wavePhase = PHASE_SPAWNING;
                    waveLabel.setText("Wave " + waveNumber);
                }
                return;

            default:
        }
    }

    /*
     * Ends the current session when the player dies: stops the wave/death
     * processing, removes every game element from the panel (sprites, pending
     * sprites, lucky block), and shows "YOU DIED" with a restart button beneath
     * it. The restart button calls onRestart, which should dispose this frame
     * and launch a new GameManager session.
     */
    private void handlePlayerDeath() {
        this.gameOver = true;
        this.sprites.clear();
        this.pendingSprites.clear();
        this.activeLuckyBlock = null;
        this.workbench = null;
        this.waveLabel.setVisible(false);
        // Death resets saved progress so the run cannot be continued past death
        SaveData.delete();

        this.deathLabel = new JLabel("YOU DIED");
        this.deathLabel.setForeground(Color.RED);
        this.deathLabel.setFont(this.deathLabel.getFont().deriveFont(Font.BOLD, 48f));
        this.deathLabel.setHorizontalAlignment(SwingConstants.CENTER);
        add(this.deathLabel);

        this.restartButton = new JButton("Restart");
        this.restartButton.addActionListener(e -> {
            if (onRestart != null) {
                onRestart.run();
            }
        });
        add(this.restartButton);

        layoutDeathOverlay();
        revalidate();
        repaint();
    }

    /*
     * Positions "YOU DIED" centered on the canvas with the restart button just
     * below it. Called on death and from setBounds so the overlay stays centered
     * if the window is resized.
     */
    private void layoutDeathOverlay() {
        int w = getWidth();
        int h = getHeight();
        if (deathLabel != null) {
            deathLabel.setBounds(0, h / 2 - 70, w, 60);
        }
        if (restartButton != null) {
            Dimension pref = restartButton.getPreferredSize();
            restartButton.setBounds((w - pref.width) / 2, h / 2 + 20,
                    pref.width, pref.height);
        }
    }

    // Keeps the manually-positioned overlay components (wave counter, death
    // overlay, between-waves menu) correctly laid out whenever the panel is
    // resized or first given its bounds.
    @Override
    public void setBounds(int x, int y, int width, int height) {
        super.setBounds(x, y, width, height);
        layoutWaveLabel();
        layoutDeathOverlay();
        layoutWaveCompleteOverlay();
    }

    /*
     * Shows the between-waves menu: pauses the wave machine and layers a
     * "Wave X complete!" label with Continue and Save and Exit buttons over the
     * canvas. Idempotent so repeated calls while the menu is open are ignored.
     */
    private void showWaveCompleteOverlay() {
        if (waveCompleteOverlay) {
            return;
        }
        this.waveCompleteOverlay = true;

        this.waveCompleteLabel = new JLabel("Wave " + waveNumber + " complete!");
        this.waveCompleteLabel.setForeground(Color.WHITE);
        this.waveCompleteLabel.setFont(this.waveCompleteLabel.getFont().deriveFont(Font.BOLD, 40f));
        this.waveCompleteLabel.setHorizontalAlignment(SwingConstants.CENTER);
        add(this.waveCompleteLabel);

        this.continueButton = new JButton("Continue");
        // Non-focusable so clicking the button cannot steal keyboard focus from
        // the panel; otherwise a movement key held while clicking would never
        // deliver its keyReleased to the panel and movement would stay "locked"
        this.continueButton.setFocusable(false);
        this.continueButton.addActionListener(e -> nextWave());
        add(this.continueButton);

        this.saveExitButton = new JButton("Save and Exit");
        this.saveExitButton.setFocusable(false);
        this.saveExitButton.addActionListener(e -> saveAndExit());
        add(this.saveExitButton);

        this.waveLabel.setVisible(false);
        layoutWaveCompleteOverlay();
        revalidate();
        repaint();
    }

    /*
     * Hides the between-waves menu and advances to the next wave's spawn phase.
     */
    private void nextWave() {
        removeWaveCompleteOverlay();
        // Re-assert keyboard focus on the panel and drop any stale key state so
        // movement resumes normally even if focus was lost while on the menu.
        this.pressedKeys.clear();
        requestFocusInWindow();
        this.waveNumber++;
        this.zombiesToSpawn = zombiesForWave(this.waveNumber);
        this.wizardsToSpawn = wizardsForWave(this.waveNumber);
        this.lastSpawnTime = System.currentTimeMillis();
        this.wavePhase = PHASE_SPAWNING;
        this.waveLabel.setText("Wave " + this.waveNumber);
        this.waveLabel.setVisible(true);
        revalidate();
        repaint();
    }

    /*
     * Persists the current wave, upgrade count, and player health to the CSV
     * save file, then notifies the GameManager (via onSaveExit) to close the
     * program.
     */
    private void saveAndExit() {
        int health = (player != null) ? player.getHealth() : 0;
        SaveData.save(this.waveNumber, this.upgradeCount, health, this.coinCount);
        if (onSaveExit != null) {
            onSaveExit.run();
        }
    }

    // Removes the between-waves menu components from the panel.
    private void removeWaveCompleteOverlay() {
        this.waveCompleteOverlay = false;
        if (waveCompleteLabel != null) {
            remove(waveCompleteLabel);
            waveCompleteLabel = null;
        }
        if (continueButton != null) {
            remove(continueButton);
            continueButton = null;
        }
        if (saveExitButton != null) {
            remove(saveExitButton);
            saveExitButton = null;
        }
    }

    // Centers the between-waves label with its two buttons just below it.
    private void layoutWaveCompleteOverlay() {
        if (!waveCompleteOverlay) {
            return;
        }
        int w = getWidth();
        int h = getHeight();
        if (waveCompleteLabel != null) {
            waveCompleteLabel.setBounds(0, h / 2 - 90, w, 60);
        }
        if (continueButton != null) {
            Dimension pref = continueButton.getPreferredSize();
            continueButton.setBounds((w / 2) - pref.width - 10, h / 2 + 10,
                    pref.width, pref.height);
        }
        if (saveExitButton != null) {
            Dimension pref = saveExitButton.getPreferredSize();
            saveExitButton.setBounds((w / 2) + 10, h / 2 + 10,
                    pref.width, pref.height);
        }
    }

    /*
     * Restores a previously saved game onto a freshly constructed panel: applies
     * the saved wave number and upgrade count, recomputes the damage bonus and
     * next upgrade cost, and re-seeds the current wave's spawn queue. Player
     * health is applied separately by the caller on the player sprite.
     *
     * @param data the save record to restore (no-op when null)
     */
    public void restoreProgress(SaveData data) {
        if (data == null) {
            return;
        }
        this.waveNumber = data.getWave();
        this.upgradeCount = data.getUpgrades();
        this.damageBonus = this.upgradeCount * DAMAGE_PER_UPGRADE;
        this.upgradeCost = INITIAL_UPGRADE_COST + this.upgradeCount * UPGRADE_COST_STEP;
        this.coinCount = data.getCoins();
        this.zombiesToSpawn = zombiesForWave(this.waveNumber);
        this.wizardsToSpawn = wizardsForWave(this.waveNumber);
        this.wavePhase = PHASE_SPAWNING;
        this.lastSpawnTime = System.currentTimeMillis();
        if (this.waveLabel != null) {
            this.waveLabel.setText("Wave " + this.waveNumber);
        }
    }

    /*
     * Returns the per-bullet damage the player deals for a given number of
     * purchased upgrades, matching the in-game formula. Exposed so the start
     * screen can show the saved damage value without duplicating the constants.
     *
     * @param upgrades the number of damage upgrades purchased
     * @return the total damage per bullet
     */
    public static int damageForUpgrades(int upgrades) {
        return BASE_BULLET_DAMAGE + upgrades * DAMAGE_PER_UPGRADE;
    }

    // Positions the wave counter horizontally at the top-center of the canvas.
    private void layoutWaveLabel() {
        if (waveLabel == null) {
            return;
        }
        int h = 30;
        waveLabel.setBounds(0, 10, getWidth(), h);
    }

    // Wires the callback invoked when the restart button is pressed.
    public void setOnRestart(Runnable r) {
        this.onRestart = r;
    }

    // Wires the callback invoked when the Save and Exit button is pressed.
    public void setOnSaveExit(Runnable r) {
        this.onSaveExit = r;
    }

    // Method that loops through all sprites and draws them every time repaint is called by the timer
    protected void paintComponent(Graphics g) {
        // This super call is required!
        super.paintComponent(g);
        // Loop through sprites and call draw on each
        for (Sprite s : sprites) {
            s.draw((Graphics2D) g, s.getX(), s.getY(), getWidth(), getHeight());
        }
        // Skip the in-game HUD once the session has ended (cleared board).
        if (gameOver) {
            return;
        }
        // Draw the player's health bar on top of the sprites
        drawHealthBar(g);
        // Draw the coin counter HUD on top of everything
        drawCoinCounter(g);
        // Draw the workbench upgrade prompt when standing near the bench
        drawUpgradePrompt(g);
        // Draw the transient "+5 damage" confirmation after an upgrade
        drawDamageFlash(g);
    }

    /*
     * Draws the upgrade prompt "[E] - Upgrade - N coins" centered above the
     * workbench while the player is within range. N is the current cost.
     */
    private void drawUpgradePrompt(Graphics g) {
        if (!nearWorkbench()) {
            return;
        }
        g.setColor(PROMPT_TEXT_COLOR);
        g.setFont(g.getFont().deriveFont(Font.BOLD, 16f));
        String label = "[E] - Upgrade - " + upgradeCost + " coins";
        FontMetrics fm = g.getFontMetrics();
        int cx = (int) (workbench.getX() + workbench.getHitWidth() / 2.0);
        int textX = cx - fm.stringWidth(label) / 2;
        int textY = (int) workbench.getY() - 10;
        g.drawString(label, textX, textY);
    }

    /*
     * Draws "+5 damage" centered on the screen for a short window after each
     * upgrade purchase. Only shown while its 2-second display timer is active.
     */
    private void drawDamageFlash(Graphics g) {
        if (System.currentTimeMillis() >= damageFlashUntil) {
            return;
        }
        g.setColor(DAMAGE_FLASH_COLOR);
        g.setFont(g.getFont().deriveFont(Font.BOLD, 28f));
        String label = "+5 damage";
        FontMetrics fm = g.getFontMetrics();
        int textX = (getWidth() - fm.stringWidth(label)) / 2;
        int textY = getHeight() / 2;
        g.drawString(label, textX, textY);
    }

    /*
     * Draws the coin counter in the top-left corner of the screen as
     * "Coins: N", where N is the number of coins collected so far.
     */
    private void drawCoinCounter(Graphics g) {
        g.setColor(COIN_TEXT_COLOR);
        g.setFont(g.getFont().deriveFont(Font.BOLD, 18f));
        String label = "Coins: " + coinCount;
        FontMetrics fm = g.getFontMetrics();
        int textX = COIN_MARGIN;
        int textY = COIN_MARGIN + fm.getAscent();
        g.drawString(label, textX, textY);
    }

    /*
     * Draws the player's health bar in the bottom-left corner: a green filled bar
     * (proportional to current/max health) with a black border, and a
     * "current/max" text label just above it. Only drawn when a player is set.
     */
    private void drawHealthBar(Graphics g) {
        if (player == null || player.getMaxHealth() <= 0) {
            return;
        }
        int health = Math.max(0, player.getHealth());
        int maxHealth = player.getMaxHealth();

        // Anchor the bar to the bottom-left, inset by the margin
        int barX = BAR_MARGIN;
        int barY = getHeight() - BAR_MARGIN - BAR_HEIGHT;

        // Filled portion scales with the current health ratio
        int filledWidth = (int) Math.round((BAR_WIDTH * (health / (double) maxHealth)));

        // Green fill, then a black outline around the full bar area
        g.setColor(BAR_FILL_COLOR);
        g.fillRect(barX, barY, filledWidth, BAR_HEIGHT);
        g.setColor(BAR_BORDER_COLOR);
        g.drawRect(barX, barY, BAR_WIDTH, BAR_HEIGHT);

        // "current/max" label centered above the bar
        g.setColor(BAR_TEXT_COLOR);
        g.setFont(g.getFont().deriveFont(Font.BOLD, 14f));
        String label = health + "/" + maxHealth;
        FontMetrics fm = g.getFontMetrics();
        int textX = barX + (BAR_WIDTH - fm.stringWidth(label)) / 2;
        int textY = barY - 4;
        g.drawString(label, textX, textY);
    }

}
