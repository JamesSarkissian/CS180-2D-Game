James Sarkissian - CS Project 5

My added extra feature will be saving and resuming progress after each wave, as waves are infinite.

This changes the way you play, as you can pick up and play at any time. The game will continue to get harder and you can keep playing as long as you want across multiple sessions. There are infinite waves and more npcs will spawn in each level that deal more damage and have more health, the player must keep upgrading and play well to continue.

#   Step                                            Oracle
1. Player rendering, WASD movement, boundaries      Eyes + test
2. Mouse click to shoot, bullets                    Eyes + test
3. Zombies render, chase player, damage             Eyes + test
4. Wizard movement and ranged fireballs             Eyes + test
5. World objects, coins, lucky blocks, upgrade      Eyes + test
6. Unlimited waves, increasing difficulty           Eyes + test
7. Title screen, HUD, victory, defeat, restart      Eyes + test + run
8. Sprite animations                                Eyes
9. Saving game state to file                        Test
10. Loading game state from file                    Test



Tour
Two kinds of opponents - Normal zombies and wizards spawn on every wave.
Three kinds of things in the world - Coins drop from zombies, lucky blocks spawn every 10-30 seconds, a workbench to upgrade your gun.
Three stages - Waves are procedurally generated, never ending.
Animation - The player has changign sprite directions, the zombies have walking animations, the wizards have walking animations as well.
Twist - Saving and Loading player data, infinite waves.

Sprites:
Wizard: https://thereaper1734.itch.io/free-pixel-art-animated-wizards-pack
Player: https://lpc.opengameart.org/content/animated-top-down-survivor-player
Zombies: https://opengameart.org/content/animated-top-down-zombie


Entries

### Entry 1 - Add Game Manager
Prompt: Create a file called GameManager that has a function called run, where it starts the game and creates the player sprite
Result: Accepted, created a new class called GameManager that creates a game panel and the character sprite. Main now calls GameManager.run() to start the rounds, this is for the restartign and victory screen, where it can now modularly start a new game.
Went wrong: nothing

### Entry 2 - Add WASD Movement
Prompt: add key listeners for wasd so that the player can move the character around freely,
when they hit D, it should face the sprite right
when they hit A, it should face the sprite left, essentialy flipping it
Result: Accepted, added movement logic to PixelSprite and keylisteners to gamepanel to listen for movement.
Went wrong: Character is oddly twitching up and down, notified it of the errror and proceeded to add north and south facing directions as well.

### Entry 3 - Add mouse shooting
Prompt: I want to add a shooting mechanic. Add a mosuelistener, that when clicked, shoots a small yellow bullet (just a small yellow square) towards where you click on the mouse, the bullet will travel for 75px or until it hits an enemy or is off the screen.
Result: Accepted, Created a new Bullet class and mouse listener that creates a Bullet class and fires in the direction of the mouse until reaching 75px or hits an enemy

Rejected: The model went on to try and update decisions.md to add an entry, I rejected that and filled it in myself.

### Entry 4 - Health bar
Prompt: Give the player a 100 health bar at the bottom left corner of the screen, it will not replenish for now, but in the future we will add it. Just a simple green bar at the bottom left corner, above the bar, have it say "currenthealth/100" add a function to damage the player as well which updates the health.
Result: Accepted, created the health bar hud using J elements, added a takeDamage function that also damages the player and lowerrs their health bar.

### Entry 5 - Enemies
Prompt: Create an enemy class, there will be two enemies, so draft it as best as you believe.

Zombies - Spawn around the outskirts of the map, slowly walk towards the player, when within 50 pixels, have them attack the player, dealing 10 damage. with a 1 second cooldown. they have 50 health, with a green health bar above their head

Wizards - spawn around the outskirts of the map, slwoly walk towards the player but stop around 200 pixels away, and shoot fireballs at the player like a bigger bullet, that if its the plaeyr does 20 damage, 3 second cooldown. they have 40 health, with also a green healthbar above their head

Result: Accepted, created an Enemy base class with shared logic for movement, health bar, and cooldown based attacks. Then added zombie and wizard subclasses overriding attack for their specific attacks. Then created a fireball class for the witches fireballs.


### Entry 6 - Coins
Prompt: Add a coin counter on the top left of the scree nthat says Coins: (amountof coins), that is updated when the player collects coins

add a coin sprite that drops from the zombie and wizards when they die, use the coin spruite in the sprite sfolder, when you pick it up/touch it, it disappears and gives it to you

Result: Accepted + One prompt "Make the coin 2x bigger", it created a coin class that spawns in when the npcs die.

### Entry 7 - Wave progression (Unlimited)
Prompt: We are going to do wave progression now
start at wave 1 with 5 zomnbies and 1 wizard, each wave adds 2 zombies and 1 wizard.
each wave zombie and wizard health increases by 10%
provide a 5 second break between waves
spawning will occur each second, spawn zombies first the nwizards
preserve health, coins, and uogrades between waves
add a wave coutner on the top middle of the screen in a swing element

if the player dies, end the session, delete all the elements, say "YOU DIED" and then have a restart button below it which restarts the game

Result: Accepted, the game now runs indefinitely, ending when the player dies to the zombies. Upon death, a You Died screen pops up and you can restart the game.

### Entry 8 Saving and Loading data
Prompt: I want to add a saving and loading data feature. After you kill the last zombie in wave, a screen will popup saying Wave x complete! and below it will be two buttons, Continue, or save and exit. Save and exit will save your current wave, upgrades, and health to a simple CSV file. and exit the program. Upon launching the program, beofre running the game, there will be a start screen, that if you have CSV data it will say Contineu from save, if no save, it will say Start game. it will also say what wave you are on, what your health is out of 100, and how much damage you do. if you have a save. simple printwriter/bufferedwriter to add lines and read from the file

Result: Accepted, game data now saves and loads in. However, I had to do follow up prompts to save coins as well as delete saves when the player dies.

