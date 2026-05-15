/**
 * doomgeneric_android.c
 *
 * Android platform implementation of the doomgeneric interface.
 * Renders via an ANativeWindow (SurfaceView) passed from Java/Kotlin.
 *
 * Based on the doomgeneric interface by ozkl (GPL-2.0).
 */

#include "doomgeneric/doomgeneric.h"

#include <android/log.h>
#include <android/native_window.h>
#include <android/native_window_jni.h>

#include <pthread.h>
#include <stdint.h>
#include <stdlib.h>
#include <string.h>
#include <time.h>
#include <unistd.h>

#define LOG_TAG "DoomAndroid"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO,  LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

// ------------------------------------------------------------------
// Shared render surface (written by Java UI thread, read by DOOM thread)
// ------------------------------------------------------------------
static ANativeWindow   *s_window = NULL;
static pthread_mutex_t  s_window_mutex = PTHREAD_MUTEX_INITIALIZER;

// ------------------------------------------------------------------
// Key event ring buffer (written by UI thread, read by DOOM thread)
// ------------------------------------------------------------------
#define KEY_QUEUE_SIZE 64

typedef struct {
    int           pressed;
    unsigned char doomKey;
} KeyEvent;

static KeyEvent        s_key_queue[KEY_QUEUE_SIZE];
static volatile int    s_key_head = 0;
static volatile int    s_key_tail = 0;
static pthread_mutex_t s_key_mutex = PTHREAD_MUTEX_INITIALIZER;

// Start timestamp
static struct timespec s_start_time;

// ------------------------------------------------------------------
// Surface management — called from JNI
// ------------------------------------------------------------------
void android_set_surface(ANativeWindow *window)
{
    pthread_mutex_lock(&s_window_mutex);
    if (s_window) {
        ANativeWindow_release(s_window);
    }
    s_window = window;
    pthread_mutex_unlock(&s_window_mutex);
}

// ------------------------------------------------------------------
// Key injection — called from JNI
// ------------------------------------------------------------------
void android_push_key(int pressed, unsigned char doomKey)
{
    pthread_mutex_lock(&s_key_mutex);
    int next = (s_key_tail + 1) % KEY_QUEUE_SIZE;
    if (next != s_key_head) {
        s_key_queue[s_key_tail].pressed = pressed;
        s_key_queue[s_key_tail].doomKey = doomKey;
        s_key_tail = next;
    }
    pthread_mutex_unlock(&s_key_mutex);
}

// ==================================================================
// doomgeneric platform interface
// ==================================================================

void DG_Init(void)
{
    clock_gettime(CLOCK_MONOTONIC, &s_start_time);
    LOGI("DG_Init complete — DOOM engine ready (%dx%d)",
         DOOMGENERIC_RESX, DOOMGENERIC_RESY);
}

void DG_DrawFrame(void)
{
    if (!DG_ScreenBuffer) return;

    pthread_mutex_lock(&s_window_mutex);
    ANativeWindow *win = s_window;
    if (!win) {
        pthread_mutex_unlock(&s_window_mutex);
        return;
    }

    // Request a 320×200 RGBX buffer from the surface
    ANativeWindow_setBuffersGeometry(win,
                                     DOOMGENERIC_RESX, DOOMGENERIC_RESY,
                                     WINDOW_FORMAT_RGBX_8888);

    ANativeWindow_Buffer buf;
    if (ANativeWindow_lock(win, &buf, NULL) != 0) {
        pthread_mutex_unlock(&s_window_mutex);
        return;
    }

    // Copy pixels — DG_ScreenBuffer is XRGB 32-bit (pixel_t = uint32_t)
    const pixel_t *src = DG_ScreenBuffer;
    uint8_t       *dst = (uint8_t *)buf.bits;
    const int      stride_bytes = buf.stride * 4;

    for (int y = 0; y < DOOMGENERIC_RESY && y < buf.height; y++) {
        uint32_t       *row  = (uint32_t *)(dst + y * stride_bytes);
        const pixel_t  *srow = src + y * DOOMGENERIC_RESX;
        int cols = DOOMGENERIC_RESX < buf.width ? DOOMGENERIC_RESX : buf.width;
        for (int x = 0; x < cols; x++) {
            row[x] = (uint32_t)srow[x];
        }
    }

    ANativeWindow_unlockAndPost(win);
    pthread_mutex_unlock(&s_window_mutex);
}

void DG_SleepMs(uint32_t ms)
{
    usleep((useconds_t)(ms * 1000));
}

uint32_t DG_GetTicksMs(void)
{
    struct timespec now;
    clock_gettime(CLOCK_MONOTONIC, &now);
    long sec_diff  = now.tv_sec  - s_start_time.tv_sec;
    long nsec_diff = now.tv_nsec - s_start_time.tv_nsec;
    if (nsec_diff < 0) {
        sec_diff--;
        nsec_diff += 1000000000L;
    }
    return (uint32_t)(sec_diff * 1000 + nsec_diff / 1000000);
}

int DG_GetKey(int *pressed, unsigned char *doomKey)
{
    pthread_mutex_lock(&s_key_mutex);
    if (s_key_head == s_key_tail) {
        pthread_mutex_unlock(&s_key_mutex);
        return 0;
    }
    *pressed  = s_key_queue[s_key_head].pressed;
    *doomKey  = s_key_queue[s_key_head].doomKey;
    s_key_head = (s_key_head + 1) % KEY_QUEUE_SIZE;
    pthread_mutex_unlock(&s_key_mutex);
    return 1;
}

void DG_SetWindowTitle(const char *title)
{
    LOGI("Window title: %s", title ? title : "(null)");
}

// Sound/music stubs live entirely in doomgeneric/doom/i_sound.c —
// no definitions here to avoid duplicate symbol linker errors.
