import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Set;

/**
 * Coin class
 * A collectible sprite spawned when an enemy dies. It drops from the enemy's
 * death position (falling a short distance under gravity) and comes to rest.
 * When the player overlaps it, the coin is collected: it disappears and the
 * player's coin counter increases.
 *
 * @author Purdue CS
 * @version December 1, 2026
 */

class Coin implements Sprite {

    // Path to the coin sprite image
    private static final String IMAGE_PATH = "Sprites/GoldCoin.png";
    // Desired rendered size in pixels (the source image is very large)
    private static final int SIZE = 48;
    // Collision hit box size, ~25% smaller than the rendered sprite so the coin
    // is picked up by meaningfully overlapping it rather than grazing its edge
    private static final int HITBOX_SIZE = 36;

    // Downward speed gained each frame while dropping
    private static final double GRAVITY = 0.4;
    // Initial upward "pop" velocity so the coin arcs out of the enemy
    private static final double INITIAL_POP = -3.0;

    // Current top-left position
    private double x;
    private double y;
    // Vertical velocity (positive = downward)
    private double vy;
    // The resting y-coordinate the coin falls to (where it started, on the ground)
    private final double groundY;
    // Whether the coin has come to rest on the ground
    private boolean landed;
    // Whether the coin should remain in play
    private boolean alive;

    // Image to be rendered
    private BufferedImage image;

    /*
     * Coin constructor - spawns at (x, y) and drops from that point. The coin
     * briefly pops upward under gravity and then settles back to its original
     * y position (treated as the resting ground level).
     */
    public Coin(double x, double y) {
        this.x = x;
        this.y = y;
        this.groundY = y;
        this.vy = INITIAL_POP;
        this.landed = false;
        this.alive = true;
        try {
            image = ImageIO.read(new File(IMAGE_PATH));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /*
     * Advance the drop animation one frame: apply gravity until the coin falls
     * back to its resting position, then stop moving.
     */
    @Override
    public void update(Set<Integer> keys, int frameW, int frameH) {
        if (landed) {
            return;
        }
        this.vy += GRAVITY;
        this.y += this.vy;

        // Settle once the coin returns to (or passes) its resting height
        if (this.vy > 0 && this.y >= groundY) {
            this.y = groundY;
            this.landed = true;
        }
    }

    /*
     * Draw the coin image scaled to SIZE pixels at its current position.
     */
    @Override
    public void draw(Graphics2D g, double xx, double yy, int frameW, int frameH) {
        this.x = xx;
        this.y = yy;
        if (image == null) {
            return;
        }
        g.drawImage(image, (int) x, (int) y, SIZE, SIZE, null);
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
        return HITBOX_SIZE;
    }

    @Override
    public int getHitHeight() {
        return HITBOX_SIZE;
    }

    // Flag the coin as collected so it is removed and counts toward the total
    public void kill() {
        this.alive = false;
    }

    @Override
    public boolean isAlive() {
        return this.alive;
    }
}
