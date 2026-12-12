        fun tile(icon: String, label: String, onClick: () -> Unit) = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            isFocusable = true
            isClickable = true
            background = tileBg()
            setPadding(dp(10), dp(14), dp(10), dp(14))
            layoutParams = LinearLayout.LayoutParams(0, dp(96), 1f).apply { setMargins(dp(6), dp(6), dp(6), dp(6)) }
            addView(SettingsIcons.view(context, icon))
            addView(TextView(context).apply {
                text = label
                textSize = 12.5f
                gravity = Gravity.CENTER
                maxLines = 2
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
                setPadding(0, dp(6), 0, 0)
            })
            setOnClickListener { onClick() }
        }
