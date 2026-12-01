import javax.swing.*;
import java.awt.*;

/**
 * GameManager class
 * Central controller that first shows a start screen, then starts the game,
 * sets up the window, and initializes the player sprite. The start screen
 * offers "Continue from Save" when a CSV save file is present (and reports the
 * saved wave, health, and damage) or "Start Game" otherwise. Wave-based enemy
 * spawning is orchestrated internally by GamePanel. When the player dies,
 * GamePanel shows a restart button that calls back into showStartScreen() to
 * start a brand-new session (the current window is disposed first). When the
 * player chooses Save and Exit between waves, the saved progress is written and
 * the program terminates.
 *
 * @author Purdue CS
 * @version December 1, 2026
 */

public class GameManager {

    /**
     * Entry point invoked from Main. Shows the start screen on the EDT.
     */
    public static void run() {
        showStartScreen();
    }

    /*
     * Builds and displays the start screen in its own JFrame. If a save file
     * exists, the primary button reads "Continue from Save" and an info line
     * shows the saved wave, health (out of 100), and current damage; otherwise
     * the button reads "Start Game". Pressing the button disposes this window
     * and launches a game, optionally restoring the save. Must be called on
     * the EDT.
     */
    private static void showStartScreen() {
        SwingUtilities.invokeLater(() -> {
            SaveData data = SaveData.load();
            boolean hasSave = data != null;

            JFrame frame = new JFrame("Survivor Game");
            JPanel screen = new JPanel(null);
            screen.setBackground(Color.decode("#1d2c11"));

            JLabel title = new JLabel("Survivor Game");
            title.setForeground(Color.WHITE);
            title.setFont(title.getFont().deriveFont(Font.BOLD, 44f));
            title.setHorizontalAlignment(SwingConstants.CENTER);
            title.setBounds(0, 140, 800, 60);
            screen.add(title);

            if (hasSave) {
                int damage = GamePanel.damageForUpgrades(data.getUpgrades());
                JLabel info = new JLabel("Wave " + data.getWave()
                        + "   |   Health " + data.getHealth() + "/100"
                        + "   |   Damage " + damage);
                info.setForeground(Color.WHITE);
                info.setFont(info.getFont().deriveFont(Font.PLAIN, 20f));
                info.setHorizontalAlignment(SwingConstants.CENTER);
                info.setBounds(0, 230, 800, 30);
                screen.add(info);
            }

            JButton button = new JButton(hasSave ? "Continue from Save" : "Start Game");
            button.addActionListener(e -> {
                frame.dispose();
                startGame(hasSave ? data : null);
            });
            Dimension pref = button.getPreferredSize();
            button.setBounds((800 - pref.width) / 2, 300, pref.width, pref.height);
            screen.add(button);

            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setSize(800, 600);
            frame.setLocationRelativeTo(null);
            frame.add(screen);
            frame.setVisible(true);
        });
    }

    /*
     * Starts a game session by creating the JFrame, GamePanel, and player
     * sprite. Must be called on the EDT. The panel handles all wave spawning.
     * When a non-null save record is supplied, the player's health and the
     * saved wave/upgrades are restored before play begins.
     *
     * @param data the save record to restore, or null to begin a fresh game
     */
    private static void startGame(SaveData data) {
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

            // Restore saved progress (wave, upgrades, health) when continuing
            if (data != null) {
                panel.restoreProgress(data);
                player.setHealth(data.getHealth());
            }

            // When the player dies and presses Restart, close this window and
            // return to the start screen.
            panel.setOnRestart(() -> {
                frame.dispose();
                showStartScreen();
            });

            // When the player saves and exits between waves, close the window
            // and terminate the program.
            panel.setOnSaveExit(() -> {
                frame.dispose();
                System.exit(0);
            });

            // Set up the frame parameters and make visible
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setSize(800, 600);
            frame.setLocationRelativeTo(null);
            frame.add(panel);
            frame.setVisible(true);
        });
    }
}
