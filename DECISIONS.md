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

### Entry 4
Prompt: Give the player a 100 health bar at the bottom left corner of the screen, it will not replenish for now, but in the future we will add it. Just a simple green bar at the bottom left corner, above the bar, have it say "currenthealth/100" add a function to damage the player as well which updates the health.
Result: Accepted, created the health bar hud using J elements, added a takeDamage function that also damages the player and lowerrs their health bar.

### Entry 5
Prompt: Create an enemy class, there will be two enemies, so draft it as best as you believe.

Zombies - Spawn around the outskirts of the map, slowly walk towards the player, when within 50 pixels, have them attack the player, dealing 10 damage. with a 1 second cooldown. they have 50 health, with a green health bar above their head

Wizards - spawn around the outskirts of the map, slwoly walk towards the player but stop around 200 pixels away, and shoot fireballs at the player like a bigger bullet, that if its the plaeyr does 20 damage, 3 second cooldown. they have 40 health, with also a green healthbar above their head

Result: Accepted, created an Enemy base class with shared logic for movement, health bar, and cooldown based attacks. Then added zombie and wizard subclasses overriding attack for their specific attacks. Then created a fireball class for the witches fireballs.


### Entry 6
Prompt: Add a coin counter on the top left of the scree nthat says Coins: (amountof coins), that is updated when the player collects coins

add a coin sprite that drops from the zombie and wizards when they die, use the coin spruite in the sprite sfolder, when you pick it up/touch it, it disappears and gives it to you

Result: Accepted + One prompt "Make the coin 2x bigger", it created a coin class that spawns in when the npcs die.