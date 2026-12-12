package com.pocketlauncher.display

import android.app.Activity
import java.lang.ref.WeakReference
import java.util.Collections
import java.util.WeakHashMap

/** Tracks each visible primary activity independently during task replacement. */
object LauncherPresence {
    private val visibleActivities = Collections.newSetFromMap(WeakHashMap<Any, Boolean>())
    private var chooserOwner: WeakReference<Activity>? = null
    private var latestPrimary: WeakReference<Activity>? = null
    val primaryVisible: Boolean get() = visibleActivities.isNotEmpty()
    val choosingHomeForTour: Boolean
        get() = chooserOwner?.get()?.let { !it.isFinishing && !it.isDestroyed } == true

    fun onPrimaryStarted(owner: Activity) { visibleActivities.add(owner); latestPrimary = WeakReference(owner) }
    fun onPrimaryStopped(owner: Activity) {
        visibleActivities.remove(owner)
        if (latestPrimary?.get() === owner) {
            latestPrimary = (visibleActivities.firstOrNull() as? Activity)?.let { WeakReference(it) }
        }
    }
    fun primaryActivityClass(): Class<out Activity>? = latestPrimary?.get()?.javaClass
    fun beginChoosingHome(owner: Activity) { chooserOwner = WeakReference(owner) }
    fun endChoosingHome(owner: Activity) {
        if (chooserOwner?.get() === owner) chooserOwner = null
    }
}
