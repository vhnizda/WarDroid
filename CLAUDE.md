# WarDroid: notes for Claude

WarDroid is an Android port of Warcraft II, built on the Stratagus engine and the Wargus game scripts. The goal is to make it feel as if it had been built for touch: first the battlefield controls, now the menus. The README lists the player-facing features; `docs/developer-notes.md` has the full build setup.

Machine-specific details (phones, emulator, local folders) are in `CLAUDE.local.md`, which is not committed.

## How I like to work

- **Explain in plain words.** I decide how the game should look and feel; you do the code. Describe changes by what I'll see on screen, not by function names.
- **"Read it back" means wait.** When I describe a feature and ask you to read it back, restate it in your own words and wait for my approval before changing anything.
- **Show, don't tell.** After a visual change, test it on the emulator and send me screenshots. Say plainly what you tested and what you couldn't (for example, multiplayer joining needs a second device; I test that myself).
- **Only the clear cases.** When I ask for a batch of screens, do the ones where the right answer is obvious and list the others for review rather than guessing.
- **Mention side findings, don't fix them unasked.** If you notice a bug outside the request, tell me and let me decide.
- **Commit only when I ask**, then push straight away: the GitHub repo is public and should match my machine. End commit messages with the Co-Authored-By line.
- **Install on phones only when I ask.** "Push it to the phone" means install the current build and copy the changed scripts to the connected phone.
- **Ask before downloading anything.**
- **Heavy files go in `D:\WarcraftAI-work`**, never in the project folder.

## Never commit game data

The repo is public and holds no Blizzard files. `data.Wargus`, the CD files and any APK with bundled data stay out of git (see `.gitignore`). The offline APK lives only in `D:\WarcraftAI-work\offline`.

## Layout and the patch workflow

- `engine/stratagus` and `game/wargus` are git submodules pointing at upstream. Our changes to them are **not** committed inside the submodules: they travel as `android/patches/stratagus.patch` and `android/patches/wargus.patch`.
- Before every commit, regenerate the patches:
  ```
  git -C game/wargus diff --ignore-submodules > android/patches/wargus.patch
  git -C engine/stratagus diff --ignore-submodules > android/patches/stratagus.patch
  ```
  Then commit the patch files (plus README, `android/`, docs). `git status` showing ` m engine/stratagus` and ` m game/wargus` is normal.
- Android app: `android/` (Java in `android/app/src/main/java/com/vaclav/wargusport/`: `SetupActivity` unpacks bundled data, `GameActivity` is the SDL game).

## Editing game scripts (Lua)

The menus are Lua in `game/wargus/scripts/` (main ones: `guichan.lua`, `menus/*.lua`). After editing a script:

1. Keep Windows line endings: `perl -pi -e 's/\r?\n/\r\n/' <file>`
2. Syntax check: `D:/WarcraftAI-work/build/host-tolua/Release/lua51.exe -e "assert(loadfile('<file>'))"`
3. Copy it to `D:/WarcraftAI-work/data.Wargus/scripts/<same path>`.
4. Push it to the device's `/sdcard/Android/data/com.vaclav.wargusport/files/data.Wargus/scripts/<same path>`.
5. **Force-stop and relaunch the game**: scripts load at startup, so a running game keeps the old ones.

Script-only changes need no rebuild. Engine (C++) or Java changes need a new APK.

## Building

Run from Git Bash, using the `D:\w` junction (the real path is too long for the build):

```
export JAVA_HOME="D:/Android/AndroidStudio/jbr" ANDROID_HOME="D:/Android/Sdk" GRADLE_USER_HOME="D:/Android/gradle-home"
cmd //c "D:\\w\\android\\gradlew.bat -p D:\\w\\android --project-cache-dir D:/WarcraftAI-work/gradle-project-cache assembleDebug -q"
```

- Output: `D:\WarcraftAI-work\build\gradle\app\outputs\apk\debug\app-debug.apk`. Copy phone builds to `D:\w\dist\wardroid-1.2-debug-arm.apk` (git-ignored).
- Emulator build: add `-Pwarcraftai.abis=x86_64`.
- Offline (USB) build with the game data inside: add `-Pwarcraftai.bundleData=D:/WarcraftAI-work/data.Wargus`, then copy the APK into `D:\WarcraftAI-work\offline\WarDroid-USB\` (next to `Instructions.txt`), named by how it plays music: the current one, `WarDroid-ogg.apk`, predates the switch to MIDI; a new MIDI one would be `WarDroid-midi.apk`. Check its `assets/data.zip` has the current scripts and no `install.exe`.

## Testing on the emulator

See `CLAUDE.local.md` for which emulator to use. Tips that save time:

- Launch with `adb shell am start -n com.vaclav.wargusport/.SetupActivity` after `am force-stop`. Don't use `monkey` (its random event taps the menu), and don't relaunch while the game runs (it stacks a second copy).
- The title screen waits for a tap; then the main menu appears. Wait for each screen before tapping the next, or taps land on the wrong screen.
- Screenshots: `adb exec-out screencap -p > file.png` from Git Bash (PowerShell's `>` corrupts the PNG).
- On a 2960x1440 screen the game is about 1000 game pixels wide: screen pixels are about 2.96 times game pixels.
- Don't leave test saves or test servers behind; delete them after checking.

## The menu style (keep new screens consistent)

All redone menus share helpers in `game/wargus/scripts/guichan.lua`:

- `BigMenuGrid()`: the main screen's grid below the Warcraft logo: up to 2 columns of 4 big buttons, equal gaps, text half the button height. `AddBigButtonGrid(menu, {{caption, hotkey, callback}, ...})` lays out a whole button menu; `AddBigGridButton` places one.
- `AddBigMenuTitle(menu, text)`: the title at the top right, beside the logo, never over it.
- `menu:addBigButton(...)`, `ScaledLargeFont(size)`, `LargeFont130()` (the large font at 130%).
- Lists: `BigListRowHeight` (28), `menu:addBigBrowser(...)`, `SetBigListFont(...)`, `BigListPopup`, `BigPopupRows`/`BigPopupSize`, `BigGameMenu` (in-game pop ups), `StretchedImage`.
- Text on the background picture gets a dark see-through panel behind it: a `Container` with `Color(0, 0, 0, 160)`; put the labels inside it so long text is cut off at its edge. A gold frame (`Color(230, 180, 40)`, 2 px) marks something special.
- Keep text and controls clear of the Warcraft logo at the top left (it ends at about 31% of the screen height).
- A dropdown folds back to its font's height after a pick, so give it a font exactly as tall as the box.
- Previous Menu / Cancel go back exactly one screen.
- Engine change: list rows grow with their font (`ImageListBox` in `engine/stratagus/src/ui/widgets.cpp`); lists with the normal font look as before.

The on-screen keyboard (`AddScreenKeyboard` in `menus/save.lua`) is shared by the Save menu and the Multiplayer screen; the phone's own keyboard is turned off.

## Where things stand

Redone for touch: main screen; Single Player and its Standard Game, Campaign chooser, mission list and Load Game; Options list; Multiplayer screen, Create Game, network lobby (slots 1-8 only) and Join Local Game; in-game Game Menu, Save and Load.

Still in the old style or open:
- The phone's Back button doesn't close every menu (it should go back one screen everywhere).
- Add server / Edit server pop ups (small, no on-screen keyboard).
- Options dialogs: Speeds, Sound, Preferences, Video, Language; the in-game Options.
- Replay Game, Go Online and its lobby, Help, Objectives, End Scenario, the Single Player game setup screen.
- Map Editor menus: deliberately left alone.
- Open question: the score and idle-worker counters at the top right during a game (keep, label or remove).
