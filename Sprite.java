import java.awt.*;
import java.util.Set;

/**
 * Interface Sprite
 * Default methods to implement 2d sprite objects
 *
 * @author Purdue CS
 * @version April 10, 2026
 */

public interface Sprite {

    // Draw method -> allows inheritors to call draw
    void draw(Graphics2D g, double x, double y, int frameW, int frameH);

    // Allows inheritors to have getX and Y methods
    double getX();

    double getY();

    /**
     * Per-tick update hook. Called by the GamePanel every frame with the set of
     * currently pressed key codes and the panel dimensions, so a sprite can move
     * (e.g. the player) or otherwise react to input. The default implementation
     * does nothing, so non-interactive sprites are unaffected.
     *
     * @param keys    the set of pressed KeyEvent key codes
     * @param frameW  the panel width in pixels
     * @param frameH  the panel height in pixels
     */
    default void update(Set<Integer> keys, int frameW, int frameH) {
        // No-op by default
    }

    /**
     * Reports whether this sprite should remain in the game. Sprites that return
     * false are removed from the panel on the next update cycle (e.g. a bullet that
     * has traveled its maximum range or left the screen). Defaults to true so that
     * ordinary sprites such as the player and enemies persist.
     *
     * @return true if the sprite is still active and should be kept
     */
    default boolean isAlive() {
        return true;
    }

    /**
     * Reports whether this sprite counts as an enemy that bullets can hit.
     * Defaults to false so the player and bullets are not treated as targets.
     * Enemy sprites (zombies, wizards) override this to return true.
     *
     * @return true if this sprite is a hostile target
     */
    default boolean isEnemy() {
        return false;
    }

    /**
     * Width of the sprite's collision hit box in pixels. Defaults to 0 so that
     * sprites without a defined size simply do not register collisions until they
     * override it.
     *
     * @return the hit box width
     */
    default int getHitWidth() {
        return 0;
    }

    /**
     * Height of the sprite's collision hit box in pixels. Defaults to 0.
     *
     * @return the hit box height
     */
    default int getHitHeight() {
        return 0;
    }
}

