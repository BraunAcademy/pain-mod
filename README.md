# Pain Mod

A Fabric mod for Minecraft Java 26.4.1. Every so often a random annoying event happens, with a sound and a three second warning on the actionbar.

## Install

1. Install Fabric Loader 0.20.1 or newer for Minecraft 26.4.1.
2. Put Fabric API 0.170.1+26.4.1 and the Pain Mod jar in your `mods` folder.

On a server, the server and every player need the mod.

## Pain levels

| Level | Time between events |
| --- | --- |
| Distractive | 5 minutes |
| Irritating | 3 minutes |
| Annoying (default) | 2 minutes |
| Aggravating | 1 minute |
| Infuriating | 30 seconds |

Pick one on the Game tab when you create a world, or later under World Options in the pause menu. With commands on, `/gamerule pain-mod:pain_level infuriating` works too.

## Events

| Event | What it does |
| --- | --- |
| Inventory shuffle | Moves everything in your inventory to random slots |
| 36 wooden axes | Drops 36 wooden axes at your feet, which fill your empty slots |
| Bees | Covers your screen with bees for 10 seconds |
| Slow motion | Runs the game at 4 ticks per second for 20 seconds |
| Everything goes in bundles | Puts each stack in its own bundle |
| Hotbar drop | Drops your whole hotbar |
| Item swap | Items look like one item and act like another for a minute |
| You get hacked | Four small tasks to finish before you get your game back |
| Reversed controls | Swaps forward/back, left/right and jump/sneak for 20 seconds |
| Slippery hotbar | Your selected slot jumps around for 20 seconds |

Item swap trades tools, weapons and armor with each other, and stackable items with each other. Unstackable items without durability, such as potions and filled buckets, are left alone. While swapped, using up an item uses up the original.

## Build

You need Java 25.

    ./gradlew build                 # the jar ends up in build/libs
    ./gradlew runClient             # play with the mod
    ./gradlew runClientGameTest     # play through every event automatically

To add an event, add it to `PainEvents.java` and its name to `en_us.json`.
