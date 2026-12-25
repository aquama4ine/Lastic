package com.example.protection

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Outline
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewOutlineProvider
import android.view.WindowManager
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.engine.HonestyEngine
import com.example.data.local.GalleryImageStorage

/**
 * System overlays shown directly over incognito/private/adult browser tabs
 * whenever Display Over Other Apps permission is granted:
 * - Full-screen Delay Gate when first entering a blocked window
 * - Small persistent top tsundere mascot reminder banner while actively watching
 */
class EmberOverlayBlocker(private val context: Context) {

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private var overlayView: View? = null
    private var topReminderView: View? = null
    private var topBounceAnimator: ObjectAnimator? = null
    private var topReminderMessageView: TextView? = null
    private var topReminderBadgeView: TextView? = null
    private var countdownRunnable: Runnable? = null

    val isShowing: Boolean
        get() = overlayView != null

    val isTopReminderShowing: Boolean
        get() = topReminderView != null

    fun show(
        delaySeconds: Int,
        isAdultSite: Boolean = false,
        onCloseIncognito: () -> Unit,
        onContinueAfterDelay: () -> Unit
    ) {
        mainHandler.post {
            if (overlayView != null) return@post
            // Hide the compact top reminder while full-screen gate is visible
            dismissTopReminderInternal()

            val fredoka = loadFredoka()
            val dp = { v: Int -> (v * context.resources.displayMetrics.density).toInt() }

            val root = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setBackgroundColor(Color.WHITE)
                setPadding(dp(24), dp(48), dp(24), dp(36))
            }

            val badge = TextView(context).apply {
                text = if (isAdultSite) "ADULT SITE BLOCKED" else "INCOGNITO TAB BLOCKED"
                textSize = 12f
                typeface = fredoka
                setTextColor(Color.WHITE)
                setPadding(dp(14), dp(6), dp(14), dp(6))
                background = GradientDrawable().apply {
                    cornerRadius = dp(99).toFloat()
                    setColor(Color.parseColor("#FF7A2F"))
                }
            }

            val title = TextView(context).apply {
                text = "Hold on.\nBreathe."
                textSize = 34f
                typeface = fredoka
                gravity = Gravity.CENTER
                setTextColor(Color.BLACK)
                setPadding(0, dp(20), 0, dp(8))
            }

            val subtitle = TextView(context).apply {
                text = if (isAdultSite) {
                    "Lastic caught an adult website. Pause before giving in."
                } else {
                    "Lastic caught a private browser window. Pause before giving in."
                }
                textSize = 15f
                typeface = fredoka
                gravity = Gravity.CENTER
                setTextColor(Color.parseColor("#555555"))
                setPadding(dp(12), 0, dp(12), dp(20))
            }

            var remaining = delaySeconds.coerceIn(HonestyEngine.MIN_DELAY_SECONDS, HonestyEngine.MAX_DELAY_SECONDS)
            val timerBox = TextView(context).apply {
                text = formatCountdown(remaining)
                textSize = 44f
                typeface = fredoka
                gravity = Gravity.CENTER
                setTextColor(Color.BLACK)
                setPadding(dp(28), dp(18), dp(28), dp(18))
                background = GradientDrawable().apply {
                    cornerRadius = dp(22).toFloat()
                    setColor(Color.parseColor("#F5F5F5"))
                    setStroke(dp(2), Color.parseColor("#D4D4D4"))
                }
            }

            val closeButton = Button(context).apply {
                text = if (isAdultSite) "CLOSE TAB & GO BACK" else "CLOSE INCOGNITO & GO BACK"
                textSize = 14f
                typeface = fredoka
                setTextColor(Color.WHITE)
                isAllCaps = true
                setPadding(dp(16), dp(16), dp(16), dp(16))
                background = GradientDrawable().apply {
                    cornerRadius = dp(18).toFloat()
                    setColor(Color.parseColor("#111111"))
                }
                setOnClickListener {
                    dismissOverlayNow()
                    onCloseIncognito()
                }
            }

            val continueButton = Button(context).apply {
                text = "WAIT ${formatCountdown(remaining).uppercase()} TO CONTINUE"
                textSize = 13f
                typeface = fredoka
                setTextColor(Color.parseColor("#6E6E6E"))
                isAllCaps = true
                isEnabled = false
                setPadding(dp(16), dp(14), dp(16), dp(14))
                background = GradientDrawable().apply {
                    cornerRadius = dp(18).toFloat()
                    setColor(Color.WHITE)
                    setStroke(dp(2), Color.parseColor("#D4D4D4"))
                }
                setOnClickListener {
                    dismissOverlayNow()
                    onContinueAfterDelay()
                }
            }

            val buttonLp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(20)
            }
            val continueLp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(12)
            }

            root.addView(badge, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ))
            root.addView(title)
            root.addView(subtitle)
            root.addView(timerBox, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ))
            root.addView(closeButton, buttonLp)
            root.addView(continueButton, continueLp)

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                overlayLayoutType(),
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.CENTER
            }

            try {
                windowManager.addView(root, params)
                overlayView = root

                val tick = object : Runnable {
                    override fun run() {
                        if (overlayView == null) return
                        if (remaining > 0) {
                            remaining -= 1
                            timerBox.text = formatCountdown(remaining)
                            if (remaining == 0) {
                                continueButton.isEnabled = true
                                continueButton.text = "CONTINUE (15M PASS)"
                                continueButton.setTextColor(Color.BLACK)
                                continueButton.background = GradientDrawable().apply {
                                    cornerRadius = dp(18).toFloat()
                                    setColor(Color.WHITE)
                                    setStroke(dp(2), Color.parseColor("#111111"))
                                }
                            } else {
                                continueButton.text = "WAIT ${formatCountdown(remaining).uppercase()} TO CONTINUE"
                            }
                            mainHandler.postDelayed(this, 1000L)
                        }
                    }
                }
                countdownRunnable = tick
                mainHandler.postDelayed(tick, 1000L)
            } catch (_: Throwable) {
                overlayView = null
            }
        }
    }

    /**
     * Compact floating banner pinned at the top of the screen while the user is watching
     * an adult/blocked tab, showing their angry tsundere mascot bouncing and reminding them
     * how many streak days of hard work they are about to lose.
     */
    fun showTopReminder(
        mascotDrawableRes: Int?,
        galleryMascotPath: String?,
        galleryMascotRev: Int,
        streakDays: Long,
        message: String,
        onCloseTab: () -> Unit,
        onDismissTemporarily: () -> Unit,
        mascotBitmap: Bitmap? = null
    ) {
        mainHandler.post {
            if (overlayView != null) return@post

            val badgeText = if (streakDays > 0) {
                val unit = if (streakDays == 1L) "DAY" else "DAYS"
                "DON'T LOSE $streakDays $unit!"
            } else {
                "DON'T RUIN DAY 1!"
            }

            // If already showing, just update text cleanly without flickering the window
            if (topReminderView != null) {
                topReminderBadgeView?.text = badgeText
                topReminderMessageView?.text = message
                return@post
            }

            val fredoka = loadFredoka()
            val dp = { v: Int -> (v * context.resources.displayMetrics.density).toInt() }
            val dpF = { v: Float -> v * context.resources.displayMetrics.density }

            val outer = FrameLayout(context).apply {
                setPadding(dp(12), resolveStatusBarHeight() + dp(8), dp(12), dp(6))
            }

            val card = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(10), dp(10), dp(8), dp(10))
                elevation = dpF(6f)
                background = GradientDrawable().apply {
                    cornerRadius = dpF(20f)
                    setColor(Color.parseColor("#FFF4F5"))
                    setStroke(dp(2), Color.parseColor("#D93B4E"))
                }
            }

            // Mascot avatar with angry red ring + tiny bounce animation
            val avatarSize = dp(48)
            val avatarContainer = FrameLayout(context).apply {
                layoutParams = LinearLayout.LayoutParams(avatarSize, avatarSize).apply {
                    marginEnd = dp(10)
                }
            }
            val avatarRing = FrameLayout(context).apply {
                layoutParams = FrameLayout.LayoutParams(avatarSize, avatarSize)
                setPadding(dp(2), dp(2), dp(2), dp(2))
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.parseColor("#FFE2E6"))
                    setStroke(dp(2), Color.parseColor("#D93B4E"))
                }
            }
            val avatarImg = ImageView(context).apply {
                scaleType = ImageView.ScaleType.CENTER_CROP
                outlineProvider = object : ViewOutlineProvider() {
                    override fun getOutline(view: View, outline: Outline) {
                        outline.setOval(0, 0, view.width, view.height)
                    }
                }
                clipToOutline = true
                when {
                    mascotDrawableRes != null -> setImageResource(mascotDrawableRes)
                    mascotBitmap != null -> setImageBitmap(mascotBitmap)
                    !galleryMascotPath.isNullOrBlank() -> {
                        val bmp = runCatching {
                            GalleryImageStorage.loadBitmap(galleryMascotPath, galleryMascotRev, isLogo = false)
                        }.getOrNull()
                        if (bmp != null) setImageBitmap(bmp) else setImageResource(R.mipmap.ic_launcher_round)
                    }
                    else -> setImageResource(R.mipmap.ic_launcher_round)
                }
            }
            avatarRing.addView(
                avatarImg,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            )
            val angryBadge = TextView(context).apply {
                text = "!"
                textSize = 11f
                typeface = fredoka
                gravity = Gravity.CENTER
                setTextColor(Color.WHITE)
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.parseColor("#D93B4E"))
                    setStroke(dp(1), Color.parseColor("#141722"))
                }
            }
            avatarContainer.addView(avatarRing)
            avatarContainer.addView(
                angryBadge,
                FrameLayout.LayoutParams(dp(16), dp(16)).apply {
                    gravity = Gravity.TOP or Gravity.END
                }
            )

            // Center text column
            val textCol = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                )
            }
            val badgeView = TextView(context).apply {
                text = badgeText
                textSize = 10f
                typeface = fredoka
                setTextColor(Color.WHITE)
                setPadding(dp(8), dp(2), dp(8), dp(2))
                background = GradientDrawable().apply {
                    cornerRadius = dpF(99f)
                    setColor(Color.parseColor("#D93B4E"))
                }
            }
            val messageView = TextView(context).apply {
                text = message
                textSize = 12f
                typeface = fredoka
                setTextColor(Color.parseColor("#141722"))
                maxLines = 3
                ellipsize = TextUtils.TruncateAt.END
                setPadding(0, dp(4), dp(6), 0)
            }
            textCol.addView(
                badgeView,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            )
            textCol.addView(messageView)

            // Compact action column: CLOSE + ×
            val actionsRow = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            val closeBtn = Button(context).apply {
                text = "CLOSE"
                textSize = 11f
                typeface = fredoka
                isAllCaps = true
                minimumWidth = dp(48)
                minWidth = dp(48)
                minimumHeight = dp(48)
                minHeight = dp(48)
                setTextColor(Color.WHITE)
                setPadding(dp(10), 0, dp(10), 0)
                background = GradientDrawable().apply {
                    cornerRadius = dpF(12f)
                    setColor(Color.parseColor("#141722"))
                }
                setOnClickListener {
                    dismissTopReminder()
                    onCloseTab()
                }
            }
            val dismissBtn = TextView(context).apply {
                text = "×"
                textSize = 20f
                typeface = fredoka
                gravity = Gravity.CENTER
                contentDescription = "Hide reminder temporarily"
                setTextColor(Color.parseColor("#6E6E6E"))
                layoutParams = LinearLayout.LayoutParams(dp(48), dp(48))
                setOnClickListener {
                    dismissTopReminder()
                    onDismissTemporarily()
                }
            }
            actionsRow.addView(closeBtn)
            actionsRow.addView(dismissBtn)

            card.addView(avatarContainer)
            card.addView(textCol)
            card.addView(actionsRow)
            outer.addView(
                card,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT
                )
            )

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                overlayLayoutType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            }

            try {
                windowManager.addView(outer, params)
                topReminderView = outer
                topReminderBadgeView = badgeView
                topReminderMessageView = messageView
                topBounceAnimator = ObjectAnimator.ofFloat(avatarContainer, View.TRANSLATION_Y, 0f, -dpF(7f)).apply {
                    duration = 200L
                    repeatMode = ValueAnimator.REVERSE
                    repeatCount = ValueAnimator.INFINITE
                    interpolator = AccelerateDecelerateInterpolator()
                    start()
                }
            } catch (_: Throwable) {
                topReminderView = null
            }
        }
    }

    fun dismissTopReminder() {
        mainHandler.post { dismissTopReminderInternal() }
    }

    private fun dismissTopReminderInternal() {
        topBounceAnimator?.cancel()
        topBounceAnimator = null
        topReminderBadgeView = null
        topReminderMessageView = null
        val view = topReminderView ?: return
        try {
            windowManager.removeView(view)
        } catch (_: Throwable) {
        } finally {
            topReminderView = null
        }
    }

    private fun dismissOverlayNow() {
        countdownRunnable?.let { mainHandler.removeCallbacks(it) }
        countdownRunnable = null
        val view = overlayView ?: return
        overlayView = null
        try {
            windowManager.removeView(view)
        } catch (_: Throwable) {
        }
    }

    fun dismiss() {
        mainHandler.post {
            dismissTopReminderInternal()
            dismissOverlayNow()
        }
    }

    private fun formatCountdown(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        return if (safe >= 60) {
            val mins = safe / 60
            val secs = safe % 60
            String.format(java.util.Locale.US, "%d:%02d", mins, secs)
        } else {
            "${safe}s"
        }
    }

    private fun overlayLayoutType(): Int {
        return WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
    }

    private fun resolveStatusBarHeight(): Int {
        val resId = context.resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (resId > 0) {
            context.resources.getDimensionPixelSize(resId)
        } else {
            (28 * context.resources.displayMetrics.density).toInt()
        }
    }

    private fun loadFredoka(): Typeface {
        return try {
            ResourcesCompat.getFont(context, R.font.fredoka)
        } catch (_: Throwable) {
            Typeface.DEFAULT_BOLD
        } ?: Typeface.DEFAULT_BOLD
    }
}
