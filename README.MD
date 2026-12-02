# Zombie Shooter

## Game Overview

Zombie Shooter is a 2D survival game built using Java Swing. The player must survive increasingly difficult waves of zombies and wizards while collecting coins, opening lucky blocks, and upgrading their weapon.

## Controls

- **WASD:** Move the player.
- **Mouse:** Aim your weapon.
- **Left Click:** Shoot.

## Game Features

- Increasingly difficult enemy waves.
- Zombies that chase and attack the player.
- Wizards that fire projectiles at the player.
- Collectible coins, lucky blocks, and weapon upgrades.
- Animated player and enemy sprites.
- Save and resume functionality.
- Victory, defeat, and restart screens.

## Save and Resume

The game includes a saving system that allows players to save their progress to a csv file and resume their game later.

## Compiling the Game

Open a terminal in the project's root directory and run:

```bash
javac -cp junit-platform-console-standalone-1.14.3.jar *.java
```

## Running the Game

From the project's root directory, run:

```bash
java Main.java
```

## Running JUnit Tests

After compiling the project, run:

```bash
java -jar junit-platform-console-standalone-1.14.3.jar execute -cp . --scan-class-path
```

The JUnit tests verify game logic and save and resume functionality.

## Dependencies

- Java JDK
- Java Swing
- JUnit Platform Console Standalone 1.14.3

No Maven or Gradle installation is required.