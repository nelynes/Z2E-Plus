# Z2E Plus guide

[Back to the project page](../README.md)

- [Installing](#installing)
- [Controls](#controls)
- [Hotkeys](#hotkeys)
- [Options added by Z2E Plus](#options-added-by-z2e-plus)
- [Hardcore mode](#hardcore-mode)
- [Save states](#save-states)
- [Updating and uninstalling](#updating-and-uninstalling)
- [Troubleshooting](#troubleshooting)
- [Tested devices](#tested-devices)

## Installing

**You need:** an arm64 Android device, about 450 MB of free space, and the free *Zelda II Enhanced* (ZALiA) **1.7.12 for Windows** zip from [hoverbat.itch.io/ziiaol](https://hoverbat.itch.io/ziiaol). Other versions of ZALiA are not accepted.

1. Download `Z2E-Plus.apk` from the [Releases](https://github.com/nelynes/Z2E-Plus/releases) page and install it. Android may ask you to allow installs from your browser or file manager first.
2. Download the ZALiA 1.7.12 Windows zip. Leave it zipped.
3. Open Z2E Plus. The installer screen appears:

   ![The installer screen](img/installer.png)

4. Tap **Choose the ZALiA zip** and pick the zip you downloaded. **Open HoverBat's page** takes you to the download if you don't have it yet.
5. Setup can take a few minutes, and a progress bar shows how far it is. Most of that time goes into converting the music, which makes the installed game much smaller. Keep the app open while it runs.
6. On a device with a controller, the installer then offers to set up your buttons. Press the button you want for **Confirm**, **Cancel**, **Jump** and **Attack**, so it doesn't matter whether yours has the Nintendo or the Xbox layout. The last page lets you try them: **Start** finishes and **Select** starts over. You can skip all of it, and devices with only a touch screen don't see it.
7. When it says **Install complete**, tap **Close Installer**, then open Z2E Plus again from your home screen. From now on it goes straight to the game.

The zip is only needed once. You can delete it afterwards.

## Controls

**Controllers** work out of the box, including Select and the shoulder buttons. The game's own Controls menu lets you remap them. **Confirm** and **Cancel** are the buttons for menus, set apart from **Jump** and **Attack**. Until you pick them, Jump confirms.

**Touch controls** appear when you touch the screen and hide while a controller is in use. Tap **MENU** (top left) to pause and open the touch settings:

- **Edit layout**: drag any button to move it, pinch to resize it. Save, Cancel or Reset.
- **Opacity** and **vibration**.
- **Disable**: hides the touch controls. Hold anywhere on the screen for 5 seconds to bring them back.

**Extra buttons:** in **Edit layout**, tap **EXTRA BUTTONS** to add one-tap buttons for Save state, Load state, Screenshot, Screen filter, FPS counter, Fast-forward and the side panel. Added buttons can be moved and resized like the rest, and **Save layout** keeps them.

**Quick spell:** in the spell menu, press **R1** on a spell to register it. After that, R1 casts it from anywhere, and a small box in the HUD shows which spell is ready. With nothing registered, R1 opens the spell menu.

## Hotkeys

Hold the **hotkey button** and press:

| Button | Does |
| --- | --- |
| R1 | Save state |
| L1 | Load state |
| B | Screenshot, saved to *Pictures/Zelda II Enhanced* |
| A | The side panel's screen filter on or off |
| Y | FPS counter |
| X | Fast-forward on or off. While it is on, the overworld map and dialogue run at double speed. Action scenes keep their normal speed |
| Start | Close the game |

The hotkey button is **Select** by default. Change it in **Options > Controls > Hotkey** to L2, R2, L3, R3, or turn hotkeys off. When the hotkey is Select, tapping Select on its own still works as the Magic button.

## Options added by Z2E Plus

### Display

| Option | Choices |
| --- | --- |
| Picture width | **Auto** (follows your screen), 16:9, 4:3, 8:7, 1:1. Changes right away. During a boss fight or cutscene it waits until the scene is over |
| Smooth pixels | **On** (sharp, even pixels with no shimmer) or Off (the original look). Scanlines, CRT and the other screen filters are in the [side panel](#side-panel) |
| Integer scale | Off or On. Whole-number scaling only, with borders if needed. Works with every side panel filter |

On 4:3 and square screens the menus, map, dialogue and title screen are fitted to the narrower picture.

### Gameplay & Accessibility

The **Presets** row at the top picks **Z2E Stock** (HoverBat's values, locked) or **Custom**, which unlocks:

| Option | Choices |
| --- | --- |
| Damage taken | Half, Normal, Double |
| Enemy health | Half, Normal, Double |
| Magic cost | None, Half, Normal |
| Invincibility after a hit | Double, Normal, Half |
| Knockback | Normal, Low, None |
| XP kept on game over | None, 25%, 50%, 100% |
| Some enemies drain XP on hit | Normal, Half Drain, No Drain. Normally these enemies take 10 or 20 XP when they hit Link |
| Lives after continue | 3, 5, 9 |
| Lava & water rescue | Off or On. Falling in costs two heart containers of health, and a fairy carries Link back to solid ground. With less health than that, he still loses a life |
| Dark rooms | Normal, Dim, Fully Lit. Dim shows dark rooms at 15% of their full brightness, and a bit over half with the candle or one lit torch. Fully Lit removes the darkness |

Your Custom values are remembered when you switch back to Z2E Stock.

**These settings are saved with each save file.** What you pick while playing a file belongs to that file only. What you pick on the title or file select screen is what a new file starts with. Display settings and the hotkey are the same for every file.

**Low health warning** (Off, Visual for a flashing half heart, Low, Medium, Normal) can be changed with any preset.

**Reduced flashing** (Off or On) can be changed with any preset too. The background no longer flashes for spells, boss explosions, deaths and falls between rooms. Characters turn one steady color when hit, and Link goes see-through instead of blinking while he can't be hurt.

### Redux rules

**Options > Redux Rules** holds optional rules taken from the *Zelda II Redux* hack. They follow the same **Presets** row: Z2E Stock locks them off, Custom unlocks them, and **Redux** turns every one of them on, sets Magic Cost to Half and XP drain to No Drain as Redux does, and keeps the rest of the gameplay settings at Z2E Stock. Like the gameplay settings, they are saved with each file.

| Option | Choices |
| --- | --- |
| Item drops | Every 6 kills (normal) or every 5 kills |
| Bubbles | Normal or Weaker. Weaker Bubbles have a quarter of their health, give 10 XP instead of 50, and stay gone until you leave the palace. Giant Bubbles stay as they are |
| Sword beam | Normal or Faster & Longer. The beam flies half again as fast and about three times as far |
| Fairy spell | Normal or Jump to Cancel. Press jump to turn back into Link. It only works where there is room for him, so he can't end up inside a wall |
| Spell menu | Normal or Spell Stays Ready. Your last spell is ready to cast again in each new room, without opening the menu |
| Enemy XP | Normal or All Give Some. The few enemies that gave no XP, such as Wosu, give 2 XP each |
| Crystal XP | Next Level (placing a crystal fills your XP to the next level) or Fixed (500 XP for palace 1, 1000 for palace 2, up to 3000 for palace 6) |
| Save on pause screen | Off or On. Press Select on the pause screen to save. You still continue from the usual place |
| HUD icons | Z2E Stock or Redux. Redux shows your life as hearts instead of a bar, one for each life container, filled in quarters. It also turns the Life level icon into a shield, so it is not mistaken for a heart. It is only a look, so the presets and Hardcore mode leave it as you set it |
| Continue after game over | Usual Place or Same Screen. Same Screen continues at the start of the screen where you lost your last life, just as losing a life does, instead of at the palace entrance or the North Palace |

In Hardcore mode the Redux rules stay off.

### Dev Tools

The Dev Tools page from the PC version is kept, trimmed to fit the screen.

## Hardcore mode

Hardcore mode is one run on one save file. When the lives run out, the file is over.

You choose it when you create a file: after **Done** on the name screen the game asks for **Normal** or **Hardcore**, and Hardcore shows a warning that you have to confirm. It can't be turned on or off later.

| | In Hardcore mode |
| --- | --- |
| Lives | The normal 3. Losing one is fine. The run ends at the game over |
| Game over | No Continue. The file stays on the file select screen, marked **Fallen**, and can't be played again |
| Saving | The game saves by itself every time you enter a scene and every time you die. Health, magic and lives you lose are kept track of in between, so closing the app can't undo a bad moment |
| Loading | You come back at the start of the last scene you entered, with the lives, health and magic you had. Random battle scenes on the map don't count as a place to come back to |
| Quitting | Closing the game is safe: you come back where the last save put you. **Force Gameover** in the options menu is a real game over. It warns you first, then ends the run |
| Save states | Off |
| Settings | Nothing easier than the normal game. Damage taken and enemy health can be Normal or Double, invincibility after a hit Normal or Half, XP kept on game over None or 25%. Magic cost, knockback, XP drain, lives, lava & water rescue and dark rooms stay at their normal values and are shown in dark gray |
| Cheats | Double jump and the Dev Tools are off |

Files in Hardcore mode show **Hardcore** in red on the file select screen.

### Hall of Fame

Once you have started a Hardcore run, **Hall of Fame** appears below the list on the file select screen.

A file that had its game over goes there when you erase it in **Elimination Mode**. The Hall shows the name, Link in the skin the run was played with, the three levels, and how many crystals were placed in palaces. It keeps the 10 best runs: most crystals first, then the levels added up. A run that finished the game ranks above the ones that didn't.

## Save states

**Hotkey + R1** saves, **Hotkey + L1** loads. There is one slot for each save file, and it survives closing the game.

### Not like emulator save states

An emulator freezes the whole machine, every enemy and projectile mid-air. Z2E Plus can't do that, so a save state works more like a **checkpoint that remembers exactly where you were**:

| Kept | Starts over |
| --- | --- |
| The scene and the spot Link stands on | Enemies, which respawn as if you had just walked in |
| Life, magic and lives | Projectiles, moving platforms and anything else in motion |
| XP, levels, spells and items | A boss you were fighting, back at full health |
| Keys, crystals, opened locks and collected pickups | |
| Quest progress | |

What that means in play:

- **Load puts you back in the scene, then the scene starts fresh around you.** You can't save a hit away mid-fall or with a fireball already on its way.
- **You can only save in side-view scenes, while you're in control of Link.** On the overworld map, and during cutscenes, menus and scene changes, you'll see *Cannot save now*: step into a scene or wait a moment.
- **It doesn't replace the game's own save.** Your save file is untouched by save states, so dying, continuing and saving at a palace all work as normal. A short note confirms every save and load.

## Side panel

Press the **Back** button to slide in the side panel from the right. It holds the things that belong to the app more than to the game, and the game is paused while it is open. With touch controls, **MENU > Saves and app options** opens it too.

Move with **Up** and **Down**, choose with **A**, close with **B** or Back. By touch, tap an item, or tap outside the panel to close it.

| Item | Does |
| --- | --- |
| Back up saves | Copies every save file, your settings, save states and the Hall of Fame into one file: `Download/Z2E Plus/Z2E-Plus-saves-(date).zip`. Copy that file anywhere you like |
| Restore saves | Closes the game and asks for a backup file. The saves on the device are replaced by the ones in the backup. Then open the app again |
| Rumble | Off, Light or Strong. The device vibrates when Link is hurt, when the sword lands, and when an enemy or boss goes down. Left out on devices without a vibration motor |
| Filter | Off, **Scanlines**, **CRT** (an old television: curved glass, rounded corners, a slot mask, glow, and a soft band of light rolling down) or **LCD** (a handheld's pixel grid). CRT asks the most of the device, so pick Scanlines if the game slows down. Works with every picture width, with Integer Scale and with Smooth Pixels. Hotkey + A switches it off and on |
| Exit Z2E Plus | Closes the game. Progress since your last save is lost, the same as with Hotkey + Start |

A backup made on one device restores on another, so this is also how you move your progress to a new handheld. Back up before you uninstall.

The panel has two tabs, **Options** and **About**. Switch with **Left** and **Right** or **L1** and **R1**, or tap a tab.

**About** shows the version of the app and of its game patch. The app looks for a newer version on its GitHub releases page each time it starts, pre-releases included. When there is one, a short message appears, a red **!** marks the About tab, and **Download Update** opens the new APK in your browser. Install it over the old one. Without an internet connection nothing happens. **Check for Updates** looks again.

## Updating and uninstalling

**Updating:** use **Download Update** on the side panel's About tab, or download the new `Z2E-Plus.apk` yourself, and install it over the old one. On its first start the app updates the game data by itself (no zip needed), which can take a few minutes, and then asks you to restart it once. Your saves are kept.

**Uninstalling** deletes the game data **and your saves**. Use **Back up saves** in the side panel first if you want to keep them.

## Troubleshooting

**"This is not ZALiA 1.7.12 for Windows."** The zip is a different version or a different platform. Download the 1.7.12 Windows zip again from HoverBat's page.

**"Not enough free space."** Free up about 450 MB and try again.

**Graphics look wrong right after setup.** Close the app and open it again from the home screen. The installer asks you to do this for exactly this reason.

**The D-pad does nothing.** Close and reopen the game. This has been seen once on the Anbernic RG Rotate.

**The game is installed, but I want to start over.** In Android's settings, open Z2E Plus and clear its storage. This also deletes your saves.

## Tested devices

| Device | Screen | Notes |
| --- | --- | --- |
| AYN Odin 3 Portal | 16:9 | All features |
| Samsung SM-F776U | Phone | Touch controls |
| Retroid Pocket Nova | 4:3 | All features |
| Anbernic RG Rotate | 1:1 | All features |
| Retroid Pocket Classic | 31:27 | Setup, controller buttons and gameplay, tested with 1.0.0 |
| Konkr Pocket Advance | 3:2 | Setup screen and START button fixed in 0.4.0 |

Other arm64 Android devices should work. Reports are welcome in [Issues](https://github.com/nelynes/Z2E-Plus/issues).

---

For developers: [how Z2E Plus is built](BUILDING.md).
