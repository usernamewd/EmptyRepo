/**
 * i_sound.c — Android stub
 *
 * Replaces the SDL_mixer-based i_sound.c with no-ops.
 * Sound is silenced on Android; future work could wire up AudioTrack.
 *
 * All function signatures must match i_sound.h exactly.
 */

#include "i_sound.h"
#include "doomtype.h"

#include <stdio.h>
#include <stdlib.h>
#include <string.h>

// Variables declared extern in i_sound.h
int  snd_sfxdevice       = 0;
int  snd_musicdevice     = 0;
int  snd_samplerate      = 22050;
int  snd_cachesize       = 64 * 1024 * 1024;
int  snd_maxslicetime_ms = 28;
char *snd_musiccmd       = (char *)"";
char *timidity_cfg_path  = (char *)"";
int  opl_io_port         = 0x388;

// ------------------------------------------------------------------
// Sound effects
// ------------------------------------------------------------------

void I_InitSound(boolean use_sfx_prefix)
{
    (void)use_sfx_prefix;
}

void I_ShutdownSound(void) {}

int I_GetSfxLumpNum(sfxinfo_t *sfxinfo)
{
    (void)sfxinfo;
    return -1;
}

void I_UpdateSound(void) {}

void I_UpdateSoundParams(int channel, int vol, int sep)
{
    (void)channel; (void)vol; (void)sep;
}

int I_StartSound(sfxinfo_t *sfxinfo, int channel, int vol, int sep)
{
    (void)sfxinfo; (void)channel; (void)vol; (void)sep;
    return -1;
}

void I_StopSound(int channel)
{
    (void)channel;
}

boolean I_SoundIsPlaying(int channel)
{
    (void)channel;
    return false;
}

void I_PrecacheSounds(sfxinfo_t *sounds, int num_sounds)
{
    (void)sounds; (void)num_sounds;
}

// ------------------------------------------------------------------
// Music
// ------------------------------------------------------------------

void I_InitMusic(void) {}

void I_ShutdownMusic(void) {}

void I_SetMusicVolume(int volume)
{
    (void)volume;
}

void I_PauseSong(void) {}

void I_ResumeSong(void) {}

void *I_RegisterSong(void *data, int len)
{
    (void)data; (void)len;
    return NULL;
}

void I_UnRegisterSong(void *handle)
{
    (void)handle;
}

void I_PlaySong(void *handle, boolean looping)
{
    (void)handle; (void)looping;
}

void I_StopSong(void) {}

boolean I_MusicIsPlaying(void)
{
    return false;
}

// ------------------------------------------------------------------
// Misc
// ------------------------------------------------------------------

void I_BindSoundVariables(void) {}

// Note: I_InitTimidityConfig is defined in dummy.c when FEATURE_SOUND
// is not set (which is always the case on Android).
