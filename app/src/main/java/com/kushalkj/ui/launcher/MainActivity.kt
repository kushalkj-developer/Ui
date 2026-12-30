package com.kushalkj.ui.launcher

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ResolveInfo
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.EditText
import android.widget.GridView
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextClock
import android.widget.TextView
import android.widget.Toast

data class AppEntry(
    val label: String,
    val packageName: String,
    val activityName: String,
    val icon: Drawable,
)

class MainActivity : Activity() {

    private val prefs by lazy { getSharedPreferences("ui_launcher_prefs", Context.MODE_PRIVATE) }

    private lateinit var rootLayout: LinearLayout
    private lateinit var clockView: TextClock
    private lateinit var dateView: TextClock
    private lateinit var defaultHint: TextView
    private lateinit var styleStrip: LinearLayout
    private lateinit var searchBox: EditText
    private lateinit var appGrid: GridView
    private lateinit var dockContainer: LinearLayout

    private var currentTheme: LauncherTheme = LauncherThemes.ONE_UI
    private var allApps: List<AppEntry> = emptyList()
    private var filteredApps: List<AppEntry> = emptyList()
    private lateinit var adapter: AppGridAdapter

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            loadApps()
            applyFilter(searchBox.text?.toString().orEmpty())
            renderDock()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        currentTheme = LauncherThemes.byId(prefs.getString("theme_id", LauncherThemes.ONE_UI.id))

        buildUi()
        loadApps()
        filteredApps = allApps
        adapter = AppGridAdapter()
        appGrid.adapter = adapter
        renderDock()
        applyTheme(currentTheme)

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(packageReceiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(packageReceiver, filter)
        }
    }

    override fun onResume() {
        super.onResume()
        updateDefaultHint()
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            unregisterReceiver(packageReceiver)
        } catch (_: IllegalArgumentException) {
        }
    }

    private fun dp(value: Float): Int = (value * resources.displayMetrics.density).toInt()

    private fun buildUi() {
        rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16f), dp(12f), dp(16f), dp(12f))
            fitsSystemWindows = true
        }

        // Top row: Live clock + date + optional "Set default" pill
        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4f), dp(8f), dp(4f), dp(12f))
        }

        val clockCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }

        clockView = TextClock(this).apply {
            format12Hour = "h:mm"
            format24Hour = "HH:mm"
            textSize = 44f
        }
        dateView = TextClock(this).apply {
            format12Hour = "EEE, d MMM"
            format24Hour = "EEE, d MMM"
            textSize = 14f
        }
        clockCol.addView(clockView)
        clockCol.addView(dateView)

        defaultHint = TextView(this).apply {
            text = "Set Default"
            textSize = 12f
            setTypeface(typeface, Typeface.BOLD)
            setPadding(dp(12f), dp(6f), dp(12f), dp(6f))
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
            }
        }

        headerRow.addView(clockCol)
        headerRow.addView(defaultHint)
        rootLayout.addView(headerRow)

        // Theme style picker strip
        val scroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply {
                bottomMargin = dp(12f)
            }
        }
        styleStrip = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        scroll.addView(styleStrip)
        rootLayout.addView(scroll)

        // Search bar
        searchBox = EditText(this).apply {
            hint = "Search apps..."
            isSingleLine = true
            textSize = 15f
            setPadding(dp(18f), dp(11f), dp(18f), dp(11f))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply {
                bottomMargin = dp(12f)
            }
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    applyFilter(s?.toString().orEmpty())
                }
                override fun afterTextChanged(s: Editable?) {}
            })
        }
        rootLayout.addView(searchBox)

        // App grid
        appGrid = GridView(this).apply {
            numColumns = 4
            verticalSpacing = dp(14f)
            horizontalSpacing = dp(8f)
            stretchMode = GridView.STRETCH_COLUMN_WIDTH
            isVerticalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f,
            )
            setOnItemClickListener { _, _, position, _ ->
                filteredApps.getOrNull(position)?.let { launchApp(it) }
            }
            setOnItemLongClickListener { _, _, position, _ ->
                filteredApps.getOrNull(position)?.let { openAppInfo(it.packageName) }
                true
            }
        }
        rootLayout.addView(appGrid)

        // Bottom dock
        dockContainer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(12f), dp(10f), dp(12f), dp(10f))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply {
                topMargin = dp(10f)
            }
        }
        rootLayout.addView(dockContainer)

        setContentView(rootLayout)
    }

    private fun isDefaultLauncher(): Boolean {
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = packageManager.resolveActivity(homeIntent, 0)
        return resolved?.activityInfo?.packageName == packageName
    }

    private fun updateDefaultHint() {
        defaultHint.visibility = if (isDefaultLauncher()) View.GONE else View.VISIBLE
    }

    private fun loadApps() {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val infos: List<ResolveInfo> = packageManager.queryIntentActivities(intent, 0)
        allApps = infos
            .filter { it.activityInfo.packageName != packageName }
            .map { info ->
                AppEntry(
                    label = info.loadLabel(packageManager).toString(),
                    packageName = info.activityInfo.packageName,
                    activityName = info.activityInfo.name,
                    icon = info.loadIcon(packageManager),
                )
            }
            .sortedBy { it.label.lowercase() }
    }

    private fun applyFilter(query: String) {
        val q = query.trim().lowercase()
        filteredApps = if (q.isEmpty()) {
            allApps
        } else {
            allApps.filter { it.label.lowercase().contains(q) }
        }
        if (::adapter.isInitialized) {
            adapter.notifyDataSetChanged()
        }
    }

    private fun applyTheme(theme: LauncherTheme) {
        currentTheme = theme
        prefs.edit().putString("theme_id", theme.id).apply()

        val bg = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(theme.backgroundTop, theme.backgroundBottom),
        )
        rootLayout.background = bg

        clockView.setTextColor(theme.textPrimary)
        clockView.typeface = if (theme.monospaceClock) Typeface.MONOSPACE else Typeface.DEFAULT_BOLD
        dateView.setTextColor(theme.textSecondary)
        dateView.typeface = if (theme.monospaceClock) Typeface.MONOSPACE else Typeface.DEFAULT

        defaultHint.setTextColor(theme.textPrimary)
        defaultHint.background = GradientDrawable().apply {
            setColor(theme.accent)
            cornerRadius = dp(18f).toFloat()
        }

        searchBox.setTextColor(theme.textPrimary)
        searchBox.setHintTextColor(theme.textSecondary)
        searchBox.background = GradientDrawable().apply {
            setColor(theme.surface)
            setStroke(dp(1f), theme.surfaceStroke)
            cornerRadius = dp(theme.cornerRadiusDp).toFloat()
        }

        dockContainer.background = GradientDrawable().apply {
            setColor(theme.surface)
            setStroke(dp(1f), theme.surfaceStroke)
            cornerRadius = dp(theme.dockRadiusDp).toFloat()
        }

        renderStyleChips()
        renderDock()
        if (::adapter.isInitialized) {
            adapter.notifyDataSetChanged()
        }
    }

    private fun renderStyleChips() {
        styleStrip.removeAllViews()
        for (theme in LauncherThemes.ALL) {
            val active = theme.id == currentTheme.id
            val chip = TextView(this).apply {
                text = theme.label
                textSize = 13f
                setTypeface(typeface, if (active) Typeface.BOLD else Typeface.NORMAL)
                setTextColor(if (active) 0xFFFFFFFF.toInt() else currentTheme.textSecondary)
                setPadding(dp(14f), dp(7f), dp(14f), dp(7f))
                background = GradientDrawable().apply {
                    setColor(if (active) currentTheme.accent else currentTheme.chipInactiveBg)
                    setStroke(dp(1f), if (active) currentTheme.accent else currentTheme.surfaceStroke)
                    cornerRadius = dp(18f).toFloat()
                }
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                ).apply {
                    rightMargin = dp(8f)
                }
                setOnClickListener {
                    applyTheme(theme)
                }
            }
            styleStrip.addView(chip)
        }
    }

    private fun renderDock() {
        dockContainer.removeAllViews()
        val preferredKeywords = listOf("phone", "dial", "message", "camera", "chrome", "browser", "samsung internet")
        val picked = mutableListOf<AppEntry>()
        for (kw in preferredKeywords) {
            val match = allApps.firstOrNull { app ->
                picked.none { it.packageName == app.packageName } &&
                    (app.label.lowercase().contains(kw) || app.packageName.lowercase().contains(kw))
            }
            if (match != null) picked.add(match)
            if (picked.size == 4) break
        }
        if (picked.size < 4) {
            for (app in allApps) {
                if (picked.none { it.packageName == app.packageName }) picked.add(app)
                if (picked.size == 4) break
            }
        }
        for (app in picked) {
            val icon = ImageView(this).apply {
                setImageDrawable(app.icon)
                scaleType = ImageView.ScaleType.FIT_CENTER
                contentDescription = app.label
                layoutParams = LinearLayout.LayoutParams(0, dp(48f), 1f).apply {
                    leftMargin = dp(6f)
                    rightMargin = dp(6f)
                }
                setOnClickListener { launchApp(app) }
                setOnLongClickListener {
                    openAppInfo(app.packageName)
                    true
                }
            }
            dockContainer.addView(icon)
        }
    }

    private fun launchApp(app: AppEntry) {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            setClassName(app.packageName, app.activityName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        }
        try {
            startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(this, "Cannot open ${app.label}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openAppInfo(pkg: String) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", pkg, null)
        }
        try {
            startActivity(intent)
        } catch (_: Exception) {
        }
    }

    private inner class AppGridAdapter : BaseAdapter() {
        override fun getCount(): Int = filteredApps.size
        override fun getItem(position: Int): AppEntry = filteredApps[position]
        override fun getItemId(position: Int): Long = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val item = filteredApps[position]
            val container = (convertView as? LinearLayout) ?: LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(dp(4f), dp(4f), dp(4f), dp(4f))
                val icon = ImageView(this@MainActivity).apply {
                    id = android.R.id.icon
                    scaleType = ImageView.ScaleType.FIT_CENTER
                    layoutParams = LinearLayout.LayoutParams(dp(52f), dp(52f)).apply {
                        bottomMargin = dp(6f)
                    }
                }
                val label = TextView(this@MainActivity).apply {
                    id = android.R.id.text1
                    textSize = 12f
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                    gravity = Gravity.CENTER
                }
                addView(icon)
                addView(label)
            }
            val iconView = container.findViewById<ImageView>(android.R.id.icon)
            val textView = container.findViewById<TextView>(android.R.id.text1)
            iconView.setImageDrawable(item.icon)
            textView.text = item.label
            textView.setTextColor(currentTheme.textPrimary)
            return container
        }
    }
}
