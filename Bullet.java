import java.awt.*;
import java.util.Set;

/**
 * Bullet class
 * A small yellow square projectile fired from the player toward a mouse-click
 * target. It travels in a straight line until it has covered MAX_RANGE pixels,
 * leaves the panel bounds, or collides with an enemy, at which point it is
 * removed from the game.
 *
 * @author Purdue CS
 * @version December 1, 2026
 */

class Bullet implements Sprite {

    // Speed in pixels per frame
    private static final int SPEED = 6;
    // Maximum distance the bullet may travel before despawning
    private static final int MAX_RANGE = 200;
    // Rendered size (width and height) of the square bullet
    private static final int SIZE = 5;

    // Current top-left position
    private double x;
    private double y;
    // Per-frame velocity components (direction * SPEED)
    private final double vx;
    private final double vy;
    // Total distance traveled so far
    private double traveled;
    // Whether the bullet should remain in play
    private boolean alive;

    /*
     * Bullet constructor - starts at (startX, startY) and travels toward
     * (targetX, targetY). The direction vector is normalized and scaled by SPEED.
     */
    public Bullet(double startX, double startY, double targetX, double targetY) {
        this.x = startX;
        this.y = startY;
        this.traveled = 0;
        this.alive = true;

        double dx = targetX - startX;
        double dy = targetY - startY;
        double len = Math.hypot(dx, dy);
        if (len == 0) {
            // Degenerate click on the origin: default to firing rightward
            this.vx = SPEED;
            this.vy = 0;
        } else {
            this.vx = (dx / len) * SPEED;
            this.vy = (dy / len) * SPEED;
        }
    }

    /*
     * Advance the bullet by one frame, accumulate distance traveled, and mark it
     * dead once it exceeds MAX_RANGE or moves fully off the panel.
     */
    @Override
    public void update(Set<Integer> keys, int frameW, int frameH) {
        this.x += vx;
        this.y += vy;
        this.traveled += SPEED;

        // Expire after traveling the maximum range
        if (this.traveled >= MAX_RANGE) {
            this.alive = false;
            return;
        }

        // Expire once entirely off the screen
        if (this.x > frameW || this.y > frameH || this.x + SIZE < 0 || this.y + SIZE < 0) {
            this.alive = false;
        }
    }

    /*
     * Draw the bullet as a solid yellow square at its current position.
     */
    @Override
    public void draw(Graphics2D g, double xx, double yy, int frameW, int frameH) {
        this.x = xx;
        this.y = yy;
        g.setColor(Color.YELLOW);
        g.fillRect((int) x, (int) y, SIZE, SIZE);
    }

    @Override
    public double getX() {
        return this.x;
    }

    @Override
    public double getY() {
        return this.y;
    }

    // Width/height of the bullet's hit box, used for collision checks
    public int getSize() {
        return SIZE;
    }

    @Override
    public int getHitWidth() {
        return SIZE;
    }

    @Override
    public int getHitHeight() {
        return SIZE;
    }

    // Flag the bullet as spent, e.g. when it collides with an enemy
    public void kill() {
        this.alive = false;
    }

    @Override
    public boolean isAlive() {
        return this.alive;
    }
}
