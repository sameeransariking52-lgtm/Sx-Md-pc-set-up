package com.sameer.gamespace

import android.app.Activity
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.os.Bundle
import android.provider.Settings
import android.widget.*

@Suppress("DEPRECATION")
class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager

        val q = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val games = packageManager.queryIntentActivities(q, 0).filter {
            val a = it.activityInfo.applicationInfo
            a.category == ApplicationInfo.CATEGORY_GAME ||
                (a.flags and ApplicationInfo.FLAG_IS_GAME) != 0
        }
        val names = games.map { it.loadLabel(packageManager).toString() }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 48, 24, 24)
        }
        val btn = Button(this).apply {
            text = "Game Mode permission (DND) do"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
            }
        }
        val list = ListView(this).apply {
            adapter = ArrayAdapter(
                this@MainActivity, android.R.layout.simple_list_item_1, names
            )
            setOnItemClickListener { _, _, pos, _ ->
                if (nm.isNotificationPolicyAccessGranted) {
                    nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_NONE)
                }
                val pkg = games[pos].activityInfo.packageName
                packageManager.getLaunchIntentForPackage(pkg)?.let { startActivity(it) }
            }
        }
        root.addView(btn)
        root.addView(list)
        setContentView(root)
    }
}
