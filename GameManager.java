import javax.swing.*;
import java.awt.*;
import java.util.Random;

/**
 * GameManager class
 * Central controller that starts the game, sets up the window,
 * and initializes the player sprite and enemy spawns.
 *
 * @author Purdue CS
 * @version December 1, 2026
 */

public class GameManager {

    // Number of each enemy type to spawn at start
    private static final int INITIAL_ZOMBIES = 3;
    private static final int INITIAL_WIZARDS = 2;

    /**
     * Starts the game by creating the JFrame, GamePanel,
     * player sprite, and spawning initial enemies. Must be called on the EDT.
     */
    public static void run() {
        SwingUtilities.invokeLater(() -> {
            // Initialize JFrame
            JFrame frame = new JFrame("Survivor Game");

            // Initialize GamePanel with a dark green background
            GamePanel panel = new GamePanel(Color.decode("#1d2c11"));

            // Create the player sprite at starting position
            PixelSprite player = new PixelSprite("Sprites/PlayerIdle/player_idle_01.png", 400, 300);

            // Add the player sprite to the game panel and mark it as the player
            panel.addSprite(player);
            panel.setPlayer(player);

            // Set up the frame parameters and make visible
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setSize(800, 600);
            frame.setLocationRelativeTo(null);
            frame.add(panel);
            frame.setVisible(true);

            // Spawn initial enemies at the outskirts of the map
            spawnEnemies(panel, frame.getWidth(), frame.getHeight());
        });
    }

    /*
     * Spawns zombies and wizards at random positions along the edges of the map.
     * Uses a margin from the edge to ensure enemies are visible on screen.
     *
     * @param panel    the game panel to add enemies to
     * @param width    the panel width
     * @param height   the panel height
     */
    private static void spawnEnemies(GamePanel panel, int width, int height) {
        Random rand = new Random();
        int margin = 40; // keep enemies slightly inside the visible area

        // Spawn zombies at random outskirts
        for (int i = 0; i < INITIAL_ZOMBIES; i++) {
            int[] pos = randomEdgePosition(rand, width, height, margin);
            panel.addSprite(new Zombie(pos[0], pos[1], panel));
        }

        // Spawn wizards at random outskirts
        for (int i = 0; i < INITIAL_WIZARDS; i++) {
            int[] pos = randomEdgePosition(rand, width, height, margin);
            panel.addSprite(new Wizard(pos[0], pos[1], panel));
        }
    }

    /*
     * Picks a random position along one of the four edges of the map.
     *
     * @param rand     random number generator
     * @param width    panel width
     * @param height   panel height
     * @param margin   distance from the edge
     * @return int array of [x, y]
     */
    private static int[] randomEdgePosition(Random rand, int width, int height, int margin) {
        int edge = rand.nextInt(4);
        switch (edge) {
            case 0: // top
                return new int[]{rand.nextInt(width - 2 * margin) + margin, margin};
            case 1: // bottom
                return new int[]{rand.nextInt(width - 2 * margin) + margin, height - margin};
            case 2: // left
                return new int[]{margin, rand.nextInt(height - 2 * margin) + margin};
            default: // right
                return new int[]{width - margin, rand.nextInt(height - 2 * margin) + margin};
        }
    }
}

