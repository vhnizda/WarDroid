# Music

Warcraft II's music is MIDI. WarDroid plays it the way Wargus does: the game's own MIDI files, extracted from the player's copy, played on the phone by TiMidity (built into the engine's SDL_mixer) with the free **FreePats** instrument set. Nothing is converted or rendered on a PC, and no music is shipped with the app.

## FreePats

The app carries FreePats 2006 unchanged (GPL v2 or later; see its `COPYING`). It is the set Wargus's own build downloads, and `crude.cfg` is the instrument map Wargus uses. The packing step puts the whole set into `wargus.zip` under `timidity/`, with `crude.cfg` also copied as `timidity.cfg`, because the engine reads `data.Wargus/timidity/timidity.cfg`.

Wargus's download address (`freepats.zenvoid.org/freepats-20060219.tar.xz`) no longer works. The same set is in Debian's archive, which records its checksum:

```
http://deb.debian.org/debian/pool/main/f/freepats/freepats_20060219.orig.tar.gz
SHA-256 70bf8ca084df3903d6c9de43fe20539fc0a553d95cfba4d525da3fe66fda5f10
```

It holds `upstream/freepats-20060219.tar.bz2`; unpack that and put its `freepats` folder at `D:\WarcraftAI-work\freepats` (or pass `-Pwarcraftai.freepats=<folder>` to Gradle). The build stops with a message if the folder is missing.

## Older setups

Earlier WarDroid builds played music rendered to Ogg files on a PC, or used a trimmed GeneralUser GS instrument set with the vibrato removed. That work is kept on the `midi-converted-to-ogg` branch. When a phone with such a setup installs this version, the app removes the old instruments and Ogg files and switches the game back to the MIDI files.
