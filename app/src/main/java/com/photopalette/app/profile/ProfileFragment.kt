@file:Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")

package com.photopalette.app.profile

import android.app.Fragment
import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import com.photopalette.app.R
import com.photopalette.app.settings.EditorState
import com.photopalette.app.settings.ProfileControls
import com.photopalette.app.ui.ThemedScreen

internal class ProfileFragment : Fragment(), ThemedScreen {
    private lateinit var host: Host
    private lateinit var rootView: View
    private lateinit var controls: ProfileControls
    private lateinit var titleView: TextView
    private lateinit var subtitleView: TextView
    private lateinit var privacyView: TextView

    override fun onAttach(context: Context) {
        super.onAttach(context)
        host = context as? Host
            ?: error("${context.javaClass.simpleName} must implement ProfileFragment.Host")
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        rootView = inflater.inflate(R.layout.fragment_profile, container, false)
        titleView = rootView.findViewById(R.id.profileTitle)
        subtitleView = rootView.findViewById(R.id.profileSubtitle)
        privacyView = rootView.findViewById(R.id.profilePrivacyText)
        controls = ProfileControls(rootView, host.editorState()).also { it.bind() }
        applyTheme(host.editorState().nightMode)
        return rootView
    }

    override fun onResume() {
        super.onResume()
        if (::controls.isInitialized) controls.refresh()
    }

    override fun applyTheme(nightMode: Boolean) {
        if (!::rootView.isInitialized) return
        rootView.setBackgroundResource(if (nightMode) R.drawable.bg_home else R.drawable.bg_home_day)
        titleView.setTextColor(if (nightMode) 0xFFF2F7F9.toInt() else 0xFF172229.toInt())
        subtitleView.setTextColor(if (nightMode) 0xFF8CA0A8.toInt() else 0xFF5F7078.toInt())
        privacyView.setTextColor(if (nightMode) 0xFF6F8189.toInt() else 0xFF7B8C94.toInt())
        controls.applyTheme(nightMode)
    }

    interface Host {
        fun editorState(): EditorState
    }
}
