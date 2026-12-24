package com.ibrahimdalxa.targetuninstaller

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Button
import android.widget.TextView
import android.widget.Toast

/**
 * Developer credit footer shared by the setup screen and the app
 * picker: source-repo button, portfolio link, and version line.
 * Links open in the browser so people can judge the app by its code.
 */
object CreditFooter {

    private const val SOURCE_URL = "https://github.com/Ibrahimdalxa/Target-Uninstaller"
    private const val PORTFOLIO_URL = "https://ibrahimdalxa.github.io/mdibrahim/"

    fun bind(activity: Activity) {
        activity.findViewById<Button>(R.id.sourceButton)?.setOnClickListener {
            open(activity, SOURCE_URL)
        }
        activity.findViewById<TextView>(R.id.portfolioLink)?.setOnClickListener {
            open(activity, PORTFOLIO_URL)
        }
        activity.findViewById<TextView>(R.id.versionText)?.text =
            activity.getString(R.string.version_format, versionName(activity))
    }

    private fun versionName(activity: Activity): String = try {
        @Suppress("DEPRECATION")
        activity.packageManager.getPackageInfo(activity.packageName, 0).versionName ?: ""
    } catch (e: Exception) {
        ""
    }

    private fun open(activity: Activity, url: String) {
        try {
            activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(activity, url, Toast.LENGTH_LONG).show()
        }
    }
}
