import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Set;

/**
 * PixelSprite class
 * An example sprite class that reads from a PNG file and can be moved with WASD.
 *
 * @author Purdue CS
 * @version April 10, 2026
 */

class PixelSprite implements Sprite {

    // The four directions the sprite can be facing for rendering
    private enum Facing { RIGHT, LEFT, UP, DOWN }

    // x y coordinate
    private double x;
    private double y;
    // Movement speed in pixels per frame for WASD input
    private static final int SPEED = 3;
    // Rendered size as a fraction of the source image (1/3 as big)
    private static final double SCALE = 1.0 / 3.5;
    // Maximum health the sprite can have
    private static final int MAX_HEALTH = 100;
    // The direction the sprite is currently facing
    private Facing facing = Facing.RIGHT;
    // Image to be rendered
    private BufferedImage image;
    // Current health, starts full; health does not replenish for now
    private int health = MAX_HEALTH;

    /*
     * PixelSprite constructor - takes an image filename, reads the image file and stores it.
     * Sets starting x and y values
     */
    public PixelSprite(String filename, int x, int y) {
        this.x = x;
        this.y = y;
        try {
            image = ImageIO.read(new File(filename));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /*
     * Per-frame update driven by the GamePanel's pressed-key set.
     * Moves the sprite with WASD, clamps it inside the panel bounds, and updates
     * the facing direction:
     *   - D -> face right, A -> face left (horizontal movement takes priority)
     *   - W only -> face up, S only -> face down
     */
    @Override
    public void update(Set<Integer> keys, int frameW, int frameH) {
        // Guard against a missing image so we don't crash before bounds are known
        if (image == null) {
            return;
        }

        int imgW = scaledWidth();
        int imgH = scaledHeight();

        boolean up = keys.contains(KeyEvent.VK_W);
        boolean down = keys.contains(KeyEvent.VK_S);
        boolean left = keys.contains(KeyEvent.VK_A);
        boolean right = keys.contains(KeyEvent.VK_D);

        // Vertical movement (W up, S down)
        if (up) {
            this.y -= SPEED;
        }
        if (down) {
            this.y += SPEED;
        }

        // Horizontal movement (A left, D right)
        if (left) {
            this.x -= SPEED;
        }
        if (right) {
            this.x += SPEED;
        }

        // Determine facing: horizontal movement wins, otherwise pure W/S faces up/down.
        // The last chosen facing persists while idle.
        if (right) {
            this.facing = Facing.RIGHT;
        } else if (left) {
            this.facing = Facing.LEFT;
        } else if (up) {
            this.facing = Facing.UP;
        } else if (down) {
            this.facing = Facing.DOWN;
        }

        // Clamp so the sprite stays fully inside the panel
        if (this.x < 0) {
            this.x = 0;
        } else if (this.x > frameW - imgW) {
            this.x = frameW - imgW;
        }
        if (this.y < 0) {
            this.y = 0;
        } else if (this.y > frameH - imgH) {
            this.y = frameH - imgH;
        }
    }

    /*
     * Draws the sprite at its current position, rotated or mirrored to match the
     * facing direction. The base image is assumed to face right, so left is a
     * horizontal mirror, up/down are 90-degree rotations.
     */
    @Override
    public void draw(Graphics2D g, double xx, double yy, int frameW, int frameH) {
        // update x and y
        this.x = xx;
        this.y = yy;

        // Skip rendering if the image failed to load
        if (image == null) {
            return;
        }

        int imgW = scaledWidth();
        int imgH = scaledHeight();
        int px = (int) x;
        int py = (int) y;

        // Work on a copy of the graphics context so transforms don't leak out
        Graphics2D g2 = (Graphics2D) g.create();

        // Rotate/mirror about the sprite's center for stable positioning
        g2.translate(px + imgW / 2.0, py + imgH / 2.0);
        switch (this.facing) {
            case LEFT:
                // Mirror horizontally
                g2.scale(-1, 1);
                break;
            case UP:
                // Right-facing image rotated so its front points up
                g2.rotate(-Math.PI / 2);
                break;
            case DOWN:
                // Right-facing image rotated so its front points down
                g2.rotate(Math.PI / 2);
                break;
            default:
                // RIGHT: draw as-is
                break;
        }

        // Draw centered on the (now transformed) origin
        g2.drawImage(image, -imgW / 2, -imgH / 2, imgW, imgH, null);
        g2.dispose();
    }

    // Rendered width of the sprite, scaled by SCALE
    private int scaledWidth() {
        return Math.max(1, (int) Math.round(image.getWidth() * SCALE));
    }

    // Rendered height of the sprite, scaled by SCALE
    private int scaledHeight() {
        return Math.max(1, (int) Math.round(image.getHeight() * SCALE));
    }

    // Maximum health value for this sprite
    @Override
    public int getMaxHealth() {
        return MAX_HEALTH;
    }

    // Current health value for this sprite
    @Override
    public int getHealth() {
        return this.health;
    }

    /*
     * Applies damage to the sprite by reducing its current health. The amount is
     * clamped so health never drops below 0. There is no replenishment for now.
     */
    @Override
    public void damage(int amount) {
        if (amount < 0) {
            return;
        }
        this.health -= amount;
        if (this.health < 0) {
            this.health = 0;
        }
    }

    /*
     * Sets the sprite's current health directly (used when restoring a saved
     * game). The value is clamped to the range [0, MAX_HEALTH] so a corrupted or
     * out-of-range save cannot produce an impossible health value.
     *
     * @param amount the health value to apply
     */
    public void setHealth(int amount) {
        if (amount < 0) {
            this.health = 0;
        } else if (amount > MAX_HEALTH) {
            this.health = MAX_HEALTH;
        } else {
            this.health = amount;
        }
    }

    /*
     * The player is alive as long as their health is greater than zero. This
     * drives the GamePanel's wave/death logic so the session ends when the
     * player is slain.
     */
    @Override
    public boolean isAlive() {
        return this.health > 0;
    }

    // Collision hit box uses the rendered (scaled) image size
    @Override
    public int getHitWidth() {
        return image == null ? 0 : scaledWidth();
    }

    @Override
    public int getHitHeight() {
        return image == null ? 0 : scaledHeight();
    }

    // Method to get x value for draw
    @Override
    public double getX() {
        return this.x;
    }

    // Method to get y value for draw
    @Override
    public double getY() {
        return this.y;
    }
}
