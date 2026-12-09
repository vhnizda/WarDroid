// wartool on Android: a phone has no CD drive to rip the music tracks from,
// so this replaces Wargus's rip_music_unix.cpp. wartool only rips when asked
// to with -r, which SetupActivity never passes.
#include <stddef.h>
#include "rip_music.h"

int RipMusic(int, const char *, const char *)
{
	return 1;
}
