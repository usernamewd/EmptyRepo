/**
 * net_sdl.c — Android stub
 * Network multiplayer is disabled (FEATURE_MULTIPLAYER is undef'd).
 * This file only exists to satisfy the linker.
 */

#include "net_defs.h"
#include "net_sdl.h"
#include <stddef.h>

/* Struct order: InitClient, InitServer, SendPacket, RecvPacket,
   AddrToString, FreeAddress, ResolveAddress */
net_module_t net_sdl_module = {
    NULL,   /* InitClient     */
    NULL,   /* InitServer     */
    NULL,   /* SendPacket     */
    NULL,   /* RecvPacket     */
    NULL,   /* AddrToString   */
    NULL,   /* FreeAddress    */
    NULL,   /* ResolveAddress */
};
