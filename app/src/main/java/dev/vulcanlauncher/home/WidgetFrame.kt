package dev.vulcanlauncher.home

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.widget.FrameLayout
import dev.vulcanlauncher.MainActivity
import dev.vulcanlauncher.R
import kotlin.math.abs

/** Wraps a widget so a long-press reaches us even though the widget handles its own touches. */
open class WidgetFrame(context: Context) : FrameLayout(context) {
    private val slop = ViewConfiguration.get(context).scaledTouchSlop
    private var downX = 0f
    private var downY = 0f
    private var fired = false
    private var longPress: Runnable? = null
    /** Where the touch that may become a long-press went down, on screen: the widget takes the DOWN, not us. */
    var downRawY = 0f
        private set

    // In dispatch, not intercept: a touch on a part of the widget no child takes never reaches intercept again after
    // DOWN, so its UP didn't cancel the timer and a plain tap became a failed drag that left the widget hidden (#60).
    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (parent is WidgetStack) return super.dispatchTouchEvent(ev)
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                fired = false
                downX = ev.x
                downY = ev.y
                downRawY = ev.rawY
                (context as MainActivity).let { home ->
                    home.cancelLater(longPress)
                    // Bound to home's lifetime, and only for a frame still on home in a window that has the touch.
                    longPress =
                        home.later(ViewConfiguration.getLongPressTimeout().toLong()) {
                            if (parent != null && isAttachedToWindow && hasWindowFocus()) {
                                fired = true
                                performLongClick()
                            }
                        }
                    // However this touch ends, even unseen here (taken by home's root, or the frame moved away), no
                    // long-press after it.
                    home.whenTouchEnds { cancelPress() }
                }
            }
            MotionEvent.ACTION_MOVE -> if (abs(ev.x - downX) > slop || abs(ev.y - downY) > slop) cancelPress()
            MotionEvent.ACTION_UP,
            MotionEvent.ACTION_CANCEL -> cancelPress()
        }
        // The event that intercepting takes only cancels the widget and never reaches our touch listener: what must
        // happen
        // when a hold is let go goes through whenTouchEnds instead (the Now page's Remove, #105).
        return super.dispatchTouchEvent(ev)
    }

    override fun onInterceptTouchEvent(ev: MotionEvent) = fired

    private fun cancelPress() {
        (context as MainActivity).cancelLater(longPress)
        longPress = null
    }

    // Taken off home mid-press by a render, which moves the frame without a rebuild: its touch ends unseen, so the
    // long-press must not fire when the frame is put back.
    override fun onDetachedFromWindow() {
        cancelPress()
        super.onDetachedFromWindow()
    }
}

/**
 * Widgets stacked in one spot: one shows, and a swipe along the configured axis brings the next, wrapping round.
 * Horizontal mode leaves vertical scrolling to the widget and home screen. Vertical mode uses vertical swipes to
 * change widgets, so it takes priority over a widget's own vertical scrolling. [shown] starts showing; [onFlip] gets
 * the index now shown. [dot] is the page-indicator colour.
 */
class WidgetStack(
    context: Context,
    private val frames: List<View>,
    private var shown: Int,
    private val dot: Int,
    private val vertical: Boolean,
    private val onFlip: (Int) -> Unit,
) : WidgetFrame(context) {
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private val dp = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { setShadowLayer(2 * dp, 0f, 0.75f * dp, 0x4D000000) }
    private var startX = 0f
    private var startY = 0f
    private var dragging = false
    private var anim: ValueAnimator? = null

    /**
     * A vertical stack is itself scrollable in both directions (it wraps around). HomeRoot checks this before
     * claiming a vertical home gesture, so swipes that begin on this stack belong to the widgets, not to actions
     * such as lock-screen or notification shade. Outside the stack, home gestures remain unchanged.
     */
    override fun canScrollVertically(direction: Int): Boolean = vertical && frames.size > 1

    init {
        frames.forEachIndexed { i, f ->
            (f.parent as? ViewGroup)?.removeView(f)
            f.setOnLongClickListener(null)
            f.isLongClickable = false
            f.translationX = 0f
            f.translationY = 0f
            f.visibility = if (i == shown) VISIBLE else INVISIBLE
            addView(f, LayoutParams(-1, -1))
        }
        setWillNotDraw(false)
    }

    /** The active page follows the finger along the configured stack axis. */
    private var offset = 0f
        set(v) {
            field = v
            val n = frames.size
            val next = if (v < 0) (shown + 1) % n else (shown - 1 + n) % n
            val extent = (if (vertical) height else width).coerceAtLeast(1)
            // Keep both widgets inside the stack's viewport. The incoming widget is revealed in place,
            // like a Smart Stack, instead of travelling across the home screen from beyond an edge.
            val progress = (abs(v) / extent.toFloat()).coerceIn(0f, 1f)
            val direction = if (v < 0) 1f else -1f
            val sharedShift = v * 0.12f
            val depth = 14f * dp * (1f - progress) * direction
            frames.forEachIndexed { i, f ->
                if (i == shown) {
                    if (vertical) f.translationY = sharedShift else f.translationX = sharedShift
                    f.alpha = 1f - progress * 0.08f
                    f.scaleX = 1f - progress * 0.025f
                    f.scaleY = 1f - progress * 0.025f
                    f.visibility = VISIBLE
                } else if (i == next && v != 0f) {
                    if (vertical) f.translationY = sharedShift + depth else f.translationX = sharedShift + depth
                    f.alpha = 0.92f + progress * 0.08f
                    f.scaleX = 0.975f + progress * 0.025f
                    f.scaleY = 0.975f + progress * 0.025f
                    f.visibility = VISIBLE
                } else {
                    f.translationX = 0f
                    f.translationY = 0f
                    f.alpha = 1f
                    f.scaleX = 1f
                    f.scaleY = 1f
                    f.visibility = INVISIBLE
                }
            }
        }

    private fun track(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                anim?.end()
                startX = ev.x
                startY = ev.y
                dragging = false
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = ev.x - startX
                val dy = ev.y - startY
                val primary = if (vertical) dy else dx
                val cross = if (vertical) dx else dy
                if (!dragging && abs(primary) > touchSlop && abs(primary) > abs(cross)) {
                    dragging = true
                    if (vertical) startY += if (primary > 0) touchSlop else -touchSlop
                    else startX += if (primary > 0) touchSlop else -touchSlop
                    parent?.requestDisallowInterceptTouchEvent(true)
                }
                if (dragging) offset = if (vertical) ev.y - startY else ev.x - startX
            }
            MotionEvent.ACTION_UP,
            MotionEvent.ACTION_CANCEL ->
                if (dragging) {
                    dragging = false
                    val up = ev.actionMasked == MotionEvent.ACTION_UP
                    if (up) offset = if (vertical) ev.y - startY else ev.x - startX
                    settle(up, flick = up && ev.eventTime - ev.downTime < 250)
                    return true
                }
        }
        return dragging
    }

    override fun onInterceptTouchEvent(ev: MotionEvent) = track(ev) || super.onInterceptTouchEvent(ev)

    @android.annotation.SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(ev: MotionEvent): Boolean {
        track(ev)
        return true
    }

    private fun flipTo(to: Int) {
        anim?.end()
        shown = (to + frames.size) % frames.size
        offset = 0f
        invalidate()
        onFlip(shown)
        announceForAccessibility(context.getString(R.string.page_of, shown + 1, frames.size))
    }

    override fun getAccessibilityClassName(): CharSequence =
        (if (vertical) android.widget.ScrollView::class.java else android.widget.HorizontalScrollView::class.java).name

    override fun onInitializeAccessibilityNodeInfo(info: android.view.accessibility.AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        info.isScrollable = true
        info.addAction(android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD)
        info.addAction(android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD)
    }

    override fun performAccessibilityAction(action: Int, args: android.os.Bundle?): Boolean =
        when (action) {
            android.view.accessibility.AccessibilityNodeInfo.ACTION_SCROLL_FORWARD -> {
                flipTo(shown + 1)
                true
            }
            android.view.accessibility.AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD -> {
                flipTo(shown - 1)
                true
            }
            else -> super.performAccessibilityAction(action, args)
        }

    private fun settle(released: Boolean, flick: Boolean) {
        val dir = if (offset < 0) 1 else -1
        val extent = if (vertical) height else width
        val flip = released && offset != 0f && (flick || abs(offset) > extent / 5f)
        anim?.cancel()
        anim =
            ValueAnimator.ofFloat(offset, if (flip) -dir * extent.toFloat() else 0f).apply {
                duration = 120
                addUpdateListener { offset = it.animatedValue as Float }
                addListener(
                    object : AnimatorListenerAdapter() {
                        override fun onAnimationEnd(a: Animator) {
                            if (anim !== a) return
                            anim = null
                            if (!flip) return
                            shown = (shown + dir + frames.size) % frames.size
                            offset = 0f
                            invalidate()
                            onFlip(shown)
                        }
                    },
                )
                start()
            }
    }

    override fun onDetachedFromWindow() {
        anim?.cancel()
        anim = null
        super.onDetachedFromWindow()
    }

    override fun dispatchDraw(canvas: Canvas) {
        // Never let translated widget content paint over neighbouring home-screen icons.
        val save = canvas.save()
        canvas.clipRect(0, 0, width, height)
        super.dispatchDraw(canvas)
        canvas.restoreToCount(save)
        val r = 3 * dp
        val gap = 10 * dp
        if (vertical) {
            val y0 = height / 2f - (frames.size - 1) * gap / 2
            for (i in frames.indices) {
                paint.color = if (i == shown) dot else dot and 0xFFFFFF or 0x66000000
                canvas.drawCircle(width - r - 2 * dp, y0 + i * gap, r, paint)
            }
        } else {
            val x0 = width / 2f - (frames.size - 1) * gap / 2
            for (i in frames.indices) {
                paint.color = if (i == shown) dot else dot and 0xFFFFFF or 0x66000000
                canvas.drawCircle(x0 + i * gap, height - r - 2 * dp, r, paint)
            }
        }
    }
}
