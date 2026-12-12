# Z2E Plus

An Android version of HoverBat's **Zelda II Enhanced** (ZALiA 1.7.12), with touch
controls, controller fixes, save states, display options and more.

This repository holds **no game content**. The patcher builds the app from your own
copy of the free Windows release, so you need to download that first.

## Make the app

1. Download **ZALiA 1.7.12 for Windows** from <https://hoverbat.itch.io/ziiaol>.
2. Download the patcher from this repository's Releases page and run it.
   Choose the zip you downloaded (or the folder you unzipped it to).
3. After a minute you get `Z2E-Plus.apk` next to the patcher. Copy it to your
   Android device and install it (arm64 devices, Android 5 or newer).

Keep `z2e_signing_key.pem`, which the patcher creates next to itself. Later
versions made with the same key install over the old one and keep your saves.

The patcher downloads two public runtime files the first time it runs: the
GameMaker Java wrapper used by the AM2R Android port, and the arm64 GameMaker
runner from the PortMaster port of Zelda II Enhanced. Both are checked by hash.

### Running from source

```
pip install -r requirements.txt
python patcher/z2e_patch.py path/to/ZALiA_1.7.12.zip
```

With no argument a small window opens. If `ffmpeg` is on the PATH (or the
`soundfile` package is installed) the music is converted to Ogg, which roughly
halves the app's size.

## What is added

- Native arm64 Android app with working controllers, including Select and L1
- On-screen touch controls with a layout editor, opacity and vibration settings
- Hotkey combos: save state, load state, screenshot, FPS counter, quit
- Save states that restore position, life, magic, XP, items and quest progress
- Quick spell slot on R1 with full-colour spell icons
- Display page: picture width (Auto, 16:9, 4:3, 8:7, 1:1), Smooth Pixels filter, integer scale
- Gameplay & Accessibility page with presets: Z2E Stock or Custom damage, enemy
  health, magic cost, invincibility time, XP kept, lives, low health warning, knockback
- Menus, dialogue, map and title fitted to 4:3 and square screens
- A secret dev room

## How the patch works

`patch/` is everything this project adds, and nothing else:

| File | What it is |
| --- | --- |
| `data_prefix.bsdiff` | Binary diff of the game code, strings and tables in `data.win` |
| `textures.json` | Where each picture goes on the rebuilt texture page. The pixels come from the player's `data.win` |
| `art/` | Pictures that are new in this mod (spell icons, half heart) |
| `apk/` | The Android shell: our files, and diffs against the AM2R wrapper's files |
| `patch.json` | Hashes of the expected inputs and how each APK file is made |

`mod/` is the source of the changes: `patch_zx.py` applies them to HoverBat's
GameMaker project (https://github.com/HoverBat1), and `new_scripts`, `new_shaders`
and `new_sprites` hold the new files. `android/` has the touch controls and the
scripts used to pack and test builds. `tools/make_patch.py` turns a GameMaker Zip
build of the patched project into `patch/`.

## Credits

- **HoverBat**: Zelda II Enhanced (ZALiA). See `NOTICE`.
- **AM2R Community Developers**: the Android wrapper APK
- **PortMaster** and **JeodC**: the arm64 GameMaker runner (gmloader-next port)
- Zelda II: The Adventure of Link is a trademark of Nintendo. This is a
  non-commercial fan project, not affiliated with or endorsed by Nintendo.
