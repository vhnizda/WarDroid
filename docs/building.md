# Building WarDroid from source

Most players don't need this: the [README](../README.md#install) explains how to install the ready-made APK. These steps are for building the app yourself, for example to change it.

## The easy way: let Claude Code do it

If you have [Claude Code](https://claude.com/claude-code) on your PC, you can skip the steps below. Open Claude Code in an empty folder and ask it something like:

> Build WarDroid from https://github.com/vhnizda/WarDroid and install it on my Android phone, following docs/building.md. My Warcraft II files are in C:\GOG Games\Warcraft II.

Claude Code will install the tools, build the game, extract the game data and put it all on your phone. A few things are still up to you:

- **Your own game files:** you need your own copy of Warcraft II, because Claude can't provide them.
- **USB debugging:** turn it on and plug in your phone, as in step 5 below, then accept the prompt that appears on the phone.
- **Approvals:** Claude Code asks before it downloads or installs anything, so expect to approve a few steps.

## The manual way

You'll need a Windows 10 or 11 PC, a USB cable, and your own copy of Warcraft II (the Battle.net Edition from GOG works). Your phone needs Android 6.0 or newer. Android Studio is not needed.

### 1. Install the tools (one time)

- **[Git](https://git-scm.com/download/win).**
- **A Java JDK, version 17 or newer:** for example [Eclipse Temurin](https://adoptium.net).
- **[Android command-line tools](https://developer.android.com/studio#command-line-tools-only):** unzip them to `C:\Android\cmdline-tools\latest`, then run:
  ```
  C:\Android\cmdline-tools\latest\bin\sdkmanager.bat --sdk_root=C:\Android "platform-tools" "platforms;android-37" "ndk;28.2.13676358" "cmake;3.31.6"
  ```
- **[Visual Studio Build Tools 2022](https://visualstudio.microsoft.com/downloads/#build-tools-for-visual-studio-2022):** tick **Desktop development with C++**. This builds two small PC helpers: one used during the build, and the tool that extracts the game data.

### 2. Get the code

```
git clone --recursive https://github.com/vhnizda/WarDroid.git C:\WarDroid
cd C:\WarDroid
git -C engine/stratagus apply ..\..\android\patches\stratagus.patch
git -C engine/stratagus/third-party apply ..\..\..\android\patches\stratagus-third-party.patch
git -C game/wargus apply ..\..\android\patches\wargus.patch
```

Keep the folder path short, like `C:\WarDroid`. Long paths break part of the Android build.

### 3. Build the helper and the app

```
cmake -S engine/stratagus/third-party/lua-5.1.5 -B build/host-tolua -G "Visual Studio 17 2022" -A x64
cmake --build build/host-tolua --config Release --target toluapp
```

Open `android\gradle.properties` and point the three paths at your folder:
```
warcraftai.workDir=C:/WarDroid
warcraftai.engineDir=C:/WarDroid/engine/stratagus
warcraftai.hostToluapp=C:/WarDroid/build/host-tolua/Release/toluapp.exe
```

Then build. The first build takes a while.
```
set ANDROID_HOME=C:\Android
android\gradlew.bat -p android assembleDebug
```

The app lands in `build\gradle\app\outputs\apk\debug\app-debug.apk`.

### 4. Extract the game data (optional)

The app can do this itself: skip this step, install the app as in step 5 without the `adb push` line, then open WarDroid and pick your Warcraft II folder as described in the [README](../README.md#install). The steps below do it on the PC instead.

Build the extractor:
```
cmake -S game/wargus -B build/host-wargus -G "Visual Studio 17 2022" -A x64 -DENABLE_VENDORED_LIBS=ON -DSTRATAGUS=engine/stratagus/none.exe -DSTRATAGUS_INCLUDE_DIR=engine/stratagus/gameheaders
cmake --build build/host-wargus --config Release --target bzip2
cmake --build build/host-wargus --config Release --target wartool
```

1. Make an empty folder `C:\WarDroid\data.Wargus`, and copy these folders from `game\wargus` into it: `campaigns`, `maps`, `shaders`, `scripts`, and `contrib` (copied as `graphics\ui`).
2. Run the extractor, replacing the first path with your Warcraft II folder:
   ```
   build\host-wargus\Release\wartool.exe "C:\GOG Games\Warcraft II" C:\WarDroid\data.Wargus
   ```
3. Copy `contrib\red_cross.png` to `data.Wargus\graphics\missiles`, and `contrib\cross.png` to `data.Wargus\graphics\ui\cursors`.

### 5. Install on your phone

1. On the phone, turn on **Developer options** (tap **Build number** 7 times in **Settings → About phone**), then turn on **USB debugging**.
2. Plug in the phone, accept the prompt on it, and run:
   ```
   set PATH=%PATH%;C:\Android\platform-tools
   adb install build\gradle\app\outputs\apk\debug\app-debug.apk
   adb push C:\WarDroid\data.Wargus /sdcard/Android/data/com.vaclav.wargusport/files/
   ```
3. Open **WarDroid** on your phone.

**Optional:** the original music is MIDI. For better-sounding music, see [music.md](music.md). More technical notes are in [developer-notes.md](developer-notes.md).
