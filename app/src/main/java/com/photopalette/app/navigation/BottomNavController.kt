package com.photopalette.app.navigation

import android.view.View
import android.widget.Button
import android.widget.TextView
import com.photopalette.app.R

internal class BottomNavController(
    root: View,
    private val listener: Listener,
) {
    private val navBar: View = root.findViewById(R.id.bottomNavBar)
    private val homeButton: TextView = root.findViewById(R.id.navHomeButton)
    private val addButton: Button = root.findViewById(R.id.homeAddButton)
    private val profileButton: TextView = root.findViewById(R.id.navProfileButton)
    private var selectedTab: Tab = Tab.HOME
    private var nightMode: Boolean = true

    fun bind() {
        addButton.stateListAnimator = null
        homeButton.setOnClickListener { listener.onHomeSelected() }
        addButton.setOnClickListener { listener.onAddSelected() }
        profileButton.setOnClickListener { listener.onProfileSelected() }
    }

    fun show(selectedTab: Tab) {
        this.selectedTab = selectedTab
        navBar.visibility = View.VISIBLE
        updateTheme()
    }

    fun hide() {
        navBar.visibility = View.GONE
    }

    fun applyTheme(nightMode: Boolean) {
        this.nightMode = nightMode
        updateTheme()
    }

    private fun updateTheme() {
        val homeSelected = selectedTab == Tab.HOME
        navBar.setBackgroundResource(if (nightMode) R.drawable.bg_home_bottom_bar else R.drawable.bg_bottom_tabbar_day)
        homeButton.setTextColor(if (homeSelected) activeColor() else inactiveColor())
        profileButton.setTextColor(if (homeSelected) inactiveColor() else activeColor())
        val selectedBackground = if (nightMode) R.drawable.bg_nav_item_selected else R.drawable.bg_nav_item_selected_day
        homeButton.setBackgroundResource(if (homeSelected) selectedBackground else android.R.color.transparent)
        profileButton.setBackgroundResource(if (homeSelected) android.R.color.transparent else selectedBackground)
        setTopDrawable(homeButton, R.drawable.ic_home, if (homeSelected) activeColor() else inactiveColor())
        setTopDrawable(profileButton, R.drawable.ic_user, if (homeSelected) inactiveColor() else activeColor())
    }

    private fun setTopDrawable(view: TextView, iconRes: Int, color: Int) {
        val drawable = view.context.getDrawable(iconRes)?.mutate()
        drawable?.setTint(color)
        view.setCompoundDrawablesWithIntrinsicBounds(null, drawable, null, null)
    }

    private fun activeColor(): Int = if (nightMode) ACTIVE_DARK else ACTIVE_DAY

    private fun inactiveColor(): Int = if (nightMode) INACTIVE_DARK else INACTIVE_DAY

    enum class Tab {
        HOME,
        PROFILE,
    }

    interface Listener {
        fun onHomeSelected()
        fun onAddSelected()
        fun onProfileSelected()
    }

    companion object {
        private val ACTIVE_DARK = 0xFF56DDFC.toInt()
        private val ACTIVE_DAY = 0xFF13798A.toInt()
        private val INACTIVE_DARK = 0xFF8EA4AE.toInt()
        private val INACTIVE_DAY = 0xFF66737A.toInt()
    }
}
