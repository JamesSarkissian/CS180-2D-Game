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

    public GamePanel(Color color) {
        sprites = new ArrayList<>();
        pendingSprites = new ArrayList<>();
        pressedKeys = new HashSet<>();
        this.coinCount = 0;
        this.rand = new Random();
        this.activeLuckyBlock = null;
        this.nextLuckyBlockTime = System.currentTimeMillis() + randomLuckyBlockDelay();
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

    // Method that loops through all sprites and draws them every time repaint is called by the timer
    protected void paintComponent(Graphics g) {
        // This super call is required!
        super.paintComponent(g);
        // Loop through sprites and call draw on each
        for (Sprite s : sprites) {
            s.draw((Graphics2D) g, s.getX(), s.getY(), getWidth(), getHeight());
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
