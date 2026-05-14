@file:Suppress("DEPRECATION")

package com.photopalette.app

import android.app.Activity
import android.app.Fragment
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.Window
import android.view.View
import android.widget.FrameLayout
import com.photopalette.app.editor.EditorFragment
import com.photopalette.app.home.HomeFragment
import com.photopalette.app.image.ImageRepository
import com.photopalette.app.image.ImageSelectionController
import com.photopalette.app.image.LoadedImage
import com.photopalette.app.navigation.BottomNavController
import com.photopalette.app.profile.ProfileFragment
import com.photopalette.app.settings.EditorState
import com.photopalette.app.ui.ThemedScreen

internal class MainActivity :
    Activity(),
    BottomNavController.Listener,
    HomeFragment.Listener,
    ProfileFragment.Host,
    EditorFragment.Host,
    ImageSelectionController.Listener {

    private lateinit var state: EditorState
    private lateinit var loadingPanel: FrameLayout
    private lateinit var bottomNavController: BottomNavController
    private lateinit var imageSelectionController: ImageSelectionController

    private var homeFragment: HomeFragment? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        state = EditorState(getSharedPreferences(PREFS, MODE_PRIVATE)).also { it.load() }

        setContentView(R.layout.activity_main)
        loadingPanel = findViewById(R.id.loadingPanel)
        bottomNavController = BottomNavController(findViewById(android.R.id.content), this).also { it.bind() }
        imageSelectionController = ImageSelectionController(this, state, ImageRepository(this), this)

        if (savedInstanceState == null) {
            showHome()
        } else {
            restoreChromeForCurrentFragment()
        }
    }

    override fun onHomeSelected() {
        showHome()
    }

    override fun onAddSelected() {
        imageSelectionController.openImagePicker()
    }

    override fun onProfileSelected() {
        showProfile()
    }

    override fun isNightMode(): Boolean = state.nightMode

    override fun onPickImageRequested() {
        imageSelectionController.openImagePicker()
    }

    override fun onRecentWorkSelected(imageUri: Uri) {
        imageSelectionController.loadImage(imageUri)
    }

    override fun onThemeToggleRequested() {
        state.toggleNightMode()
        applyThemeToCurrentScreen()
    }

    override fun editorState(): EditorState = state

    override fun onEditorBackRequested() {
        showHome()
    }

    override fun onRecentWorkRecorded() {
        homeFragment?.let {
            if (it.isAdded) it.refreshRecentWorks()
        }
    }

    override fun onImageLoadStarted() {
        showLoading()
    }

    override fun onImageLoaded(imageUri: Uri, loadedImage: LoadedImage) {
        showEditor(imageUri, loadedImage)
    }

    override fun onImageLoadFailed() {
        showHome()
    }

    @Deprecated("Uses legacy Activity result API for framework-only implementation.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (!imageSelectionController.handleActivityResult(requestCode, resultCode, data)) return
    }

    @Deprecated("Framework Activity back callback; routes non-home screens back to Home.")
    override fun onBackPressed() {
        when (fragmentManager.findFragmentById(R.id.fragmentContainer)) {
            is HomeFragment -> super.onBackPressed()
            else -> showHome()
        }
    }

    private fun showHome() {
        val fragment = HomeFragment().also { homeFragment = it }
        showFragment(fragment)
        loadingPanel.visibility = View.GONE
        bottomNavController.show(BottomNavController.Tab.HOME)
        applyThemeToCurrentScreen()
    }

    private fun showProfile() {
        val fragment = ProfileFragment()
        showFragment(fragment)
        loadingPanel.visibility = View.GONE
        bottomNavController.show(BottomNavController.Tab.PROFILE)
        applyThemeToCurrentScreen()
    }

    private fun showEditor(imageUri: Uri, loadedImage: LoadedImage) {
        val fragment = EditorFragment().also { it.setImage(imageUri, loadedImage) }
        showFragment(fragment)
        loadingPanel.visibility = View.GONE
        bottomNavController.hide()
    }

    private fun showLoading() {
        loadingPanel.visibility = View.VISIBLE
        bottomNavController.hide()
    }

    private fun showFragment(fragment: Fragment) {
        fragmentManager
            .beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
        fragmentManager.executePendingTransactions()
    }

    private fun restoreChromeForCurrentFragment() {
        loadingPanel.visibility = View.GONE
        when (val current = fragmentManager.findFragmentById(R.id.fragmentContainer)) {
            is EditorFragment -> showHome()
            is ProfileFragment -> bottomNavController.show(BottomNavController.Tab.PROFILE)
            is HomeFragment -> {
                homeFragment = current
                bottomNavController.show(BottomNavController.Tab.HOME)
            }
            else -> showHome()
        }
        applyThemeToCurrentScreen()
    }

    private fun applyThemeToCurrentScreen() {
        val current = fragmentManager.findFragmentById(R.id.fragmentContainer)
        (current as? ThemedScreen)?.applyTheme(state.nightMode)
        loadingPanel.setBackgroundResource(if (state.nightMode) R.drawable.bg_home else R.drawable.bg_home_day)
        bottomNavController.applyTheme(state.nightMode)
        applySystemBars(window, state.nightMode)
    }

    companion object {
        private const val PREFS = "photo_palette_prefs"

        private fun applySystemBars(window: Window, nightMode: Boolean) {
            window.statusBarColor = if (nightMode) 0xFF080A0D.toInt() else 0xFFF7FAFB.toInt()
            window.navigationBarColor = if (nightMode) 0xFF080A0D.toInt() else 0xFFF7FAFB.toInt()
            var flags = window.decorView.systemUiVisibility
            if (Build.VERSION.SDK_INT >= 23) {
                flags = if (nightMode) {
                    flags and View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR.inv()
                } else {
                    flags or View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
                }
            }
            if (Build.VERSION.SDK_INT >= 26) {
                flags = if (nightMode) {
                    flags and View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR.inv()
                } else {
                    flags or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
                }
            }
            window.decorView.systemUiVisibility = flags
        }
    }
}
