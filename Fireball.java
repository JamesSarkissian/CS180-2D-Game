import java.awt.*;
import java.util.Set;

/**
 * Fireball class
 * A larger orange projectile fired by wizards toward the player. Travels in
 * a straight line at a moderate speed. When it collides with the player, it
 * deals its configured damage and despawns. Also despawns when it leaves the
 * panel bounds or exceeds its maximum range.
 *
 * @author Purdue CS
 * @version December 1, 2026
 */

class Fireball implements Sprite {

    // Speed in pixels per frame
    private static final int SPEED = 4;
    // Maximum distance the fireball may travel before despawning
    private static final int MAX_RANGE = 600;
    // Rendered size (width and height) of the fireball
    private static final int SIZE = 12;
    // Color of the fireball
    private static final Color COLOR = new Color(255, 100, 0);

    // Current top-left position
    private double x;
    private double y;
    // Per-frame velocity components
    private final double vx;
    private final double vy;
    // Total distance traveled
    private double traveled;
    // Whether the fireball is still active
    private boolean alive;
    // Damage dealt on hit
    private final int damage;

    /*
     * Fireball constructor - starts at (startX, startY) and travels toward
     * (targetX, targetY) at SPEED pixels per frame.
     *
     * @param startX   the x coordinate to spawn from
     * @param startY   the y coordinate to spawn from
     * @param targetX  the x coordinate to aim at (player center)
     * @param targetY  the y coordinate to aim at (player center)
     * @param damage   the damage to deal on hit
     */
    public Fireball(double startX, double startY, double targetX, double targetY, int damage) {
        this.x = startX;
        this.y = startY;
        this.traveled = 0;
        this.alive = true;
        this.damage = damage;

        double dx = targetX - startX;
        double dy = targetY - startY;
        double len = Math.hypot(dx, dy);
        if (len == 0) {
            this.vx = SPEED;
            this.vy = 0;
        } else {
            this.vx = (dx / len) * SPEED;
            this.vy = (dy / len) * SPEED;
        }
    }

    /*
     * Advance the fireball by one frame.
     */
    @Override
    public void update(Set<Integer> keys, int frameW, int frameH) {
        this.x += vx;
        this.y += vy;
        this.traveled += SPEED;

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
     * Draw the fireball as an orange circle with a darker outline.
     */
    @Override
    public void draw(Graphics2D g, double xx, double yy, int frameW, int frameH) {
        this.x = xx;
        this.y = yy;

        // Outer glow
        g.setColor(new Color(255, 160, 0, 120));
        g.fillOval((int) x - 2, (int) y - 2, SIZE + 4, SIZE + 4);

        // Main body
        g.setColor(COLOR);
        g.fillOval((int) x, (int) y, SIZE, SIZE);

        // Inner bright core
        g.setColor(new Color(255, 220, 50));
        g.fillOval((int) x + 3, (int) y + 3, SIZE - 6, SIZE - 6);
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
        return SIZE;
    }

    @Override
    public int getHitHeight() {
        return SIZE;
    }

    @Override
    public boolean isAlive() {
        return this.alive;
    }

    // Returns the damage this fireball deals on hit
    public int getDamage() {
        return this.damage;
    }

    // Flag the fireball as spent
    public void kill() {
        this.alive = false;
    }
}
