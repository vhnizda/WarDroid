# Developer notes

Notes from the main development setup, where the project lives in `D:\Projects\wardroid` and everything heavy lives in `D:\WarcraftAI-work`. The README has the plain build guide.

## Layout

| Path | Contents |
|---|---|
| `engine/stratagus` | Stratagus submodule |
| `game/wargus` | Wargus submodule |
| `android` | Gradle project for the Android app |
| `android/app/src/main/cpp` | Native build that wraps the engine into `libmain.so` |
| `android/patches` | Changes to upstream code needed for Android |

The project lives in `D:\Projects\wardroid`. Build output and game data stay outside it:

| Path | Contents |
|---|---|
| `D:\WarcraftAI-work\build` | Build output |
| `D:\WarcraftAI-work\data` | Extracted game data, never committed |
| `D:\Android` | Android Studio, SDK, and `gradle-home` (Gradle caches shared by all Android projects) |

## Android build

### One-time setup

1. Create the junction `D:\w`, which points at this folder. The real path is long enough to push SDL's header copy step past the Windows command line limit.

   ```powershell
   New-Item -ItemType Junction -Path D:\w -Target D:\Projects\wardroid
   ```

2. Apply the patches. Repeat this after updating submodules.

   ```powershell
   git -C engine/stratagus apply "$PWD\android\patches\stratagus.patch"
   git -C engine/stratagus/third-party apply "$PWD\android\patches\stratagus-third-party.patch"
   git -C game/wargus apply "$PWD\android\patches\wargus.patch"
   ```

3. Build the Windows tolua++, which generates the engine's Lua bindings during the Android build. This needs Visual Studio Build Tools 2022 with the C++ workload.

   ```powershell
   cmake -S D:/w/engine/stratagus/third-party/lua-5.1.5 -B D:/WarcraftAI-work/build/host-tolua -G "Visual Studio 17 2022" -A x64
   cmake --build D:/WarcraftAI-work/build/host-tolua --config Release --target toluapp
   ```

### Building the APK

```powershell
$env:JAVA_HOME = 'D:\Android\AndroidStudio\jbr'
$env:ANDROID_HOME = 'D:\Android\Sdk'
$env:GRADLE_USER_HOME = 'D:\Android\gradle-home'
D:\w\android\gradlew.bat -p D:\w\android --project-cache-dir D:/WarcraftAI-work/gradle-project-cache assembleDebug
```

The APK lands in `D:\WarcraftAI-work\build\gradle\app\outputs\apk\debug`. Paths are set in `android/gradle.properties`.

### What the normal APK contains

The normal APK has no Blizzard files, so it can be published. It carries:

- `assets/wargus.zip`: Wargus's own `campaigns`, `maps`, `shaders` and `scripts`, plus `contrib` as `graphics/ui` and the FreePats instruments as `timidity` (see [music.md](music.md)), packed by the `packWargusFiles` Gradle task.
- `lib/<abi>/libwartool.so`: Wargus's extractor, built for Android by `android/app/src/main/cpp/CMakeLists.txt` with StormLib and the engine's zlib, libpng and bzip2. It is a program, not a library: Android only unpacks files named `lib*.so`, so it carries that name, and `useLegacyPackaging` makes sure it lands on the phone where it can run. Audio CD ripping is replaced by a stub (`rip_music_android.cpp`).

On first launch `SetupActivity` asks for the Warcraft II folder with the system folder picker, copies it to `files/cd-import` (skipping `DIRECTX6`, `ISP`, `MANUAL` and `UPDATES`), unpacks `wargus.zip` into a new data folder, runs the extractor over it, drops the extractor's copy of `install.exe` (or `install.mpq`), and swaps the folder into place as `data.Wargus`. The extractor's output goes to `files/extract-log.txt`. A Battle.net CD takes under a minute on the emulator and gives about 315 MB.

The Battle.net Edition sold on the Blizzard Shop installs as a folder with `INSTALL.MPQ` (491 MB) instead of the CD's `install.exe`, plus launcher files the extractor ignores. The extractor reads only `INSTALL.MPQ` and `SUPPORT/TOMES`, and builds exactly the same 2,024 files as the CD. On Android the extractor no longer copies the archive (`install.exe`, `install.mpq` or the DOS `.war` files) into the data folder, as it does on a PC: it reads it from the app's temporary copy, which is deleted afterwards (`copyArchive` in `wartool.cpp`). So before copying, the app checks for room for the copied folder plus 450 MB for the game data and 50 MB to spare: about 1.1 GB for the shop version.

The menu's demo game, which starts after a few idle minutes, keeps only its latest replay log, as `demo_of_stratagus.log`; older demo logs are deleted (`replay.cpp`). Logs of real games are kept as before.

After each install or update (`.wardroid-wargus` holds the stamp), it lays `wargus.zip` over the existing `data.Wargus` again. Wargus's files and the extracted ones never share a name, so the extracted data stays. This also replaces scripts pushed with adb, so push changed scripts after the first launch of a new build.

The extractor needed one engine fix: `parentdir()` in `gameheaders/stratagus-gameutils.h` relied on `dirname()` changing its argument in place, which Android's `dirname()` doesn't do.

### Offline APK (game data included)

For a phone with no computer or internet, add `-Pwarcraftai.bundleData=D:/WarcraftAI-work/data.Wargus` to the build command. The data is zipped into the APK, without the original `install.exe`. On the first launch after each install or update, `SetupActivity` unpacks it into the game's data folder with a progress bar, then starts the game. A normal build has no data and goes straight to the game.

The result is about 375 MB and contains Blizzard's files. Keep it in `D:\WarcraftAI-work\offline`, never in `dist` or anywhere else in this public repo. The next normal build removes the data again.

| Setting | Value |
|---|---|
| ABIs | `arm64-v8a` (64-bit ARM only) |
| Minimum Android | 6.0 (API 23) |
| Target API | 33, because SDL 2.0.22 breaks on Android 14 rules at 34 and above |
| NDK | 28.2.13676358 |
| CMake | 3.31.6 from the SDK |
| Gradle and AGP | 9.9.0 and 9.5.1 |

### Game data

Build the extractor once. Building `bzip2` first is needed because Wargus doesn't make `wartool` wait for it.

```powershell
cmake -S D:/w/game/wargus -B D:/WarcraftAI-work/build/host-wargus -G "Visual Studio 17 2022" -A x64 -DENABLE_VENDORED_LIBS=ON -DSTRATAGUS=D:/w/engine/stratagus/none.exe -DSTRATAGUS_INCLUDE_DIR=D:/w/engine/stratagus/gameheaders
cmake --build D:/WarcraftAI-work/build/host-wargus --config Release --target bzip2
cmake --build D:/WarcraftAI-work/build/host-wargus --config Release --target wartool
```

To build `data.Wargus`, follow the order Wargus's own launcher uses:

1. Copy these folders from `game/wargus` into an empty `D:\WarcraftAI-work\data.Wargus`: `campaigns`, `contrib` (into `graphics/ui`), `maps`, `shaders` and `scripts`.
2. Run the extractor over it, so extracted files replace any copied ones with the same name. `D:\WarcraftAI-work\data` holds the CD copy.

   ```powershell
   D:\WarcraftAI-work\build\host-wargus\Release\wartool.exe D:\WarcraftAI-work\data D:\WarcraftAI-work\data.Wargus
   ```

3. Copy `contrib/red_cross.png` to `graphics/missiles` and `contrib/cross.png` to `graphics/ui/cursors`, matching Wargus's install layout.


### LAN multiplayer

Both devices need the same APK and the same `data.Wargus`, since the join menu lives in `scripts/menus/network.lua`.

The host creates a game as usual. While its game menu is open it answers search probes on UDP port 6661, and the game itself runs on UDP 6660. A joiner opens Join Game and taps **Search LAN**, which probes every address in its Wi-Fi subnet. If exactly one host answers, it joins straight away. If several answer, they appear in the server list to pick from. The engine's own mDNS discovery still runs too, for networks that pass multicast.

Some routers, especially guest networks, stop devices talking to each other, and then nothing is found. An emulator behind NAT, such as MuMu in its default network mode, can join a phone's game but can't be found by one.

## Upstream

The submodules point at the upstream Wargus and Stratagus repos, which WarDroid is built from. To fork, create the forks on GitHub, then add them as a remote in each submodule and update `.gitmodules`.

