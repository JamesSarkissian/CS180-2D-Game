import javax.swing.*;
import java.awt.*;

/**
 * GameManager class
 * Central controller that starts the game, sets up the window,
 * and initializes the player sprite.
 *
 * @author Purdue CS
 * @version December 1, 2026
 */

public class GameManager {

    /**
     * Starts the game by creating the JFrame, GamePanel,
     * and the player sprite. Must be called on the EDT.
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
        });
    }
}

