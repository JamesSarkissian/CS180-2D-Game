/**
 * Wizard class
 * A ranged enemy that walks toward the player but stops at 200 pixels away,
 * then shoots fireballs at the player. Fireballs deal 20 damage on hit with
 * a 3-second cooldown between shots. Has 40 health and displays a green
 * health bar above its head.
 *
 * @author Purdue CS
 * @version December 1, 2026
 */

class Wizard extends Enemy {

    // Specific wizard constants
    private static final int MAX_HEALTH = 40;
    private static final double SPEED = 1.0;
    private static final double STOP_DISTANCE = 200;
    private static final int FIREBALL_DAMAGE = 20;
    private static final long COOLDOWN_MS = 3000; // 3 seconds

    // Sprite paths
    private static final String WALK_DIR = "Sprites/WizardWalk/";
    private static final String WALK_PREFIX = "wizard_walk_";
    private static final int WALK_FRAME_COUNT = 5;
    private static final String IDLE_PATH = "Sprites/WizardIdle/wizard_idle_01.png";

    /*
     * Wizard constructor.
     *
     * @param x          starting x position
     * @param y          starting y position
     * @param gamePanel  reference to the game panel for player access and spawning fireballs
     */
    public Wizard(double x, double y, GamePanel gamePanel) {
        this(x, y, gamePanel, 1.0);
    }

    /*
     * Wizard constructor with a health multiplier for wave scaling. The base
     * max health is multiplied by healthMultiplier so each successive wave
     * spawns tougher wizards.
     *
     * @param x               starting x position
     * @param y               starting y position
     * @param gamePanel       reference to the game panel for player access
     * @param healthMultiplier scaling factor applied to base max health
     */
    public Wizard(double x, double y, GamePanel gamePanel, double healthMultiplier) {
        super(x, y, (int) Math.round(MAX_HEALTH * healthMultiplier),
                SPEED, STOP_DISTANCE, COOLDOWN_MS, gamePanel);
        loadWalkFrames(WALK_DIR, WALK_PREFIX, WALK_FRAME_COUNT);
        loadIdleFrame(IDLE_PATH);
    }

    /*
     * Ranged attack: if at or within the stop distance (i.e., the wizard has
     * reached its preferred range) and off cooldown, spawn a fireball aimed
     * at the player.
     */
    @Override
    protected void attack(double distance, double playerCenterX, double playerCenterY) {
        // Fire when the wizard is at or within its preferred range
        if (distance <= STOP_DISTANCE + 10 && isOffCooldown()) {
            // Shoot from the wizard's center toward the player's center
            double originX = this.x + getHitWidth() / 2.0;
            double originY = this.y + getHitHeight() / 2.0;
            gamePanel.addSprite(new Fireball(originX, originY, playerCenterX, playerCenterY, FIREBALL_DAMAGE));
            resetCooldown();
        }
    }
}
