# Pain Mod

A Fabric mod for Minecraft Java 26.4.1. Every so often a random annoying event happens, with a sound and a three second warning on the actionbar.

## Install

1. Install Fabric Loader 0.20.1 or newer for Minecraft 26.4.1.
2. Put Fabric API 0.170.1+26.4.1 and the Pain Mod jar in your `mods` folder.

On a server, the server and every player need the mod.

## Pain levels

| Level | Time between events |
| --- | --- |
| Distractive | 2 minutes |
| Irritating | 1 minute |
| Annoying (default) | 45 seconds |
| Aggravating | 30 seconds |
| Infuriating | 15 seconds |
| Pain | 10 seconds |
| Custom | Any time you set with `/pain every` |

Pick one on the Game tab when you create a world, or later under World Options in the pause menu.

## Commands

These work in survival without cheats in your own world. On someone else's world you have to be an operator.

| Command | What it does |
| --- | --- |
| `/pain` | Shows the current level |
| `/pain level <level>` | Changes the level |
| `/pain every <seconds>` | Sets a custom time, 5 seconds or more |
| `/pain test <event>` | Starts one event on you right away |

## Events

Lasting events go on for 20 seconds unless it says otherwise.

| Event | Name in `/pain test` | What it does |
| --- | --- | --- |
| Inventory shuffle | `shuffle_inventory` | Moves everything in your inventory to random slots |
| 36 wooden axes | `wooden_axes` | Drops 36 wooden axes at your feet, which fill your empty slots |
| Everything goes in bundles | `bundles` | Puts each stack in its own bundle |
| Item swap | `item_swap` | Items look like one item and act like another for a minute |
| Slow motion | `slow_motion` | Runs the game at 0.2x speed |
| Fast forward | `fast_forward` | Runs the game at 3x speed |
| Slippery hotbar | `slippery_hotbar` | Your selected slot jumps around |
| Hiccups | `hiccups` | Throws you up and sideways every 2 seconds |
| Creeper behind you | `creeper_noises` | Plays creeper hisses behind you. There is no creeper |
| Shrinking | `tiny` | Makes you a fifth of your size |
| Bees | `bees` | Fills your screen with see-through bees |
| Darkness | `darkness` | Fades your screen to black and back |
| Upside down | `upside_down` | Flips the whole screen upside down |
| Sideways | `sideways` | Turns the whole screen on its side |
| Spinning | `spinning` | Spins the whole screen |
| Reversed controls | `reversed_controls` | Swaps forward/back, left/right and jump/sneak |
| Inverted mouse | `inverted_mouse` | Looking around goes the wrong way |
| Zoom | `zoom` | Zooms your view in |
| You get hacked | `chores` | Four small tasks to finish before you get your game back |
| Pop-ups | `popups` | A pile of fake ads to close one by one |

Item swap trades tools, weapons and armor with each other, and stackable items with each other. Unstackable items without durability, such as potions and filled buckets, are left alone. While swapped, using up an item uses up the original.

While the screen is turned, clicking on a button where you see it still works.

## Build

You need Java 25.

    ./gradlew build                 # the jar ends up in build/libs
    ./gradlew playtest              # put the newest build in playtest/mods
    ./gradlew runClient             # play without the launcher
    ./gradlew runClientGameTest     # play through every event automatically

To add an event, add it to `PainEvents.java` and its name to `en_us.json`.
