cmake_minimum_required(VERSION 3.22.1)
project("doom")

# ---------------------------------------------------------------
# Path shortcuts
# ---------------------------------------------------------------
set(ENGINE_DIR ${CMAKE_SOURCE_DIR}/doomgeneric/doom)
set(DG_DIR     ${CMAKE_SOURCE_DIR}/doomgeneric)

# ---------------------------------------------------------------
# Core DOOM engine sources (from doomgeneric)
# All platform-specific files (SDL, Allegro, net) have been
# replaced with Android stubs.
# ---------------------------------------------------------------
set(DOOM_SOURCES
    ${ENGINE_DIR}/am_map.c
    ${ENGINE_DIR}/d_event.c
    ${ENGINE_DIR}/d_items.c
    ${ENGINE_DIR}/d_iwad.c
    ${ENGINE_DIR}/d_loop.c
    ${ENGINE_DIR}/d_main.c
    ${ENGINE_DIR}/d_mode.c
    ${ENGINE_DIR}/d_net.c
    ${ENGINE_DIR}/doomdef.c
    ${ENGINE_DIR}/doomstat.c
    ${ENGINE_DIR}/dstrings.c
    ${ENGINE_DIR}/dummy.c
    ${ENGINE_DIR}/f_finale.c
    ${ENGINE_DIR}/f_wipe.c
    ${ENGINE_DIR}/g_game.c
    ${ENGINE_DIR}/gusconf.c
    ${ENGINE_DIR}/hu_lib.c
    ${ENGINE_DIR}/hu_stuff.c
    ${ENGINE_DIR}/i_cdmus.c
    ${ENGINE_DIR}/i_endoom.c
    ${ENGINE_DIR}/i_input.c
    ${ENGINE_DIR}/i_joystick.c
    ${ENGINE_DIR}/i_scale.c
    ${ENGINE_DIR}/i_sound.c
    ${ENGINE_DIR}/i_system.c
    ${ENGINE_DIR}/i_timer.c
    ${ENGINE_DIR}/i_video.c
    ${ENGINE_DIR}/icon.c
    ${ENGINE_DIR}/info.c
    ${ENGINE_DIR}/m_argv.c
    ${ENGINE_DIR}/m_bbox.c
    ${ENGINE_DIR}/m_cheat.c
    ${ENGINE_DIR}/m_config.c
    ${ENGINE_DIR}/m_controls.c
    ${ENGINE_DIR}/m_fixed.c
    ${ENGINE_DIR}/m_menu.c
    ${ENGINE_DIR}/m_misc.c
    ${ENGINE_DIR}/m_random.c
    ${ENGINE_DIR}/memio.c
    ${ENGINE_DIR}/mus2mid.c
    ${ENGINE_DIR}/p_ceilng.c
    ${ENGINE_DIR}/p_doors.c
    ${ENGINE_DIR}/p_enemy.c
    ${ENGINE_DIR}/p_floor.c
    ${ENGINE_DIR}/p_inter.c
    ${ENGINE_DIR}/p_lights.c
    ${ENGINE_DIR}/p_map.c
    ${ENGINE_DIR}/p_maputl.c
    ${ENGINE_DIR}/p_mobj.c
    ${ENGINE_DIR}/p_plats.c
    ${ENGINE_DIR}/p_pspr.c
    ${ENGINE_DIR}/p_saveg.c
    ${ENGINE_DIR}/p_setup.c
    ${ENGINE_DIR}/p_sight.c
    ${ENGINE_DIR}/p_spec.c
    ${ENGINE_DIR}/p_switch.c
    ${ENGINE_DIR}/p_telept.c
    ${ENGINE_DIR}/p_tick.c
    ${ENGINE_DIR}/p_user.c
    ${ENGINE_DIR}/r_bsp.c
    ${ENGINE_DIR}/r_data.c
    ${ENGINE_DIR}/r_draw.c
    ${ENGINE_DIR}/r_main.c
    ${ENGINE_DIR}/r_plane.c
    ${ENGINE_DIR}/r_segs.c
    ${ENGINE_DIR}/r_sky.c
    ${ENGINE_DIR}/r_things.c
    ${ENGINE_DIR}/s_sound.c
    ${ENGINE_DIR}/sha1.c
    ${ENGINE_DIR}/sounds.c
    ${ENGINE_DIR}/st_lib.c
    ${ENGINE_DIR}/st_stuff.c
    ${ENGINE_DIR}/statdump.c
    ${ENGINE_DIR}/tables.c
    ${ENGINE_DIR}/v_video.c
    ${ENGINE_DIR}/w_checksum.c
    ${ENGINE_DIR}/w_file.c
    ${ENGINE_DIR}/w_file_stdc.c
    ${ENGINE_DIR}/w_main.c
    ${ENGINE_DIR}/w_wad.c
    ${ENGINE_DIR}/wi_stuff.c
    ${ENGINE_DIR}/z_zone.c
    ${ENGINE_DIR}/net_sdl.c

    # doomgeneric glue (adapts engine to platform DG_* API)
    ${DG_DIR}/doomgeneric.c

    # Android platform layer (implements DG_* functions)
    ${CMAKE_SOURCE_DIR}/doomgeneric_android.c

    # JNI bridge (Java <-> C)
    ${CMAKE_SOURCE_DIR}/doom_jni.c
)

add_library(doom SHARED ${DOOM_SOURCES})

target_include_directories(doom PRIVATE
    ${ENGINE_DIR}
    ${DG_DIR}
    ${CMAKE_SOURCE_DIR}
)

target_compile_definitions(doom PRIVATE
    DOOM_ANDROID
    NORMALUNIX
    LINUX
    # Use 320x200 — Android SurfaceView scales to fill the display
    DOOMGENERIC_RESX=320
    DOOMGENERIC_RESY=200
)

target_compile_options(doom PRIVATE
    -O2
    -ffast-math
    -Wno-unused-variable
    -Wno-unused-function
    -Wno-implicit-function-declaration
    -Wno-pointer-sign
    -Wno-parentheses
    -Wno-tautological-compare
    -Wno-format
    -Wno-int-conversion
)

find_library(log-lib  log)
find_library(android-lib android)

target_link_libraries(doom
    ${log-lib}
    ${android-lib}
    jnigraphics
)
