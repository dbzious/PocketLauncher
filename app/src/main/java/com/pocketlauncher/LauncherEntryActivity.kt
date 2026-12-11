package com.pocketlauncher

import android.app.Activity
import android.app.ActivityOptions
import android.content.Intent
import android.os.Bundle
import android.view.Display
import com.pocketlauncher.display.DefaultHome

/** Routes a launcher-icon tap to the primary display before creating the home UI. */
class LauncherEntryActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val isHome = DefaultHome.isPocketLauncher(this)
        val target = Intent(this, if (isHome) MainActivity::class.java else ManualLauncherActivity::class.java).apply {
            action = Intent.ACTION_MAIN
            this@LauncherEntryActivity.intent?.extras?.let { putExtras(it) }
            if (isHome) {
                addCategory(Intent.CATEGORY_HOME)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_NO_ANIMATION)
        }
        val options = ActivityOptions.makeBasic().setLaunchDisplayId(Display.DEFAULT_DISPLAY)
        try {
            startActivity(target, options.toBundle())
        } finally {
            finish()
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }
}
