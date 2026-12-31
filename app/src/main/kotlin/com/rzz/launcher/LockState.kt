package com.rzz.launcher

object LockState {
    /** In-memory only. A process restart starts locked (if enabled); it can never lock the user out of the device itself. */
    @Volatile var locked = true
    @Volatile var fails = 0
    @Volatile var blockedUntil = 0L
}
