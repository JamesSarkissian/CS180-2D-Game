import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Set;

/**
 * LuckyBlock class
 * A collectible power-up sprite that periodically appears on the map (only one
 * at a time). When the player overlaps it, the block disappears and awards a
 * random bonus of 3-7 coins.
 *
 * @author Purdue CS
 * @version December 1, 2026
 */

class LuckyBlock implements Sprite {

    // Path to the lucky block sprite image
    private static final String IMAGE_PATH = "Sprites/LuckyBlockSprite.png";
    // Desired rendered size in pixels (the source image is very large)
    private static final int SIZE = 48;
    // Collision hit box size, ~25% smaller than the rendered sprite so the block
    // is picked up by meaningfully overlapping it rather than grazing its edge
    private static final int HITBOX_SIZE = 36;

    // Minimum and maximum coins the block awards when collected
    private static final int MIN_COINS = 3;
    private static final int MAX_COINS = 7;

    // Current top-left position
    private double x;
    private double y;
    // Whether the block should remain in play
    private boolean alive;
    // The random coin bonus this particular block awards (3-7)
    private final int coinValue;

    // Image to be rendered
    private BufferedImage image;

    /*
     * LuckyBlock constructor - spawns at (x, y) and rolls the random coin bonus
     * (inclusive range 3-7) that this block will award when collected.
     */
    public LuckyBlock(double x, double y) {
        this.x = x;
        this.y = y;
        this.alive = true;
        this.coinValue = MIN_COINS + (int) (Math.random() * (MAX_COINS - MIN_COINS + 1));
        try {
            image = ImageIO.read(new File(IMAGE_PATH));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /*
     * Lucky blocks stay stationary, so there is nothing to update per frame.
     */
    @Override
    public void update(Set<Integer> keys, int frameW, int frameH) {
        // Static power-up: no movement
    }

    /*
     * Draw the lucky block image scaled to SIZE pixels at its current position.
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

    // The random coin bonus (3-7) this block awards when collected
    public int getCoinValue() {
        return this.coinValue;
    }

    // Flag the block as collected so it is removed from the game
    public void kill() {
        this.alive = false;
    }

    @Override
    public boolean isAlive() {
        return this.alive;
    }
}
