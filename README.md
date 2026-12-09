# WarDroid

> **You need your own copy of Warcraft II to play.** Blizzard still sells it: **[Buy Warcraft II: Battle.net Edition](https://us.shop.battle.net/en-us/product/warcraft-2-battle-net-edition)** on the Blizzard Shop. Then [install WarDroid](#install) and point it at your game files.

## Thanks

WarDroid stands on the work of the **[Wargus](https://wargus.github.io)** team ([source](https://github.com/Wargus/wargus)) and the **[Stratagus](https://github.com/Wargus/stratagus)** engine. Together they rebuilt Warcraft II: Tides of Darkness as open source. Thank you to everyone who has contributed to them over the years.

Like them, WarDroid is licensed under GPL-2.0. This repo contains no Blizzard game data; you need your own copy of Warcraft II.

## About

WarDroid is a port of Warcraft II to Android phones and tablets. It tries to reimagine the game as if it had been built for touch from the start. Most menus still use the original layout, stretched to fill a widescreen phone. So far the focus has been the battlefield: commanding units, building and moving around the map with your fingers.

An external mouse and keyboard still work as on PC.

**How it's made:** WarDroid is developed with heavy use of [Claude Code](https://claude.com/claude-code), Anthropic's AI coding assistant. I come up with the ideas, decide how the game should feel and test it on real phones. Claude Code does most of the heavy lifting: it writes the code, builds the app and tests each change on an Android emulator.

![WarDroid on a phone: a selected peon with its health bar, the shield joystick, the idle worker button, group buttons 1 to 4 and the X](docs/images/gameplay.webp)

## All features developed so far

**Commanding units**
- **Smart taps:** tap a unit to select it. Tap the ground to move there, or tap an enemy to attack it.
- **Worker taps:** with workers selected, tap a gold mine or trees to start harvesting, or tap a damaged building to repair it.
- **Double-tap:** double-tap a unit to select all your units of that type within 10 tiles.
- **Selection box:** drag a finger across the map to draw a box and select every unit inside it. A slightly wobbly tap stays a tap.
- **Health and mana bars:** selected units show a health bar that turns from green to yellow, orange and red, and casters also show a blue mana bar.
- **Range circles:** hold a finger on a unit to see its attack and sight range.

**Moving around the map**
- **Shield joystick:** a wooden shield lets you move around the map with your left thumb while your right hand gives commands.
- **Second finger:** while you hold the joystick, tap with another finger to give orders.
- **Pinch zoom:** pinch with two fingers to zoom. The minimap's view box follows the zoom, and you can't zoom out past the map's width or height.
- **Joystick dead zone:** the area around the joystick ignores touches, so a thumb near it can't select or order anything by accident.

**Groups and workers**
- **Group buttons 1–4:** hold one to save your selection, units or a building; it turns blue. Tap it to reselect that group without moving the view; tap it twice quickly to also jump to it. A gold frame shows which group is selected, so you can give it orders even when it's off screen.
- **Idle worker button:** a yellow "!" button appears when peasants, peons or oil tankers stand idle. Tap it to jump to one, and keep tapping to cycle through them all.
- **X button:** a big X deselects. It first backs out of building placement, the build menu or picking a target.

**Building**
- **Hold to place:** hold your finger on the map and the building appears just above it, green where it fits and red where it doesn't. It's built where you let go.
- **Scrolling while placing:** drag to the edge of the screen to scroll, or use the joystick with your other thumb.
- **Drag to cancel:** drag the building onto the X to cancel it; the X lights up with a gold frame while you hold a building.

**Screen and menus**
- **Widescreen:** the whole game fills a widescreen phone with no black bars.
- **Bigger controls:** a double-height Menu button and larger resource numbers at the top.
- **Back button:** your phone's Back button opens the game menu, and backs out of menus.
- **Loading a save:** the view centres on your base, not the map's corner.
- **Game keyboard:** your phone's own keyboard is turned off, so it never pops up over the game. Instead, the Save menu and the Multiplayer screen have their own keyboard in the game's style, with big keys for letters, numbers, `_` and Del. On the Multiplayer screen it types into whichever box you tapped, Nickname or Password.

**Multiplayer**
- **LAN games:** phones on the same Wi-Fi find each other's games with "Search LAN".

## Install

You need your own copy of Warcraft II: the **Battle.net Edition** from the [Blizzard Shop](https://us.shop.battle.net/en-us/product/warcraft-2-battle-net-edition), the **Battle.net Edition CD**, the original **DOS CD**, or the **GOG** version. The app contains no Blizzard files; it builds its game data from yours. Check the [system requirements](#system-requirements) first, especially the free space.

Tested with the Battle.net Edition from the Blizzard Shop and the Battle.net Edition CD. The DOS CD and GOG versions should work too (the extractor supports them), but they are untested so far.

### 1. Install the app

On your phone, download **[WarDroid.apk](https://github.com/vhnizda/WarDroid/releases/latest/download/WarDroid.apk)** and open it. Android asks whether your browser (or file manager) may install apps: allow it, then tap **Install**.

### 2. Copy your Warcraft II files to the phone

Everything goes into one folder on the phone: **`Download\Warcraft II`**. Copy all the files, exactly as they are: don't pick files, rename them or unzip anything.

1. On the phone, open the **Files** app (or **My Files**) and create a new folder named `Warcraft II` inside **Download**.
2. Plug the phone into your PC with a USB cable. On the phone, choose **File transfer** when asked. On the PC, the phone appears in File Explorer; open its **Download\Warcraft II** folder.
3. Copy your game files into it:
   - **Blizzard Shop:** install the game with the Battle.net app. In the app, click the gear next to **Play** and choose **Show in Explorer**. That opens the game's folder (usually `C:\Program Files (x86)\Warcraft II`). Select everything in it (**Ctrl+A**) and copy it into the phone's `Download\Warcraft II`. About 580 MB.
   - **Battle.net Edition CD:** open the CD in File Explorer, select everything on it (**Ctrl+A**) and copy it into the phone's `Download\Warcraft II`. About 570 MB.
   - **GOG:** open the folder Warcraft II is installed in (usually `C:\GOG Games\Warcraft II`), select everything and copy it the same way.
   - **DOS CD:** copy everything on the CD the same way.
4. Wait until Windows says the copy is complete before unplugging the phone.

To check: the phone's `Download\Warcraft II` should now contain the game's files directly: `INSTALL.MPQ` (Blizzard Shop) or `INSTALL.EXE` (CD and GOG), or a `DATA` folder (DOS CD), not just another folder.

### 3. Let WarDroid build its game data

Open **WarDroid** and tap **Choose Warcraft II folder**. Open **Download**, tap the **Warcraft II** folder, tap **Use this folder**, then **Allow**. (Android doesn't let apps use the Download folder itself, which is why the files go in a folder inside it.)

WarDroid copies the files in, builds its game data with the [Wargus](https://wargus.github.io) extractor, and starts the game. This takes a few minutes and happens only once. If you picked the wrong folder or there isn't enough space, WarDroid says so and nothing is changed: fix it and tap the button again.

Afterwards you can delete `Download\Warcraft II` to free about 580 MB, or keep it: you'll need it again only if you uninstall WarDroid or clear its data.

**Updating:** download the new WarDroid.apk and install it over the old one. Your game data and saves stay.

**Music:** the game's original MIDI music plays on the phone, using the free [FreePats](https://freepats.zenvoid.org) instruments, as in Wargus. See [docs/music.md](docs/music.md).

## Build it yourself

To build the app from source, see [docs/building.md](docs/building.md). More technical notes are in [docs/developer-notes.md](docs/developer-notes.md).

## System requirements

| | |
|---|---|
| **Game** | Your own Warcraft II: Battle.net Edition (Blizzard Shop or CD), the original DOS CD, or the GOG version |
| **Android** | 6.0 or newer |
| **Processor** | ARM, 32-bit or 64-bit (nearly every Android phone and tablet) |
| **Screen** | Phone or tablet, played in landscape |
| **Controls** | Touch. A mouse and keyboard also work. |
| **App** | About 45 MB to download, about 65 MB installed |
| **Free space to set up** | About 1.1 GB, plus the about 580 MB of game files you copy to the phone: about 1.8 GB in all |
| **Space after setup** | About 400 MB (the app and its game data), once you delete the copied game files |
| **Internet** | Only to download the app. Multiplayer games run over local Wi-Fi. |
| **Tested on** | Samsung Galaxy S9, a Huawei Mate phone, and an Android 12 emulator |
