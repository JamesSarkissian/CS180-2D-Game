import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;

/**
 * SaveData class
 * Reads and writes a simple one-line CSV save file containing the player's
 * current wave number, number of upgrades purchased, remaining health, and
 * coin count. The same helper also reports whether a save file exists and
 * exposes the parsed values so the start screen can show the saved progress.
 *
 * File format (comma separated, single data line):
 *   wave,upgrades,health,coins
 *
 * @author Purdue CS
 * @version December 1, 2026
 */
public class SaveData {

    // Default name of the CSV save file, kept next to the program's working dir
    public static final String SAVE_FILE = "save.csv";

    // The persisted fields
    private final int wave;
    private final int upgrades;
    private final int health;
    private final int coins;

    /*
     * Constructs a save record.
     *
     * @param wave     the current wave number
     * @param upgrades the number of damage upgrades purchased
     * @param health   the player's current health
     * @param coins    the number of coins held
     */
    public SaveData(int wave, int upgrades, int health, int coins) {
        this.wave = wave;
        this.upgrades = upgrades;
        this.health = health;
        this.coins = coins;
    }

    // The saved wave number
    public int getWave() {
        return this.wave;
    }

    // The saved number of upgrades purchased
    public int getUpgrades() {
        return this.upgrades;
    }

    // The saved player health
    public int getHealth() {
        return this.health;
    }

    // The saved number of coins held
    public int getCoins() {
        return this.coins;
    }

    /*
     * Reports whether a save file currently exists on disk.
     *
     * @return true when the save file is present
     */
    public static boolean exists() {
        return new File(SAVE_FILE).exists();
    }

    /*
     * Deletes the save file, resetting saved progress. Used when the player dies
     * so a run cannot be continued past death. A missing file is treated as a
     * no-op.
     *
     * @return true when a file was removed, false when there was nothing to delete
     */
    public static boolean delete() {
        File file = new File(SAVE_FILE);
        return file.exists() && file.delete();
    }

    /*
     * Writes the given save record to the CSV file, overwriting any previous
     * contents. A single data line "wave,upgrades,health,coins" is produced
     * using a PrintWriter wrapping a FileWriter.
     *
     * @param wave     the current wave number
     * @param upgrades the number of upgrades purchased
     * @param health   the player's current health
     * @param coins    the number of coins held
     */
    public static void save(int wave, int upgrades, int health, int coins) {
        try (PrintWriter out = new PrintWriter(new FileWriter(SAVE_FILE))) {
            out.println(wave + "," + upgrades + "," + health + "," + coins);
        } catch (IOException e) {
            System.err.println("Could not write save file: " + e.getMessage());
        }
    }

    /*
     * Reads the first data line of the CSV save file and parses it into a
     * SaveData record. Blank lines and malformed entries are ignored, and a
     * missing/unreadable file yields null so callers can fall back to a fresh
     * game.
     *
     * @return the parsed SaveData, or null when no valid save is present
     */
    public static SaveData load() {
        File file = new File(SAVE_FILE);
        if (!file.exists()) {
            return null;
        }
        try (BufferedReader in = new BufferedReader(new FileReader(file))) {
            String line = in.readLine();
            if (line == null || line.isBlank()) {
                return null;
            }
            String[] parts = line.split(",");
            if (parts.length < 3) {
                return null;
            }
            int wave = Integer.parseInt(parts[0].trim());
            int upgrades = Integer.parseInt(parts[1].trim());
            int health = Integer.parseInt(parts[2].trim());
            // Older 3-field saves have no coins column; default them to 0
            int coins = parts.length >= 4 ? Integer.parseInt(parts[3].trim()) : 0;
            return new SaveData(wave, upgrades, health, coins);
        } catch (IOException | NumberFormatException e) {
            System.err.println("Could not read save file: " + e.getMessage());
            return null;
        }
    }
}
