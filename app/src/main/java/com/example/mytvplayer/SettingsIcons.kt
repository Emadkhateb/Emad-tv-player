package com.example.mytvplayer

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View

object SettingsIcons {
    fun view(context: Context, kind: String, sizeDp: Int = 34): View {
        val px = (sizeDp * context.resources.displayMetrics.density).toInt()
        return object : View(context) {
            private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                style = Paint.Style.STROKE
                strokeWidth = 2f * context.resources.displayMetrics.density
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }

            override fun onDraw(c: Canvas) {
                val w = width.toFloat()
                val h = height.toFloat()
                val cx = w / 2f
                val cy = h / 2f
                val r = minOf(w, h) * 0.34f
                when (kind) {
                    "lang" -> {
                        c.drawCircle(cx, cy, r, p)
                        c.drawOval(RectF(cx - r * 0.48f, cy - r, cx + r * 0.48f, cy + r), p)
                        c.drawLine(cx - r, cy, cx + r, cy, p)
                    }
                    "update" -> {
                        c.drawArc(RectF(cx - r, cy - r, cx + r, cy + r), -55f, 295f, false, p)
                        c.drawLine(cx - r * 0.35f, cy + r * 0.05f, cx - r * 0.05f, cy + r * 0.35f, p)
                        c.drawLine(cx - r * 0.05f, cy + r * 0.35f, cx + r * 0.4f, cy - r * 0.25f, p)
                    }
                    "lock" -> {
                        c.drawArc(RectF(cx - r * 0.45f, cy - r, cx + r * 0.45f, cy), 180f, 180f, false, p)
                        c.drawRoundRect(RectF(cx - r * 0.72f, cy - r * 0.1f, cx + r * 0.72f, cy + r * 0.9f), 6f, 6f, p)
                    }
                    "xtream" -> {
                        c.drawCircle(cx - r * 0.35f, cy, r * 0.42f, p)
                        c.drawLine(cx + r * 0.07f, cy, cx + r * 0.95f, cy, p)
                        c.drawLine(cx + r * 0.65f, cy, cx + r * 0.65f, cy + r * 0.38f, p)
                        c.drawLine(cx + r * 0.92f, cy, cx + r * 0.92f, cy + r * 0.38f, p)
                    }
                    "m3u" -> {
                        c.drawRoundRect(RectF(cx - r, cy - r * 0.65f, cx + r, cy + r * 0.65f), 8f, 8f, p)
                        c.drawLine(cx - r * 0.45f, cy + r * 0.95f, cx + r * 0.45f, cy + r * 0.95f, p)
                    }
                    "player" -> {
                        c.drawCircle(cx, cy, r, p)
                        val tri = Path().apply {
                            moveTo(cx - r * 0.24f, cy - r * 0.42f)
                            lineTo(cx + r * 0.48f, cy)
                            lineTo(cx - r * 0.24f, cy + r * 0.42f)
                            close()
                        }
                        c.drawPath(tri, p)
                    }
                    "trash" -> {
                        c.drawLine(cx - r * 0.85f, cy - r * 0.55f, cx + r * 0.85f, cy - r * 0.55f, p)
                        c.drawRect(RectF(cx - r * 0.35f, cy - r * 0.9f, cx + r * 0.35f, cy - r * 0.55f), p)
                        c.drawRect(RectF(cx - r * 0.62f, cy - r * 0.55f, cx + r * 0.62f, cy + r * 0.88f), p)
                    }
                    "info" -> {
                        c.drawRoundRect(RectF(cx - r * 0.8f, cy - r * 0.8f, cx + r * 0.8f, cy + r * 0.8f), 8f, 8f, p)
                        c.drawLine(cx, cy - r * 0.08f, cx, cy + r * 0.48f, p)
                        c.drawPoint(cx, cy - r * 0.4f, p)
                    }
                    "boot" -> {
                        val bolt = Path().apply {
                            moveTo(cx + r * 0.15f, cy - r)
                            lineTo(cx - r * 0.45f, cy + r * 0.05f)
                            lineTo(cx + r * 0.05f, cy + r * 0.05f)
                            lineTo(cx - r * 0.15f, cy + r)
                            lineTo(cx + r * 0.48f, cy - r * 0.08f)
                            lineTo(cx - r * 0.02f, cy - r * 0.08f)
                            close()
                        }
                        c.drawPath(bolt, p)
                    }
                    "strategy" -> {
                        c.drawRect(RectF(cx - r * 0.82f, cy - r * 0.82f, cx + r * 0.82f, cy + r * 0.82f), p)
                        c.drawLine(cx - r * 0.82f, cy - r * 0.25f, cx + r * 0.82f, cy - r * 0.25f, p)
                        c.drawLine(cx, cy - r * 0.25f, cx, cy + r * 0.82f, p)
                    }
                    "wall" -> {
                        c.drawRoundRect(RectF(cx - r * 0.9f, cy - r * 0.7f, cx + r * 0.9f, cy + r * 0.7f), 6f, 6f, p)
                        c.drawLine(cx - r * 0.7f, cy + r * 0.45f, cx - r * 0.1f, cy - r * 0.1f, p)
                        c.drawLine(cx - r * 0.1f, cy - r * 0.1f, cx + r * 0.35f, cy + r * 0.3f, p)
                        c.drawLine(cx + r * 0.35f, cy + r * 0.3f, cx + r * 0.7f, cy - r * 0.05f, p)
                    }
                    "close" -> {
                        c.drawLine(cx - r * 0.65f, cy - r * 0.65f, cx + r * 0.65f, cy + r * 0.65f, p)
                        c.drawLine(cx + r * 0.65f, cy - r * 0.65f, cx - r * 0.65f, cy + r * 0.65f, p)
                    }
                    "gear" -> {
                        c.drawCircle(cx, cy, r * 0.48f, p)
                        for (a in 0 until 360 step 45) {
                            val rad = Math.toRadians(a.toDouble())
                            c.drawLine(
                                cx + (r * 0.58f * Math.cos(rad)).toFloat(),
                                cy + (r * 0.58f * Math.sin(rad)).toFloat(),
                                cx + (r * 0.92f * Math.cos(rad)).toFloat(),
                                cy + (r * 0.92f * Math.sin(rad)).toFloat(),
                                p
                            )
                        }
                    }
                    else -> {
                        c.drawLine(cx - r * 0.7f, cy - r * 0.45f, cx + r * 0.7f, cy - r * 0.45f, p)
                        c.drawLine(cx - r * 0.7f, cy, cx + r * 0.7f, cy, p)
                        c.drawLine(cx - r * 0.7f, cy + r * 0.45f, cx + r * 0.7f, cy + r * 0.45f, p)
                    }
                }
            }
        }.apply { layoutParams = android.widget.LinearLayout.LayoutParams(px, px) }
    }
}
