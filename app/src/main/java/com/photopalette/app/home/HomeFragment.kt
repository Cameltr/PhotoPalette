@file:Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")

package com.photopalette.app.home

import android.app.Fragment
import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.photopalette.app.R
import com.photopalette.app.recent.RecentWorksManager
import com.photopalette.app.ui.ThemedScreen

internal class HomeFragment : Fragment(), ThemedScreen {
    private lateinit var listener: Listener
    private lateinit var recentWorksManager: RecentWorksManager
    private lateinit var rootView: View
    private lateinit var homeKicker: TextView
    private lateinit var homeTitle: TextView
    private lateinit var homeSubtitle: TextView
    private lateinit var privacyText: TextView
    private lateinit var recentTitle: TextView
    private lateinit var recentAction: TextView
    private lateinit var homeLensOuter: View
    private lateinit var homeLensInner: View
    private lateinit var themeToggleButton: Button

    private val recentCardViews = arrayOfNulls<LinearLayout>(3)
    private val recentThumbViews = arrayOfNulls<ImageView>(3)
    private val recentTimeViews = arrayOfNulls<TextView>(3)

    override fun onAttach(context: Context) {
        super.onAttach(context)
        listener = context as? Listener
            ?: error("${context.javaClass.simpleName} must implement HomeFragment.Listener")
        recentWorksManager = RecentWorksManager(context)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        rootView = inflater.inflate(R.layout.fragment_home, container, false)
        bindViews(rootView)
        bindEvents(rootView)
        applyTheme(listener.isNightMode())
        return rootView
    }

    override fun onResume() {
        super.onResume()
        if (::rootView.isInitialized) refreshRecentWorks()
    }

    override fun applyTheme(nightMode: Boolean) {
        if (!::rootView.isInitialized) return
        val homeBackground = if (nightMode) R.drawable.bg_home else R.drawable.bg_home_day
        val titleColor = if (nightMode) 0xFFF2F7F9.toInt() else 0xFF172229.toInt()
        val secondaryColor = if (nightMode) 0xFF94A7AF.toInt() else 0xFF5F7078.toInt()
        val mutedColor = if (nightMode) 0xFF6F8189.toInt() else 0xFF7B8C94.toInt()
        val lensBackground = if (nightMode) R.drawable.bg_lens_ring else R.drawable.bg_lens_ring_day
        val iconButtonBackground = if (nightMode) R.drawable.bg_icon_button else R.drawable.bg_icon_button_day

        rootView.setBackgroundResource(homeBackground)
        homeLensOuter.setBackgroundResource(lensBackground)
        homeLensInner.setBackgroundResource(lensBackground)
        homeKicker.setTextColor(if (nightMode) 0xFF7BDCF6.toInt() else 0xFF32899D.toInt())
        homeTitle.setTextColor(titleColor)
        homeSubtitle.setTextColor(secondaryColor)
        privacyText.setTextColor(mutedColor)
        recentTitle.setTextColor(if (nightMode) 0xFFE7F1F4.toInt() else 0xFF213037.toInt())
        recentAction.setTextColor(0xFF56DDFC.toInt())
        recentCardViews.filterNotNull().forEach {
            it.setBackgroundResource(if (nightMode) R.drawable.bg_recent_card else R.drawable.bg_recent_card_day)
        }
        recentTimeViews.filterNotNull().forEach {
            it.setTextColor(if (nightMode) 0xFFD8E5E9.toInt() else 0xFF526169.toInt())
        }
        themeToggleButton.setBackgroundResource(iconButtonBackground)
        themeToggleButton.stateListAnimator = null
        themeToggleButton.contentDescription = if (nightMode) "切换白天模式" else "切换黑夜模式"
        themeToggleButton.setCompoundDrawablesWithIntrinsicBounds(
            activity.getDrawable(if (nightMode) R.drawable.ic_moon else R.drawable.ic_sun),
            null,
            null,
            null,
        )
    }

    private fun bindViews(root: View) {
        homeKicker = root.findViewById(R.id.homeKicker)
        homeTitle = root.findViewById(R.id.homeTitle)
        homeSubtitle = root.findViewById(R.id.homeSubtitle)
        privacyText = root.findViewById(R.id.privacyText)
        recentTitle = root.findViewById(R.id.recentTitle)
        recentAction = root.findViewById(R.id.recentAction)
        homeLensOuter = root.findViewById(R.id.homeLensOuter)
        homeLensInner = root.findViewById(R.id.homeLensInner)
        themeToggleButton = root.findViewById(R.id.themeToggleButton)
        recentCardViews[0] = root.findViewById(R.id.recentCard1)
        recentCardViews[1] = root.findViewById(R.id.recentCard2)
        recentCardViews[2] = root.findViewById(R.id.recentCard3)
        recentThumbViews[0] = root.findViewById(R.id.recentThumb1)
        recentThumbViews[1] = root.findViewById(R.id.recentThumb2)
        recentThumbViews[2] = root.findViewById(R.id.recentThumb3)
        recentTimeViews[0] = root.findViewById(R.id.recentTime1)
        recentTimeViews[1] = root.findViewById(R.id.recentTime2)
        recentTimeViews[2] = root.findViewById(R.id.recentTime3)
    }

    private fun bindEvents(root: View) {
        root.findViewById<Button>(R.id.pickButton).setOnClickListener { listener.onPickImageRequested() }
        themeToggleButton.setOnClickListener { listener.onThemeToggleRequested() }
    }

    fun refreshRecentWorks() {
        val items = recentWorksManager.list()
        val now = System.currentTimeMillis()
        for (index in 0 until RECENT_CARD_COUNT) {
            val card = recentCardViews[index] ?: continue
            val thumb = recentThumbViews[index] ?: continue
            val timeView = recentTimeViews[index] ?: continue
            val item = items.getOrNull(index)
            if (item == null) {
                bindEmptyRecentCard(index, card, thumb, timeView)
            } else {
                val bitmap = recentWorksManager.loadThumbnail(item.thumbPath)
                if (bitmap != null) thumb.setImageBitmap(bitmap) else thumb.setImageDrawable(null)
                timeView.text = formatRelativeTime(now, item.createdAt)
                card.alpha = 1f
                card.setOnClickListener {
                    val savedUri = runCatching { Uri.parse(item.imageUri) }.getOrNull()
                    if (savedUri != null) {
                        listener.onRecentWorkSelected(savedUri)
                    } else {
                        Toast.makeText(activity, "原图不可访问，请重新选择。", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    private fun bindEmptyRecentCard(index: Int, card: LinearLayout, thumb: ImageView, timeView: TextView) {
        thumb.setImageDrawable(null)
        timeView.text = when (index) {
            0 -> "暂无作品"
            1 -> "点击下方按钮开始"
            else -> "作品将自动收藏"
        }
        card.alpha = 0.55f
        card.setOnClickListener { listener.onPickImageRequested() }
    }

    private fun formatRelativeTime(now: Long, then: Long): String {
        val diff = now - then
        return when {
            diff < 60_000L -> "刚刚"
            diff < 3_600_000L -> "${diff / 60_000L} 分钟前"
            diff < 86_400_000L -> "${diff / 3_600_000L} 小时前"
            diff < 7 * 86_400_000L -> "${diff / 86_400_000L} 天前"
            else -> "更早"
        }
    }

    interface Listener {
        fun isNightMode(): Boolean
        fun onPickImageRequested()
        fun onRecentWorkSelected(imageUri: Uri)
        fun onThemeToggleRequested()
    }

    companion object {
        private const val RECENT_CARD_COUNT = 3
    }
}
