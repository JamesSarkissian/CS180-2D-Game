/**
 * Zombie class
 * A melee enemy that slowly walks toward the player and attacks when within
 * 50 pixels. Deals 10 damage per attack with a 1-second cooldown.
 * Has 50 health and displays a green health bar above its head.
 *
 * @author Purdue CS
 * @version December 1, 2026
 */

class Zombie extends Enemy {

    // Specific zombie constants
    private static final int MAX_HEALTH = 50;
    private static final double SPEED = 1.2;
    private static final double ATTACK_RANGE = 50;
    private static final int ATTACK_DAMAGE = 10;
    private static final long COOLDOWN_MS = 1000; // 1 second

    // Sprite paths
    private static final String WALK_DIR = "Sprites/ZombieWalk/";
    private static final String WALK_PREFIX = "zombie_walk_";
    private static final int WALK_FRAME_COUNT = 5;
    private static final String IDLE_PATH = "Sprites/ZombieIdle/zombie_idle_01.png";

    /*
     * Zombie constructor.
     *
     * @param x          starting x position
     * @param y          starting y position
     * @param gamePanel  reference to the game panel for player access
     */
    public Zombie(double x, double y, GamePanel gamePanel) {
        this(x, y, gamePanel, 1.0);
    }

    /*
     * Zombie constructor with a health multiplier for wave scaling. The base
     * max health is multiplied by healthMultiplier so each successive wave
     * spawns tougher zombies.
     *
     * @param x               starting x position
     * @param y               starting y position
     * @param gamePanel       reference to the game panel for player access
     * @param healthMultiplier scaling factor applied to base max health
     */
    public Zombie(double x, double y, GamePanel gamePanel, double healthMultiplier) {
        super(x, y, (int) Math.round(MAX_HEALTH * healthMultiplier),
                SPEED, ATTACK_RANGE, COOLDOWN_MS, gamePanel);
        loadWalkFrames(WALK_DIR, WALK_PREFIX, WALK_FRAME_COUNT);
        loadIdleFrame(IDLE_PATH);
    }

    /*
     * Melee attack: if within ATTACK_RANGE of the player and off cooldown,
     * deal ATTACK_DAMAGE to the player.
     */
    @Override
    protected void attack(double distance, double playerCenterX, double playerCenterY) {
        if (distance <= ATTACK_RANGE && isOffCooldown()) {
            gamePanel.damagePlayer(ATTACK_DAMAGE);
            resetCooldown();
        }
    }
}
