/**
 * doom_jni.c
 *
 * JNI bridge between the Kotlin/Java Android layer and the
 * native DOOM engine built on doomgeneric.
 */

#include <jni.h>
#include <android/native_window_jni.h>
#include <android/log.h>

#include <pthread.h>
#include <stdlib.h>
#include <string.h>

#include "doomgeneric/doomgeneric.h"

#define LOG_TAG "DoomJNI"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO,  LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

// Forward declarations from doomgeneric_android.c
void android_set_surface(ANativeWindow *window);
void android_push_key(int pressed, unsigned char doomKey);

// ------------------------------------------------------------------
// DOOM key codes (from doomkeys.h in the engine)
// Exposed here so we can translate touch button IDs.
// ------------------------------------------------------------------
// Key codes — must match doomkeys.h exactly
#define KEY_RIGHTARROW  0xae
#define KEY_LEFTARROW   0xac
#define KEY_UPARROW     0xad
#define KEY_DOWNARROW   0xaf
#define KEY_STRAFE_L    0xa0
#define KEY_STRAFE_R    0xa1
#define KEY_USE         0xa2   // use/open doors
#define KEY_FIRE        0xa3   // fire weapon
#define KEY_ESCAPE      27
#define KEY_ENTER       13
#define KEY_TAB         9
#define KEY_RSHIFT      (0x80+0x36)  // run
#define KEY_RALT        0xb8         // strafe modifier
#define KEY_WEAPON_UP   ']'
#define KEY_WEAPON_DOWN '['

// ------------------------------------------------------------------
// Game thread state
// ------------------------------------------------------------------
static pthread_t  s_doom_thread;
static int        s_running = 0;
static char      *s_wad_path = NULL;

typedef struct {
    int    argc;
    char **argv;
} DoomArgs;

static void *doom_thread_func(void *arg)
{
    DoomArgs *dargs = (DoomArgs *)arg;
    LOGI("DOOM thread starting, WAD: %s", dargs->argv[dargs->argc - 1]);
    doomgeneric_Create(dargs->argc, dargs->argv);
    // doomgeneric_Create calls D_DoomMain which enters the main loop
    free(dargs);
    return NULL;
}

// ------------------------------------------------------------------
// JNI exports — package: com.doom.android, class: DoomEngine
// ------------------------------------------------------------------

JNIEXPORT void JNICALL
Java_com_doom_android_DoomEngine_nativeInit(JNIEnv *env, jclass clazz, jstring wadPath)
{
    if (s_running) return;

    const char *path = (*env)->GetStringUTFChars(env, wadPath, NULL);
    s_wad_path = strdup(path);
    (*env)->ReleaseStringUTFChars(env, wadPath, path);

    LOGI("nativeInit: WAD path = %s", s_wad_path);

    DoomArgs *dargs = (DoomArgs *)malloc(sizeof(DoomArgs));
    dargs->argc = 4;
    dargs->argv = (char **)malloc(dargs->argc * sizeof(char *));
    dargs->argv[0] = strdup("doom");
    dargs->argv[1] = strdup("-iwad");
    dargs->argv[2] = strdup(s_wad_path);
    dargs->argv[3] = strdup("-nomusic");   // no OPL on Android; optional

    s_running = 1;
    pthread_create(&s_doom_thread, NULL, doom_thread_func, dargs);
}

JNIEXPORT void JNICALL
Java_com_doom_android_DoomEngine_nativeSurfaceChanged(JNIEnv *env, jclass clazz, jobject surface)
{
    ANativeWindow *window = ANativeWindow_fromSurface(env, surface);
    android_set_surface(window);
    LOGI("Surface changed: %p", window);
}

JNIEXPORT void JNICALL
Java_com_doom_android_DoomEngine_nativeSurfaceDestroyed(JNIEnv *env, jclass clazz)
{
    android_set_surface(NULL);
    LOGI("Surface destroyed");
}

JNIEXPORT void JNICALL
Java_com_doom_android_DoomEngine_nativeKeyEvent(JNIEnv *env, jclass clazz,
                                                jint buttonId, jboolean pressed)
{
    (void)env; (void)clazz;

    unsigned char doomKey = 0;

    switch (buttonId) {
        case 0:  doomKey = KEY_UPARROW;    break;  // Move forward
        case 1:  doomKey = KEY_DOWNARROW;  break;  // Move backward
        case 2:  doomKey = KEY_LEFTARROW;  break;  // Turn left
        case 3:  doomKey = KEY_RIGHTARROW; break;  // Turn right
        case 4:  doomKey = KEY_STRAFE_L;   break;  // Strafe left
        case 5:  doomKey = KEY_STRAFE_R;   break;  // Strafe right
        case 6:  doomKey = KEY_FIRE;       break;  // Fire
        case 7:  doomKey = KEY_USE;        break;  // Use / open
        case 8:  doomKey = KEY_RSHIFT;      break;  // Run
        case 9:  doomKey = KEY_RALT;        break;  // Strafe mode
        case 10: doomKey = KEY_WEAPON_UP;  break;  // Next weapon
        case 11: doomKey = KEY_WEAPON_DOWN;break;  // Prev weapon
        case 12: doomKey = KEY_ESCAPE;     break;  // Menu
        case 13: doomKey = KEY_ENTER;      break;  // Confirm
        case 14: doomKey = KEY_TAB;        break;  // Automap
        default: return;
    }

    android_push_key((int)pressed, doomKey);
}

JNIEXPORT void JNICALL
Java_com_doom_android_DoomEngine_nativeSetLookDelta(JNIEnv *env, jclass clazz,
                                                     jfloat dx, jfloat dy)
{
    (void)env; (void)clazz;
    // Translate swipe/joystick delta to turn keys
    static float accum_x = 0.0f;
    static float accum_y = 0.0f;

    accum_x += dx;
    accum_y += dy;

    const float threshold = 8.0f;

    // Horizontal → turn
    if (accum_x > threshold) {
        android_push_key(1, KEY_RIGHTARROW);
        android_push_key(0, KEY_RIGHTARROW);
        accum_x -= threshold;
    } else if (accum_x < -threshold) {
        android_push_key(1, KEY_LEFTARROW);
        android_push_key(0, KEY_LEFTARROW);
        accum_x += threshold;
    }

    // Vertical → move
    if (accum_y < -threshold) {
        android_push_key(1, KEY_UPARROW);
        android_push_key(0, KEY_UPARROW);
        accum_y += threshold;
    } else if (accum_y > threshold) {
        android_push_key(1, KEY_DOWNARROW);
        android_push_key(0, KEY_DOWNARROW);
        accum_y -= threshold;
    }
}

JNIEXPORT void JNICALL
Java_com_doom_android_DoomEngine_nativePause(JNIEnv *env, jclass clazz)
{
    (void)env; (void)clazz;
    android_push_key(1, KEY_ESCAPE);
    android_push_key(0, KEY_ESCAPE);
}
