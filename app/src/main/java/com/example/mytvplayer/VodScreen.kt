package com.example.mytvplayer

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import org.json.JSONObject

data class VodEntry(
    val title: String,
    val group: String,
    val year: String,
    val episodes: List<ChannelItem>
)

class VodScreen(
    context: Context,
    private val screenTitle: String,
    private val isSeries: Boolean,
    rawItems: List<ChannelItem>,
    private val onPlay: (ChannelItem) -> Unit,
    private val onClose: () -> Unit
) : FrameLayout(context) {

    private val entries: List<VodEntry> = buildEntries(rawItems)
    private val backdropImg: ImageView
    private val leftPane: LinearLayout
    private val groupsBox: LinearLayout
    private val gridBox: LinearLayout
    private val gridScroll: ScrollView
    private val countText: TextView
    private val heroTitle = TextView(context)
    private val heroMeta = TextView(context)
    private val heroDesc = TextView(context)
    private val heroGroupLabel = TextView(context)
    private val firstPosterId = View.generateViewId()

    private var sidebarVisible = true
    private var visibleLimit = 14
    private var currentFiltered: List<VodEntry> = emptyList()
    private var selectedGroup = entries.firstOrNull()?.group ?: ""
    private var query = ""
    private val plotCache = HashMap<String, String>()
    private var plotJob: Thread? = null
    init {
        layoutDirection = View.LAYOUT_DIRECTION_LTR
        setBackgroundColor(Color.parseColor("#070D18"))

        val dm = resources.displayMetrics
        val heroW = (dm.widthPixels * 0.54).toInt()
        val heroH = (dm.heightPixels * 0.76).toInt()

        backdropImg = ImageView(context).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            alpha = 0.92f
        }
        addView(backdropImg, LayoutParams(heroW, heroH, Gravity.TOP or Gravity.END))

        val leftFade = View(context).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(
                    Color.parseColor("#FF070D18"),
                    Color.parseColor("#FF070D18"),
                    Color.parseColor("#F2070D18"),
                    Color.parseColor("#99070D18"),
                    Color.TRANSPARENT
                )
            )
        }
        addView(leftFade, LayoutParams(LayoutParams.MATCH_PARENT, heroH + dp(4), Gravity.TOP))

        val bottomFade = View(context).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.BOTTOM_TOP,
                intArrayOf(
                    Color.parseColor("#FF070D18"),
                    Color.parseColor("#FF070D18"),
                    Color.parseColor("#F2070D18"),
                    Color.parseColor("#80070D18"),
                    Color.TRANSPARENT
                )
            )
        }
        addView(bottomFade, LayoutParams(LayoutParams.MATCH_PARENT, (dm.heightPixels * 0.55).toInt(), Gravity.BOTTOM))

        val mainRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(26), dp(14), dp(22), dp(10))
        }
        addView(mainRow, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        leftPane = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(dp(190), LayoutParams.MATCH_PARENT).apply {
                setMargins(0, 0, dp(14), 0)
            }
        }

        val backBtn = TextView(context).apply {
            text = "↩  رجوع"
            textSize = 13f
            gravity = Gravity.CENTER
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            isFocusable = true
            isFocusableInTouchMode = true
            nextFocusRightId = firstPosterId
            val bg = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(Color.parseColor("#801E3A8A"))
            }
            background = bg
            setPadding(dp(10), dp(8), dp(10), dp(8))
            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                setMargins(0, 0, 0, dp(8))
            }
            setOnFocusChangeListener { _, f ->
                bg.setColor(Color.parseColor(if (f) "#FFFFFF" else "#801E3A8A"))
                setTextColor(if (f) Color.parseColor("#070D18") else Color.WHITE)
            }
            setOnClickListener { onClose() }
        }

        groupsBox = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        val groupsScroll = ScrollView(context).apply {
            isFocusable = false
            isVerticalScrollBarEnabled = false
            addView(groupsBox)
            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
        }

        leftPane.addView(backBtn)
        leftPane.addView(groupsScroll)

        val rightPane = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LayoutParams.MATCH_PARENT, 1f)
        }

        val topBar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        }

        val spacer = View(context).apply {
            layoutParams = LinearLayout.LayoutParams(0, 1, 1f)
        }

        val searchBtn = TextView(context).apply {
            text = "🔍"
            textSize = 14f
            gravity = Gravity.CENTER
            isFocusable = true
            isFocusableInTouchMode = true
            nextFocusLeftId = firstPosterId
            nextFocusDownId = firstPosterId
            val bg = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#80162238"))
                setStroke(dp(1), Color.parseColor("#475569"))
            }
            background = bg
            layoutParams = LinearLayout.LayoutParams(dp(32), dp(32)).apply {
                setMargins(0, 0, dp(8), 0)
            }
            setOnFocusChangeListener { _, f ->
                bg.setStroke(dp(2), Color.parseColor(if (f) "#F5C451" else "#475569"))
            }
            setOnClickListener {
                val input = EditText(context).apply {
                    setText(query)
                    hint = "اكتب اسم الفيلم أو المسلسل..."
                    setSingleLine(true)
                }
                AlertDialog.Builder(context)
                    .setTitle("بحث في $screenTitle")
                    .setView(input)
                    .setPositiveButton("بحث") { _, _ ->
                        query = input.text.toString().trim()
                        renderGrid(false, 0)
                    }
                    .setNeutralButton("مسح") { _, _ ->
                        query = ""
                        renderGrid(false, 0)
                    }
                    .setNegativeButton("إلغاء", null)
                    .show()
            }
        }

        countText = TextView(context).apply {
            textSize = 11f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#E2E8F0"))
            setBackgroundColor(Color.parseColor("#66000000"))
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }

        topBar.addView(spacer)
        topBar.addView(searchBtn)
        topBar.addView(countText)

        heroTitle.apply {
            textSize = 21f
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            gravity = Gravity.START
            textAlignment = View.TEXT_ALIGNMENT_VIEW_START
            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                setMargins(0, 0, dp(160), dp(3))
            }
        }

        heroMeta.apply {
            textSize = 12.5f
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#F5C451"))
            gravity = Gravity.START
            textAlignment = View.TEXT_ALIGNMENT_VIEW_START
            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                setMargins(0, 0, dp(160), dp(4))
            }
        }

        heroDesc.apply {
            textSize = 11.5f
            maxLines = 4
            ellipsize = TextUtils.TruncateAt.END
            setTextColor(Color.parseColor("#CBD5E1"))
            gravity = Gravity.START
            textAlignment = View.TEXT_ALIGNMENT_VIEW_START
            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f).apply {
                setMargins(0, 0, dp(220), dp(4))
            }
        }

        heroGroupLabel.apply {
            textSize = 13f
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            gravity = Gravity.START
            textAlignment = View.TEXT_ALIGNMENT_VIEW_START
            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                setMargins(0, 0, 0, dp(6))
            }
        }

        gridBox = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        gridScroll = ScrollView(context).apply {
            isFocusable = false
            isVerticalScrollBarEnabled = false
            addView(gridBox)
            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(148))
        }

        rightPane.addView(topBar)
        rightPane.addView(heroTitle)
        rightPane.addView(heroMeta)
        rightPane.addView(heroDesc)
        rightPane.addView(heroGroupLabel)
        rightPane.addView(gridScroll)

        mainRow.addView(leftPane)
        mainRow.addView(rightPane)

        renderGroups()
        renderGrid(false, 0)
        post { groupsBox.getChildAt(0)?.requestFocus() }
    }

    private fun setSidebarExpanded(expand: Boolean, focusPosterIdx: Int = -1) {
        if (sidebarVisible == expand) return
        sidebarVisible = expand
        leftPane.visibility = if (expand) VISIBLE else GONE
        renderGrid(focusPosterIdx >= 0, focusPosterIdx)
    }

    private fun renderGroups() {
        groupsBox.removeAllViews()
        val groups = entries.map { it.group }.distinct()
        groups.forEach { grp ->
            val count = entries.count { it.group == grp }
            val active = grp == selectedGroup
            val bg = GradientDrawable().apply {
                cornerRadius = dp(8).toFloat()
                setColor(Color.parseColor(if (active) "#33FFFFFF" else "#00000000"))
            }
            groupsBox.addView(TextView(context).apply {
                text = "$grp ($count)"
                textSize = 12.5f
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                setTypeface(null, if (active) Typeface.BOLD else Typeface.NORMAL)
                setTextColor(if (active) Color.parseColor("#F5C451") else Color.parseColor("#E2E8F0"))
                isFocusable = true
                isFocusableInTouchMode = true
                nextFocusRightId = firstPosterId
                background = bg
                setPadding(dp(10), dp(8), dp(10), dp(8))
                layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                    setMargins(0, 0, 0, dp(3))
                }
                setOnFocusChangeListener { _, f ->
                    if (f) {
                        bg.setColor(Color.WHITE)
                        setTextColor(Color.parseColor("#070D18"))
                    } else {
                        bg.setColor(Color.parseColor(if (active) "#33FFFFFF" else "#00000000"))
                        setTextColor(if (active) Color.parseColor("#F5C451") else Color.parseColor("#E2E8F0"))
                    }
                }
                setOnKeyListener { _, keyCode, event ->
                    if (event.action == KeyEvent.ACTION_DOWN && keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) {
                        setSidebarExpanded(false, 0)
                        true
                    } else false
                }
                setOnClickListener {
                    selectedGroup = grp
                    query = ""
                    renderGroups()
                    setSidebarExpanded(false, 0)
                }
            })
        }
    }

    private fun renderGrid(requestPosterFocus: Boolean, targetIdx: Int = 0) {
        gridBox.removeAllViews()
        currentFiltered = entries.filter {
            (query.isNotBlank() || it.group == selectedGroup) &&
                (query.isBlank() || it.title.contains(query, ignoreCase = true))
        }
        visibleLimit = (targetIdx + 14).coerceAtLeast(14)

        heroGroupLabel.text = if (query.isNotBlank()) "نتائج البحث: $query" else selectedGroup
        val safeIdx = targetIdx.coerceIn(0, (currentFiltered.size - 1).coerceAtLeast(0))
        countText.text = "${if (currentFiltered.isEmpty()) 0 else safeIdx + 1} / ${currentFiltered.size}"
        currentFiltered.getOrNull(safeIdx)?.let { showHero(it, safeIdx + 1, currentFiltered.size) }

        appendRows(0, visibleLimit, requestPosterFocus, safeIdx)
    }

    private fun appendRows(fromIdx: Int, toIdx: Int, requestPosterFocus: Boolean, safeIdx: Int) {
        val slice = currentFiltered.subList(
            fromIdx.coerceAtMost(currentFiltered.size),
            toIdx.coerceAtMost(currentFiltered.size)
        )
        if (slice.isEmpty()) return

        val cols = if (sidebarVisible) 5 else 7
        var targetCard: View? = null

        slice.chunked(cols).forEachIndexed { localRowIdx, rowEntries ->
            val rowIdx = (fromIdx / cols) + localRowIdx
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                    setMargins(0, 0, 0, dp(10))
                }
            }
            for (i in 0 until cols) {
                val entry = rowEntries.getOrNull(i)
                if (entry != null) {
                    val zeroIdx = rowIdx * cols + i
                    val card = posterCard(entry, zeroIdx, currentFiltered.size, i == 0)
                    if (zeroIdx == 0) card.id = firstPosterId
                    if (zeroIdx == safeIdx) targetCard = card
                    row.addView(card)
                } else {
                    row.addView(View(context).apply {
                        layoutParams = LinearLayout.LayoutParams(0, dp(140), 1f).apply {
                            setMargins(dp(4), 0, dp(4), 0)
                        }
                    })
                }
            }
            gridBox.addView(row)
        }

        if (requestPosterFocus && targetCard != null) {
            post { targetCard?.requestFocus() }
        }
    }

    private fun posterCard(entry: VodEntry, zeroIdx: Int, total: Int, isFirstCol: Boolean): FrameLayout {
        return FrameLayout(context).apply {
            isFocusable = true
            isFocusableInTouchMode = true
            val border = GradientDrawable().apply {
                cornerRadius = dp(8).toFloat()
                setColor(Color.parseColor("#121C2E"))
                setStroke(dp(2), Color.parseColor("#33FFFFFF"))
            }
            background = border
            setPadding(dp(2), dp(2), dp(2), dp(2))
            layoutParams = LinearLayout.LayoutParams(0, dp(140), 1f).apply {
                setMargins(dp(4), 0, dp(4), 0)
            }

            val poster = ImageView(context).apply {
                scaleType = ImageView.ScaleType.FIT_XY
            }
            val fallbackTitle = TextView(context).apply {
                text = entry.title
                textSize = 11f
                maxLines = 3
                ellipsize = TextUtils.TruncateAt.END
                gravity = Gravity.CENTER
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#CBD5E1"))
                setPadding(dp(6), dp(6), dp(6), dp(6))
                visibility = GONE
            }

            addView(fallbackTitle, LayoutParams(-1, -1))
            addView(poster, LayoutParams(-1, -1))

            PosterLoader.load(entry.episodes.first().logo, poster) {
                fallbackTitle.visibility = VISIBLE
            }

            setOnFocusChangeListener { _, hasFocus ->
                if (hasFocus) {
                    border.setStroke(dp(3), Color.parseColor("#F5C451"))
                    scaleX = 1.04f
                    scaleY = 1.04f
                    showHero(entry, zeroIdx + 1, total)
                    if (sidebarVisible) {
                        setSidebarExpanded(false, zeroIdx)
                    } else if (zeroIdx >= visibleLimit - 7 && visibleLimit < currentFiltered.size) {
                        val oldLimit = visibleLimit
                        visibleLimit += 14
                        appendRows(oldLimit, visibleLimit, false, zeroIdx)
                    }
                } else {
                    border.setStroke(dp(2), Color.parseColor("#33FFFFFF"))
                    scaleX = 1f
                    scaleY = 1f
                }
            }

            setOnKeyListener { _, keyCode, event ->
                if (event.action == KeyEvent.ACTION_DOWN && keyCode == KeyEvent.KEYCODE_DPAD_LEFT && isFirstCol && !sidebarVisible) {
                    setSidebarExpanded(true, -1)
                    post {
                        val activeIdx = entries.map { it.group }.distinct().indexOf(selectedGroup).coerceAtLeast(0)
                        groupsBox.getChildAt(activeIdx)?.requestFocus()
                    }
                    true
                } else false
            }

            setOnClickListener {
                SeriesOverlay.show(context, entry, isSeries, onPlay)
            }
        }
    }

    private fun showHero(entry: VodEntry, index: Int, total: Int) {
        countText.text = "$index / $total"
        heroTitle.text = entry.title
        val details = mutableListOf<String>()
        details.add("★★★★★")
        if (entry.year.isNotBlank()) details.add(entry.year)
        if (isSeries) details.add("${entry.episodes.size} حلقة")
        details.add(entry.group)
        heroMeta.text = details.joinToString("  •  ")

        val cachedPlot = plotCache[entry.title]
        if (cachedPlot != null) {
            heroDesc.text = cachedPlot
        } else {
            val fallback = if (isSeries) {
                "مسلسل من قسم ${entry.group} • يضم ${entry.episodes.size} حلقة متوفرة للمشاهدة بجودة عالية."
            } else {
                "فيلم سينمائي من باقة ${entry.group}${if (entry.year.isNotBlank()) " إنتاج عام ${entry.year}" else ""} • اضغط OK للمشاهدة أو عرض التفاصيل."
            }
            heroDesc.text = fallback
            fetchAutoPlot(entry.title, fallback)
        }

        val logo = entry.episodes.first().logo
        if (logo.isNotBlank()) {
            PosterLoader.load(logo, backdropImg) {}
        } else {
            backdropImg.setImageDrawable(null)
        }
    }

        private fun fetchAutoPlot(rawTitle: String, fallback: String) {
        plotJob?.interrupt()
        val cleanName = rawTitle
            .replace(Regex("(?i)^[A-Z]{2,4}\\s*[:|\\-]\\s*"), "")
            .replace(Regex("\\(\\d{4}\\)|\\[.*?\\]|\\|.*"), "")
            .replace(Regex("(?i)\\b(4K|FHD|HD|SD|1080p|720p|WEB-DL|BluRay|مترجم|مدبلج|حصري|كامل|فيلم|مسلسل)\\b"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (cleanName.length < 2) return
        heroDesc.text = "جاري البحث عن قصة: $cleanName ..."
        plotJob = Thread {
            try {
                Thread.sleep(300)
                val lang = if (cleanName.contains(Regex("[\\u0600-\\u06FF]"))) "ar" else "en"
                val suffix = if (isSeries) " مسلسل" else " فيلم"
                val searchQ = URLEncoder.encode(if (lang == "ar") "$cleanName$suffix" else cleanName, "UTF-8")
                val searchUrl = URL("https://$lang.wikipedia.org/w/api.php?action=query&list=search&srsearch=$searchQ&srlimit=1&format=json")
                val sConn = (searchUrl.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 3500
                    readTimeout = 3500
                    setRequestProperty("User-Agent", "MyTvPlayer/1.0")
                }
                if (sConn.responseCode == 200) {
                    val sJson = JSONObject(sConn.inputStream.bufferedReader().readText())
                    val arr = sJson.optJSONObject("query")?.optJSONArray("search")
                    if (arr != null && arr.length() > 0) {
                        val pageTitle = arr.getJSONObject(0).optString("title", "")
                        if (pageTitle.isNotBlank()) {
                            val encodedTitle = URLEncoder.encode(pageTitle.replace(" ", "_"), "UTF-8")
                            val sumUrl = URL("https://$lang.wikipedia.org/api/rest_v1/page/summary/$encodedTitle")
                            val sumConn = (sumUrl.openConnection() as HttpURLConnection).apply {
                                connectTimeout = 3500
                                readTimeout = 3500
                                setRequestProperty("User-Agent", "MyTvPlayer/1.0")
                            }
                            if (sumConn.responseCode == 200) {
                                val sumJson = JSONObject(sumConn.inputStream.bufferedReader().readText())
                                val extract = sumJson.optString("extract", "").trim()
                                if (extract.length > 25) {
                                    plotCache[rawTitle] = extract
                                    post {
                                        if (heroTitle.text.toString() == rawTitle) {
                                            heroDesc.text = extract
                                        }
                                    }
                                    return@Thread
                                }
                            }
                        }
                    }
                }
                plotCache[rawTitle] = fallback
                post {
                    if (heroTitle.text.toString() == rawTitle) {
                        heroDesc.text = fallback
                    }
                }
            } catch (_: Exception) {
            }
        }.apply { start() }
    }


    private fun buildEntries(items: List<ChannelItem>): List<VodEntry> {
        if (!isSeries) {
            return items.map { item ->
                val yr = Regex("\\((19\\d{2}|20\\d{2})\\)").find(item.name)?.groupValues?.get(1) ?: ""
                VodEntry(item.name, item.group, yr, listOf(item))
            }
        }
        val grouped = LinkedHashMap<String, MutableList<ChannelItem>>()
        items.forEach { item ->
            val clean = item.name.replace(Regex("(?i)\\s*(S\\d+\\s*E\\d+|E\\d+|EP\\s*\\d+|الحلقة\\s*\\d+|موسم\\s*\\d+).*"), "").trim()
                .ifBlank { item.name }
            grouped.getOrPut("${item.group}::$clean") { mutableListOf() }.add(item)
        }
        return grouped.values.map { eps ->
            val first = eps.first()
            val cleanTitle = first.name.replace(Regex("(?i)\\s*(S\\d+\\s*E\\d+|E\\d+|EP\\s*\\d+|الحلقة\\s*\\d+|موسم\\s*\\d+).*"), "").trim()
                .ifBlank { first.name }
            VodEntry(cleanTitle, first.group, "", eps)
        }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}
