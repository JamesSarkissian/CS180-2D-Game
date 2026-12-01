import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Set;

/**
 * Enemy abstract class
 * Base class for all enemy types. Handles common behavior including:
 * - Movement toward the player with a configurable stop distance
 * - Health tracking and a green health bar rendered above the head
 * - Cooldown-based attacking
 * - Sprite animation (walk/idle frame cycling)
 * - Spawning at the outskirts of the map
 *
 * Subclasses (Zombie, Wizard) define their specific attack behavior.
 *
 * @author Purdue CS
 * @version December 1, 2026
 */

abstract class Enemy implements Sprite {

    // Current top-left position
    protected double x;
    protected double y;

    // Health
    protected int health;
    protected final int maxHealth;

    // Movement speed in pixels per frame
    protected final double speed;

    // Minimum distance from the player at which the enemy stops walking
    protected final double stopDistance;

    // Attack cooldown in milliseconds
    protected final long cooldownMs;

    // Timestamp of the last attack (0 = never attacked)
    protected long lastAttackTime;

    // Reference to the game panel for player access and spawning projectiles
    protected final GamePanel gamePanel;

    // Animation state
    protected BufferedImage[] walkFrames;
    protected BufferedImage idleFrame;
    protected int animFrameIndex;
    protected long lastAnimTime;
    protected static final int ANIM_SPEED_MS = 200; // milliseconds per animation frame

    // Whether this enemy is currently moving (used to decide walk vs idle animation)
    protected boolean moving;

    // Scale factor for rendering
    protected static final double SCALE = 1.0 / 3.5;

    // Facing direction for mirroring
    protected boolean facingLeft;

    // Health bar dimensions
    private static final int BAR_WIDTH = 40;
    private static final int BAR_HEIGHT = 5;
    private static final int BAR_OFFSET_Y = 10; // pixels above the sprite top

    /*
     * Enemy constructor - initializes common fields.
     *
     * @param x             starting x position
     * @param y             starting y position
     * @param maxHealth     the enemy's maximum health
     * @param speed         movement speed in pixels per frame
     * @param stopDistance  minimum distance from the player to maintain
     * @param cooldownMs    attack cooldown in milliseconds
     * @param gamePanel     reference to the game panel for player access
     */
    protected Enemy(double x, double y, int maxHealth, double speed,
                    double stopDistance, long cooldownMs, GamePanel gamePanel) {
        this.x = x;
        this.y = y;
        this.maxHealth = maxHealth;
        this.health = maxHealth;
        this.speed = speed;
        this.stopDistance = stopDistance;
        this.cooldownMs = cooldownMs;
        this.lastAttackTime = 0;
        this.gamePanel = gamePanel;
        this.animFrameIndex = 0;
        this.lastAnimTime = System.currentTimeMillis();
        this.moving = false;
        this.facingLeft = false;
    }

    /*
     * Loads walk animation frames from the given directory.
     *
     * @param directory   the folder containing walk frames
     * @param prefix      the filename prefix (e.g. "zombie_walk_")
     * @param frameCount  the number of walk frames to load
     */
    protected void loadWalkFrames(String directory, String prefix, int frameCount) {
        walkFrames = new BufferedImage[frameCount];
        for (int i = 0; i < frameCount; i++) {
            String filename = directory + prefix + String.format("%02d", i + 1) + ".png";
            try {
                walkFrames[i] = ImageIO.read(new File(filename));
            } catch (IOException e) {
                System.err.println("Failed to load walk frame: " + filename);
                walkFrames[i] = null;
            }
        }
    }

    /*
     * Loads the idle sprite image.
     *
     * @param filename  the path to the idle sprite PNG
     */
    protected void loadIdleFrame(String filename) {
        try {
            idleFrame = ImageIO.read(new File(filename));
        } catch (IOException e) {
            System.err.println("Failed to load idle frame: " + filename);
            idleFrame = null;
        }
    }

    /*
     * Per-frame update: moves the enemy toward the player if beyond stopDistance,
     * and delegates the actual attack logic to the subclass via attack().
     *
     * @param keys    ignored for enemies (not player-controlled)
     * @param frameW  panel width
     * @param frameH  panel height
     */
    @Override
    public void update(Set<Integer> keys, int frameW, int frameH) {
        Sprite player = gamePanel.getPlayer();
        if (player == null) {
            return;
        }

        // Calculate vector from enemy center to player center
        double enemyCenterX = x + getHitWidth() / 2.0;
        double enemyCenterY = y + getHitHeight() / 2.0;
        double playerCenterX = player.getX() + player.getHitWidth() / 2.0;
        double playerCenterY = player.getY() + player.getHitHeight() / 2.0;

        double dx = playerCenterX - enemyCenterX;
        double dy = playerCenterY - enemyCenterY;
        double distance = Math.hypot(dx, dy);

        // Move toward the player if further than the stop distance
        if (distance > stopDistance) {
            this.moving = true;
            double normalizedX = dx / distance;
            double normalizedY = dy / distance;
            this.x += normalizedX * speed;
            this.y += normalizedY * speed;

            // Update facing direction
            this.facingLeft = dx < 0;
        } else {
            this.moving = false;
        }

        // Clamp to panel bounds
        int imgW = getScaledWidth();
        int imgH = getScaledHeight();
        if (this.x < 0) this.x = 0;
        if (this.x > frameW - imgW) this.x = frameW - imgW;
        if (this.y < 0) this.y = 0;
        if (this.y > frameH - imgH) this.y = frameH - imgH;

        // Advance animation
        updateAnimation();

        // Delegate attack logic to subclass
        attack(distance, playerCenterX, playerCenterY);
    }

    /*
     * Handles animation frame advancement based on elapsed time.
     */
    private void updateAnimation() {
        long now = System.currentTimeMillis();
        if (now - lastAnimTime >= ANIM_SPEED_MS) {
            lastAnimTime = now;
            if (walkFrames != null && walkFrames.length > 0) {
                animFrameIndex = (animFrameIndex + 1) % walkFrames.length;
            }
        }
    }

    /*
     * Subclass attack logic. Called every frame after movement is resolved.
     *
     * @param distance      current distance to the player's center
     * @param playerCenterX player center X coordinate
     * @param playerCenterY player center Y coordinate
     */
    protected abstract void attack(double distance, double playerCenterX, double playerCenterY);

    /*
     * Returns true if the attack cooldown has expired.
     */
    protected boolean isOffCooldown() {
        return System.currentTimeMillis() - lastAttackTime >= cooldownMs;
    }

    /*
     * Resets the cooldown timer by recording the current time.
     */
    protected void resetCooldown() {
        this.lastAttackTime = System.currentTimeMillis();
    }

    /*
     * Draws the enemy sprite (walk or idle based on movement state) and
     * the health bar above the head.
     */
    @Override
    public void draw(Graphics2D g, double xx, double yy, int frameW, int frameH) {
        this.x = xx;
        this.y = yy;

        // Determine which image to draw
        BufferedImage img = getFrameImage();
        if (img == null) {
            return;
        }

        int imgW = (int) Math.round(img.getWidth() * SCALE);
        int imgH = (int) Math.round(img.getHeight() * SCALE);
        int px = (int) x;
        int py = (int) y;

        // Draw the sprite with potential horizontal flip
        Graphics2D g2 = (Graphics2D) g.create();
        g2.translate(px + imgW / 2.0, py + imgH / 2.0);
        if (facingLeft) {
            g2.scale(-1, 1);
        }
        g2.drawImage(img, -imgW / 2, -imgH / 2, imgW, imgH, null);
        g2.dispose();

        // Draw the health bar above the sprite
        drawHealthBar(g, px, py, imgW, imgH);
    }

    /*
     * Returns the current animation frame image. If walking, returns the walk
     * animation frame; otherwise returns the idle frame.
     */
    private BufferedImage getFrameImage() {
        if (moving && walkFrames != null && walkFrames.length > 0) {
            BufferedImage frame = walkFrames[animFrameIndex];
            // Fall back to idle if walk frame failed to load
            return frame != null ? frame : idleFrame;
        }
        return idleFrame;
    }

    /*
     * Draws a small green health bar centered above the enemy's head.
     */
    private void drawHealthBar(Graphics2D g, int px, int py, int imgW, int imgH) {
        int barX = px + (imgW - BAR_WIDTH) / 2;
        int barY = py - BAR_OFFSET_Y;

        int filledWidth = (int) Math.round(BAR_WIDTH * (health / (double) maxHealth));

        // Draw background (empty portion) in dark gray
        g.setColor(new Color(80, 80, 80));
        g.fillRect(barX, barY, BAR_WIDTH, BAR_HEIGHT);

        // Draw filled portion in green
        g.setColor(Color.GREEN);
        g.fillRect(barX, barY, filledWidth, BAR_HEIGHT);

        // Draw border
        g.setColor(Color.BLACK);
        g.drawRect(barX, barY, BAR_WIDTH, BAR_HEIGHT);
    }

    /*
     * Calculates the scaled width of the sprite based on available images.
     */
    protected int getScaledWidth() {
        BufferedImage img = getFrameImage();
        if (img == null) return 32; // fallback
        return Math.max(1, (int) Math.round(img.getWidth() * SCALE));
    }

    /*
     * Calculates the scaled height of the sprite based on available images.
     */
    protected int getScaledHeight() {
        BufferedImage img = getFrameImage();
        if (img == null) return 32; // fallback
        return Math.max(1, (int) Math.round(img.getHeight() * SCALE));
    }

    @Override
    public double getX() {
        return this.x;
    }

    @Override
    public double getY() {
        return this.y;
    }

    @Override
    public int getHitWidth() {
        return getScaledWidth();
    }

    @Override
    public int getHitHeight() {
        return getScaledHeight();
    }

    @Override
    public boolean isEnemy() {
        return true;
    }

    @Override
    public int getMaxHealth() {
        return this.maxHealth;
    }

    @Override
    public int getHealth() {
        return this.health;
    }

    @Override
    public void damage(int amount) {
        if (amount < 0) return;
        this.health -= amount;
        if (this.health < 0) {
            this.health = 0;
        }
    }

    /*
     * An enemy is alive as long as its health is greater than zero.
     */
    @Override
    public boolean isAlive() {
        return this.health > 0;
    }
}
