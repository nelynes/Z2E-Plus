# How Z2E Plus is built

[Back to the guide](GUIDE.md)

Z2E Plus never ships HoverBat's game files. The APK carries the Android runtime, our code and a small patch. The game is assembled on the player's device from their own ZALiA 1.7.12 zip.

## The pieces

| Folder | What it holds |
| --- | --- |
| `mod/` | The game changes. `patch_zx.py` applies them to HoverBat's GameMaker: Studio 1.4 project. `new_scripts`, `new_shaders` and `new_sprites` hold the new files |
| `android/touch/` | The app's own Java: touch controls (`ZTouch`), screenshots (`ZShot`), the installer screen (`ZSetup`), the on-device patcher (`ZBuild`), the music converter (`ZAudio`, `ZOgg`) and the data path hook (`ZData`) |
| `android/native/` | The Ogg Vorbis encoder the converter uses: `z2eogg.c`, and `build_ogg.bat`, which compiles it with libogg and libvorbis into `libz2eogg.so` |
| `patch/` | What the app applies on the device, made by `tools/make_patch.py`. `patch.bin` is the single file packed into the APK |
| `tools/` | `make_patch.py` (builds `patch/`), `make_art.py` (draws the README pictures) |
| `patcher/` | An older PC patcher that builds a whole APK on Windows. Kept for reference |

## What happens on the device

1. The app opens to the game. If the game data is missing or from an older version, it hands over to the installer screen instead.
2. The installer reads the chosen zip as a stream and checks every file against known hashes.
3. `data.win` is patched: a binary diff for the code, strings and tables, then the texture page is rebuilt by copying each picture from the player's own page to its new place and adding the new art (spell icons, half heart). The plain WAV tracks are converted to Ogg Vorbis, one at a time. A track that can't be converted, or wouldn't get smaller, stays as it is.
4. The result is written as `game.zip` in the app's private storage, with a copy of the original `data.win` so that an app update can patch again without the zip.
5. The player restarts the app, and the GameMaker runner loads `game.zip`.

## Making a new version

1. Run `mod/patch_zx.py` on a clean copy of HoverBat's source and build it in GameMaker: Studio 1.4 with *Create Executable > Zip*.
2. Run `tools/make_patch.py` with the official 1.7.12 files and the new build to refresh `patch/`, giving it a new version string.
3. Pack `patch/patch.bin` into the app as `assets/z2e/patch.bin`, compile `android/touch/` into `classes2.dex`, add `libz2eogg.so` under `lib/arm64-v8a/`, then align and sign.

Installs signed with the same key update in place and keep saves, so the release key must stay the same for every version.

## Licences

HoverBat's ZALiA source is published under a BSD-style licence, reproduced in [NOTICE](../NOTICE) with the credits for the runtime pieces.
