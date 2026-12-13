# Z2E Plus guide

[Back to the project page](../README.md)

- [Installing](#installing)
- [Controls](#controls)
- [Hotkeys](#hotkeys)
- [Options added by Z2E Plus](#options-added-by-z2e-plus)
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
6. When it says **Install complete**, tap **Close Installer**, then open Z2E Plus again from your home screen. From now on it goes straight to the game.

The zip is only needed once. You can delete it afterwards.

## Controls

**Controllers** work out of the box, including Select and the shoulder buttons. The game's own Controls menu lets you remap them.

**Touch controls** appear when you touch the screen and hide while a controller is in use. Tap **MENU** (top left) to pause and open the touch settings:

- **Edit layout**: drag any button to move it, pinch to resize it. Save, Cancel or Reset.
- **Opacity** and **vibration**.
- **Disable**: hides the touch controls. Hold anywhere on the screen for 5 seconds to bring them back.

**Quick spell:** in the spell menu, press **R1** on a spell to register it. After that, R1 casts it from anywhere, and a small box in the HUD shows which spell is ready. With nothing registered, R1 opens the spell menu.

## Hotkeys

Hold the **hotkey button** and press:

| Button | Does |
| --- | --- |
| R1 | Save state |
| L1 | Load state |
| B | Screenshot, saved to *Pictures/Zelda II Enhanced* |
| A | Screen filter on or off |
| Y | FPS counter |
| Start | Close the game |

The hotkey button is **Select** by default. Change it in **Options > Controls > Hotkey** to L2, R2, L3, R3, or turn hotkeys off. When the hotkey is Select, tapping Select on its own still works as the Magic button.

## Options added by Z2E Plus

### Display

| Option | Choices |
| --- | --- |
| Picture width | **Auto** (follows your screen), 16:9, 4:3, 8:7, 1:1. Changes right away. During a boss fight or cutscene it waits until the scene is over |
| Screen filter | **Smooth Pixels** (sharp, even pixels with no shimmer) or Original |
| Integer scale | Off or On. Whole-number scaling only, with borders if needed |

On 4:3 and square screens the menus, map, dialogue and title screen are fitted to the narrower picture.

### Gameplay & Accessibility

The **Presets** row at the top picks **Z2E Stock** (HoverBat's values, locked) or **Custom**, which unlocks:

| Option | Choices |
| --- | --- |
| Damage taken | Half, Normal, Double |
| Enemy health | Half, Normal, Double |
| Magic cost | None, Half, Normal |
| Invincibility after a hit | Double, Normal, Half |
| XP kept on game over | None, 25%, 50%, 100% |
| Some enemies drain XP on hit | Normal, Half Drain, No Drain. Normally these enemies take 10 or 20 XP when they hit Link |
| Lives after continue | 3, 5, 9 |
| Lava & water rescue | Off or On. Falling in costs two heart containers of health, and a fairy carries Link back to solid ground. With less health than that, he still loses a life |
| Low health warning | Off, Visual (a flashing half heart), Low, Medium, Normal |
| Knockback | Normal, Low, None |

Your Custom values are remembered when you switch back to Z2E Stock.

**Reduced flashing** (Off or On) works with either preset. The background no longer flashes for spells, boss explosions, deaths and falls between rooms. Characters turn one steady color when hit, and Link goes see-through instead of blinking while he can't be hurt.

### Dev Tools

The Dev Tools page from the PC version is kept, trimmed to fit the screen.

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

## Updating and uninstalling

**Updating:** install the new `Z2E-Plus.apk` over the old one. On its first start the app updates the game data by itself (no zip needed), which can take a few minutes, and then asks you to restart it once. Your saves are kept.

**Uninstalling** deletes the game data **and your saves**.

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

Other arm64 Android devices should work. Reports are welcome in [Issues](https://github.com/nelynes/Z2E-Plus/issues).

---

For developers: [how Z2E Plus is built](BUILDING.md).
