package com.example.mytvplayer

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#111318"))
            setPadding(48, 48, 48, 48)
        }

        val title = TextView(this).apply {
            text = "Emad TV Player"
            textSize = 26f
            setTextColor(Color.parseColor("#F5C469"))
            setPadding(0, 0, 0, 36)
        }
        root.addView(title)

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }

        val items = listOf("البث المباشر", "الأفلام", "المسلسلات", "متابعة")
        items.forEach { label ->
            val card = TextView(this).apply {
                text = label
                textSize = 20f
                gravity = Gravity.CENTER
                setTextColor(Color.WHITE)
                isFocusable = true
                isFocusableInTouchMode = true
                isClickable = true
                background = cardBackground()
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    1f
                ).apply {
                    setMargins(14, 14, 14, 14)
                }
                setOnClickListener {
                    Toast.makeText(this@MainActivity, label, Toast.LENGTH_SHORT).show()
                }
            }
            row.addView(card)
        }

        root.addView(row)
        setContentView(root)
    }

    private fun cardBackground(): StateListDrawable {
        val focused = GradientDrawable().apply {
            cornerRadius = 28f
            setColor(Color.parseColor("#8A5A22"))
            setStroke(6, Color.parseColor("#F5C469"))
        }
        val normal = GradientDrawable().apply {
            cornerRadius = 28f
            setColor(Color.parseColor("#2A241D"))
            setStroke(2, Color.parseColor("#4A3F32"))
        }
        return StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_focused), focused)
            addState(intArrayOf(), normal)
        }
    }
}
