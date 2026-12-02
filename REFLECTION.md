# Reflection — Entry 8: Saving and Loading Data

Entry 8 was messy because the AI produced a working save/load feature, but the first result did not preserve everything needed to continue a run or reset saved progress after death. My original prompt was:

"I want to add a saving and loading data feature. After you kill the last zombie in wave, a screen will popup saying Wave x complete! and below it will be two buttons, Continue, or save and exit. Save and exit will save your current wave, upgrades, and health to a simple CSV file. and exit the program. Upon launching the program, beofre running the game, there will be a start screen, that if you have CSV data it will say Contineu from save, if no save, it will say Start game. it will also say what wave you are on, what your health is out of 100, and how much damage you do. if you have a save. simple printwriter/bufferedwriter to add lines and read from the file"

The model added `SaveData.java` for CSV reading and writing, a wave-complete menu in `GamePanel.java`, and a start screen in `GameManager.java`. I accepted the feature, but I needed follow-up prompts to save coins and delete saves when the player died. The problems and fixes were as follows.

The first problem was that coins were not saved. My prompt listed wave, upgrades, and health, but not coins. Saving purchased upgrades did not preserve the unspent coins which are important to gameplay. The correction had to cover writing, reading, and restoring the value, as these excerpts show:

```java
// SaveData.java — write and read the fourth CSV field
out.println(wave + "," + upgrades + "," + health + "," + coins);
// Older 3-field saves have no coins column; default them to 0
int coins = parts.length >= 4 ? Integer.parseInt(parts[3].trim()) : 0;
return new SaveData(wave, upgrades, health, coins);

// GamePanel.java — pass coins into the save and restore them on load
SaveData.save(this.waveNumber, this.upgradeCount, health, this.coinCount);
this.coinCount = data.getCoins();
```

The second problem was that dying did not reset the saved data. zthe CSV still held the data from the start of the round, allowing that to be replayed. My original prompt described saving and starting, but never specified when a save should become invalid. The corrected death handler now includes:

```java
// GamePanel.java — inside handlePlayerDeath()
// Death resets saved progress so the run cannot be continued past death
SaveData.delete();

// SaveData.java
public static boolean delete() {
    File file = new File(SAVE_FILE);
    return file.exists() && file.delete();
}
```

My recovery technique was targeted follow-up prompting: identify each missing behavior and ask for a correction to the existing feature. To verify the final result for this reflection, I compiled the project and ran the three existing saving, loading, and round-trip JUnit tests in a temporary directory. All three passed. The saving test checks that `SaveData.save(7, 3, 42, 19)` produces exactly `7,3,42,19`; the loading test checks all four fields, including 30 coins; and the round-trip test checks that every saved value survives reloading. I also inspected the deletion call in the death handler. These tests verify persistence, but they do not directly prove that dying removes an existing save during gameplay.

Next time, I would list every value that must survive a restart, including unspent coins, instead of assuming the model would infer the complete game state. I would also specify when to save and delete data better. I learned that being specific is the best thing you can do to be more accurate with an agent.

One more thing, I forgot to timestamp milestones in EdDiscussions, please check out the github commit history instead https://github.com/JamesSarkissian/CS180-2D-Game
Sorry.