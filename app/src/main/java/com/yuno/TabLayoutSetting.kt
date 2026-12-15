package com.yuno

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Persisted reorderable navigation tabs; never alters stable Tab.ordinal routing. */
internal object TabLayoutSetting {
    private const val KEY = "tab_order"
    private var prefs: SharedPreferences? = null
    var order by mutableStateOf(Tab.entries.toList())
        private set

    fun init(context: Context) {
        prefs = context.getSharedPreferences("sakuga_layout", Context.MODE_PRIVATE)
        val saved = prefs?.getString(KEY, null)?.split(",").orEmpty()
        val restored = saved.mapNotNull { name -> Tab.entries.firstOrNull { it.name == name } }.distinct()
        order = (restored + Tab.entries.filterNot { it in restored }).distinct()
    }

    fun ordered(): List<Tab> = order

    fun move(tab: Tab, direction: Int) {
        val items = order.toMutableList()
        val from = items.indexOf(tab)
        val to = from + direction
        if (from !in items.indices || to !in items.indices) return
        items.removeAt(from)
        items.add(to, tab)
        order = items
        prefs?.edit()?.putString(KEY, items.joinToString(",") { it.name })?.apply()
    }

    fun reset() {
        order = Tab.entries.toList()
        prefs?.edit()?.remove(KEY)?.apply()
    }
}
