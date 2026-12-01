import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;

/**
 * GamePanel class
 * A class that extends JPanel
 * Constructor sets background color, initializes the sprite array, and starts an animation timer
 *
 * @author Purdue CS
 * @version April 10, 2026
 */

class GamePanel extends JPanel {
    // A list that contains the sprites to be animated
    private final ArrayList<Sprite> sprites;
    // The set of key codes currently being held down
    private final Set<Integer> pressedKeys;
    // The player sprite (the one driven by WASD input), if any
    private Sprite player;

    public GamePanel(Color color) {
        sprites = new ArrayList<>();
        pressedKeys = new HashSet<>();
        setFocusable(true);
        setBackground(color);

        // Listen for key presses/releases so the player can move with WASD
        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                pressedKeys.add(e.getKeyCode());
            }

            @Override
            public void keyReleased(KeyEvent e) {
                pressedKeys.remove(e.getKeyCode());
            }
        });

        // Listen for mouse clicks so the player can shoot a bullet toward the cursor
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                // Fire from the center of the player so the bullet starts at the sprite
                double originX = player != null ? player.getX() + player.getHitWidth() / 2.0 : getWidth() / 2.0;
                double originY = player != null ? player.getY() + player.getHitHeight() / 2.0 : getHeight() / 2.0;
                sprites.add(new Bullet(originX, originY, e.getX(), e.getY()));
            }
        });

        // Sets a basic timer that updates and repaints the sprites on a set interval
        new Timer(16, e -> {
            // Let every sprite react to the current input state first
            for (Sprite s : sprites) {
                s.update(pressedKeys, getWidth(), getHeight());
            }
            // Resolve bullet/enemy collisions and prune dead sprites
            processCollisions();
            Iterator<Sprite> it = sprites.iterator();
            while (it.hasNext()) {
                if (!it.next().isAlive()) {
                    it.remove();
                }
            }
            repaint();
        }).start();
    }

    /*
     * For every living bullet, check overlap with each enemy sprite. On a hit the
     * bullet is killed and the enemy is flagged as hit (the enemy's own damage
     * handling is added in a later step). This is a lightweight AABB check that
     * keeps the shooting mechanic self-contained for now.
     */
    private void processCollisions() {
        for (Sprite bullet : sprites) {
            if (!(bullet instanceof Bullet) || !bullet.isAlive()) {
                continue;
            }
            for (Sprite target : sprites) {
                if (!target.isEnemy() || !target.isAlive()) {
                    continue;
                }
                if (overlaps(bullet, target)) {
                    ((Bullet) bullet).kill();
                    break;
                }
            }
        }
    }

    // Axis-aligned bounding-box overlap test between two sprites
    private boolean overlaps(Sprite a, Sprite b) {
        return a.getX() < b.getX() + b.getHitWidth()
                && a.getX() + a.getHitWidth() > b.getX()
                && a.getY() < b.getY() + b.getHitHeight()
                && a.getY() + a.getHitHeight() > b.getY();
    }

    // Designate a specific sprite as the player that responds to keyboard input
    public void setPlayer(Sprite p) {
        this.player = p;
    }

    // The current player sprite, or null if none has been set
    public Sprite getPlayer() {
        return this.player;
    }

    // Method to add sprites to the game panel
    public void addSprite(Sprite s) {
        this.sprites.add(s);
    }

    // Method that loops through all sprites and draws them every time repaint is called by the timer
    protected void paintComponent(Graphics g) {
        // This super call is required!
        super.paintComponent(g);
        // Loop through sprites and call draw on each
        for (Sprite s : sprites) {
            s.draw((Graphics2D) g, s.getX(), s.getY(), getWidth(), getHeight());
        }
    }

}
