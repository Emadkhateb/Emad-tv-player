package com.example.mytvplayer

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

object OptionPickerOverlay {
    fun show(
        context: Context,
        title: String,
        options: List<Pair<String, String>>,
        selectedKey: String,
        cols: Int = 5,
        onPick: (String) -> Unit
    ) {
        fun dp(v: Int) = (v * context.resources.displayMetrics.density).toInt()
        fun dpf(v: Float) = v * context.resources.displayMetrics.density

        val dialog = Dialog(context, android.R.style.Theme_Black_NoTitleBar_Fullscreen)

        fun cardBg(focused: Boolean) = GradientDrawable().apply {
            cornerRadius = dpf(10f)
            setColor(Color.parseColor(if (focused) "#FFFFFF" else "#7364748B"))
            setStroke(dp(if (focused) 2 else 1), Color.parseColor(if (focused) "#FFFFFF" else "#94A3B8"))
        }

        fun checkBg(checked: Boolean, focused: Boolean) = GradientDrawable().apply {
            cornerRadius = dpf(3f)
            setColor(if (checked) Color.parseColor("#E11D48") else Color.TRANSPARENT)
            setStroke(dp(2), Color.parseColor(if (checked) "#E11D48" else if (focused) "#64748B" else "#F43F5E"))
        }

        fun card(key: String, label: String): FrameLayout {
            val checked = key == selectedKey
            val titleTv = TextView(context).apply {
                text = label
                textSize = 13.5f
                gravity = Gravity.CENTER
                maxLines = 2
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
            }
            val box = TextView(context).apply {
                text = if (checked) "✓" else ""
                textSize = 10f
                gravity = Gravity.CENTER
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
                background = checkBg(checked, false)
            }
            return FrameLayout(context).apply {
                isFocusable = true
                isClickable = true
                background = cardBg(false)
                layoutParams = LinearLayout.LayoutParams(0, dp(96), 1f).apply { setMargins(dp(7), dp(7), dp(7), dp(7)) }
                addView(titleTv, FrameLayout.LayoutParams(-1, -1).apply { setMargins(dp(10), dp(10), dp(10), dp(18)) })
                addView(box, FrameLayout.LayoutParams(dp(18), dp(18), Gravity.BOTTOM or Gravity.END).apply {
                    setMargins(0, 0, dp(10), dp(10))
                })
                setOnFocusChangeListener { _, hasFocus ->
                    background = cardBg(hasFocus)
                    titleTv.setTextColor(if (hasFocus) Color.parseColor("#0F172A") else Color.WHITE)
                    box.background = checkBg(checked, hasFocus)
                }
                setOnClickListener {
                    dialog.dismiss()
                    onPick(key)
                }
            }
        }

        val grid = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(26), dp(22), dp(26), dp(26))
            addView(TextView(context).apply {
                text = title
                textSize = 21f
                gravity = Gravity.CENTER
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
                setPadding(0, 0, 0, dp(18))
            })
        }

        options.chunked(cols).forEach { chunk ->
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutDirection = View.LAYOUT_DIRECTION_LTR
            }
            chunk.forEach { (k, label) -> row.addView(card(k, label)) }
            repeat(cols - chunk.size) {
                row.addView(View(context).apply {
                    layoutParams = LinearLayout.LayoutParams(0, dp(96), 1f).apply { setMargins(dp(7), dp(7), dp(7), dp(7)) }
                })
            }
            grid.addView(row)
        }

        dialog.setContentView(ScrollView(context).apply {
            isFillViewport = true
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.parseColor("#0B1120"), Color.parseColor("#1E293B"))
            )
            addView(grid)
        })
        dialog.show()
    }
}
