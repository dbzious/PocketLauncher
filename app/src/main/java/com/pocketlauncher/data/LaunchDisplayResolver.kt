package com.pocketlauncher.data

/** An automatic launch belongs to the originating window; explicit destinations take priority. */
internal fun resolveLaunchDisplayId(requestedDisplayId: Int?, callerDisplayId: Int?): Int =
    requestedDisplayId ?: callerDisplayId ?: 0
