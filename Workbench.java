import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Set;

/**
 * Workbench class
 * A static interactive sprite placed above the center of the map. When the
 * player walks near it the GamePanel shows an upgrade prompt; pressing the
 * interact key spends coins to grant the player a permanent damage buff. The
 * workbench itself only renders and tracks its position; the upgrade economy
 * lives in GamePanel.
 *
 * @author Purdue CS
 * @version December 1, 2026
 */

class Workbench implements Sprite {

    // Path to the workbench sprite image
    private static final String IMAGE_PATH = "Sprites/Workbench.png";
    // Rendered size in pixels. The source image is 1536x1024 (3:2), so we keep
    // that ratio for a large-but-not-overwhelming bench.
    private static final int DRAW_WIDTH = 110;
    private static final int DRAW_HEIGHT = 73;
    // Collision hit box used for the "walk near it" proximity test; slightly
    // padded around the sprite so the prompt appears when meaningfully close.
    private static final int HITBOX_SIZE = 96;
    // Distance (in pixels) the workbench's center sits above the map's center.
    private static final int OFFSET_ABOVE_CENTER = 150;

    // Current top-left position (computed from the panel size each frame)
    private double x;
    private double y;
    // Whether the position has been anchored to the map center yet
    private boolean placed;

    // Image to be rendered
    private BufferedImage image;

    /*
     * Workbench constructor - reads the sprite image. Its on-screen position is
     * anchored to the center of the map on the first update, since the panel
     * dimensions are not known until the game is laid out.
     */
    public Workbench() {
        this.placed = false;
        try {
            image = ImageIO.read(new File(IMAGE_PATH));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /*
     * Workbenches stay stationary, but anchor themselves 150 pixels above the
     * center of the map once the panel dimensions become available.
     */
    @Override
    public void update(Set<Integer> keys, int frameW, int frameH) {
        if (!placed && frameW > 0 && frameH > 0) {
            this.x = (frameW - DRAW_WIDTH) / 2.0;
            this.y = (frameH / 2.0) - OFFSET_ABOVE_CENTER - (DRAW_HEIGHT / 2.0);
            this.placed = true;
        }
    }

    /*
     * Draw the workbench image scaled to its rendered size at its position.
     */
    @Override
    public void draw(Graphics2D g, double xx, double yy, int frameW, int frameH) {
        this.x = xx;
        this.y = yy;
        if (image == null) {
            return;
        }
        g.drawImage(image, (int) x, (int) y, DRAW_WIDTH, DRAW_HEIGHT, null);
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
}
