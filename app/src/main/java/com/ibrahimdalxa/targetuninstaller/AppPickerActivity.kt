package com.ibrahimdalxa.targetuninstaller

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.GridView
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

/**
 * Fallback when a drop identifies nothing (or the user just taps
 * the pill): a grid of launchable apps; tapping one opens
 * Android's own uninstall confirmation dialog.
 */
class AppPickerActivity : AppCompatActivity() {

    private var apps: List<AppEntry> = emptyList()
    private lateinit var adapter: AppAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_app_picker)
        CreditFooter.bind(this)
        adapter = AppAdapter()
        val grid = findViewById<GridView>(R.id.appGrid)
        grid.adapter = adapter
        grid.setOnItemClickListener { _, _, position, _ ->
            val app = apps[position]
            Toast.makeText(this, "Target: ${app.label}", Toast.LENGTH_SHORT).show()
            AppCatalog.requestUninstall(this, app.packageName)
        }
    }

    override fun onResume() {
        super.onResume()
        // Refresh so an app just uninstalled disappears from the grid.
        apps = AppCatalog.launchableApps(this)
        adapter.notifyDataSetChanged()
    }

    private inner class AppAdapter : BaseAdapter() {
        override fun getCount(): Int = apps.size
        override fun getItem(position: Int): AppEntry = apps[position]
        override fun getItemId(position: Int): Long = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val view = convertView ?: LayoutInflater.from(this@AppPickerActivity)
                .inflate(R.layout.item_app, parent, false)
            val app = apps[position]
            view.findViewById<ImageView>(R.id.appIcon)
                .setImageDrawable(AppCatalog.iconFor(this@AppPickerActivity, app.packageName))
            view.findViewById<TextView>(R.id.appLabel).text = app.label
            return view
        }
    }
}
