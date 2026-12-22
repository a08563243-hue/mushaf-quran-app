package com.kurdish.mushaf

import android.content.Context
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject
import java.net.URL
import java.util.concurrent.Executors

class SurahActivity : AppCompatActivity() {

    private lateinit var rootLayout: LinearLayout
    private lateinit var tvAyahs: TextView
    private lateinit var tvBismillah: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var btnBookmark: Button
    private lateinit var btnTheme: Button

    private var surahNumber = 1
    private var fontSize = 24f
    private var themeMode = 0 // 0 = Light, 1 = Paper, 2 = Dark
    private val executor = Executors.newSingleThreadExecutor()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_surah)

        surahNumber = intent.getIntExtra("surah_number", 1)
        val surahName = intent.getStringExtra("surah_name") ?: "الفاتحة"

        rootLayout = findViewById(R.id.rootLayout)
        val tvTitle = findViewById<TextView>(R.id.tvTitle)
        tvBismillah = findViewById(R.id.tvBismillah)
        tvAyahs = findViewById(R.id.tvAyahs)
        progressBar = findViewById(R.id.progressBar)
        val btnBack = findViewById<Button>(R.id.btnBack)
        btnBookmark = findViewById(R.id.btnBookmark)
        val btnFontMinus = findViewById<Button>(R.id.btnFontMinus)
        val btnFontPlus = findViewById<Button>(R.id.btnFontPlus)
        btnTheme = findViewById(R.id.btnTheme)

        tvTitle.text = "سورة $surahName"
        if (surahNumber == 1 || surahNumber == 9) {
            tvBismillah.visibility = View.GONE
        }

        val prefs = getSharedPreferences("mushaf_prefs", Context.MODE_PRIVATE)
        fontSize = prefs.getFloat("font_size", 24f)
        themeMode = prefs.getInt("theme_mode", 0)
        tvAyahs.textSize = fontSize
        applyTheme()

        // Save last read and mark for Khatmah
        val readSet = prefs.getStringSet("read_surahs", emptySet())?.toMutableSet() ?: mutableSetOf()
        readSet.add(surahNumber.toString())
        prefs.edit()
            .putInt("last_surah", surahNumber)
            .putStringSet("read_surahs", readSet)
            .apply()

        updateBookmarkIcon()

        btnBack.setOnClickListener { finish() }

        btnBookmark.setOnClickListener {
            val bookmarks = prefs.getStringSet("bookmarks", emptySet())?.toMutableSet() ?: mutableSetOf()
            val key = surahNumber.toString()
            if (bookmarks.contains(key)) {
                bookmarks.remove(key)
            } else {
                bookmarks.add(key)
            }
            prefs.edit().putStringSet("bookmarks", bookmarks).apply()
            updateBookmarkIcon()
        }

        btnFontMinus.setOnClickListener {
            if (fontSize > 16f) {
                fontSize -= 2f
                tvAyahs.textSize = fontSize
                prefs.edit().putFloat("font_size", fontSize).apply()
            }
        }

        btnFontPlus.setOnClickListener {
            if (fontSize < 40f) {
                fontSize += 2f
                tvAyahs.textSize = fontSize
                prefs.edit().putFloat("font_size", fontSize).apply()
            }
        }

        btnTheme.setOnClickListener {
            themeMode = (themeMode + 1) % 3
            prefs.edit().putInt("theme_mode", themeMode).apply()
            applyTheme()
        }

        loadSurahText()
    }

    private fun updateBookmarkIcon() {
        val prefs = getSharedPreferences("mushaf_prefs", Context.MODE_PRIVATE)
        val bookmarks = prefs.getStringSet("bookmarks", emptySet()) ?: emptySet()
        btnBookmark.text = if (bookmarks.contains(surahNumber.toString())) "★" else "☆"
    }

    private fun applyTheme() {
        when (themeMode) {
            0 -> {
                rootLayout.setBackgroundColor(Color.parseColor("#FAF8F2"))
                tvAyahs.setTextColor(Color.parseColor("#1A241E"))
                tvBismillah.setTextColor(Color.parseColor("#1B5E20"))
                btnTheme.text = "ڕووناک"
            }
            1 -> {
                rootLayout.setBackgroundColor(Color.parseColor("#F4EBD0"))
                tvAyahs.setTextColor(Color.parseColor("#3E2F1C"))
                tvBismillah.setTextColor(Color.parseColor("#5C4326"))
                btnTheme.text = "کاغەز"
            }
            else -> {
                rootLayout.setBackgroundColor(Color.parseColor("#121814"))
                tvAyahs.setTextColor(Color.parseColor("#EAE6DC"))
                tvBismillah.setTextColor(Color.parseColor("#C9A227"))
                btnTheme.text = "شەو"
            }
        }
    }

    private fun loadSurahText() {
        val cachePrefs = getSharedPreferences("quran_cache", Context.MODE_PRIVATE)
        val cached = cachePrefs.getString("surah_$surahNumber", null)
        if (!cached.isNullOrEmpty()) {
            tvAyahs.text = cached
            return
        }

        if (surahNumber == 1) {
            val fatihah = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ ﴿١﴾\n" +
                "الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ ﴿٢﴾\n" +
                "الرَّحْمَٰنِ الرَّحِيمِ ﴿٣﴾\n" +
                "مَالِكِ يَوْمِ الدِّينِ ﴿٤﴾\n" +
                "إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ ﴿٥﴾\n" +
                "اهْدِنَا الصِّرَاطَ الْمُسْتَقِيمَ ﴿٦﴾\n" +
                "صِرَاطَ الَّذِينَ أَنْعَمْتَ عَلَيْهِمْ غَيْرِ الْمَغْضُوبِ عَلَيْهِمْ وَلَا الضَّالِّينَ ﴿٧﴾"
            tvAyahs.text = fatihah
            cachePrefs.edit().putString("surah_1", fatihah).apply()
            return
        }

        progressBar.visibility = View.VISIBLE
        tvAyahs.text = getString(R.string.loading)

        executor.execute {
            try {
                val url = URL("https://api.alquran.cloud/v1/surah/$surahNumber/quran-uthmani")
                val jsonText = url.readText()
                val data = JSONObject(jsonText).getJSONObject("data")
                val ayahs = data.getJSONArray("ayahs")
                val builder = StringBuilder()
                for (i in 0 until ayahs.length()) {
                    val ayah = ayahs.getJSONObject(i)
                    val text = ayah.getString("text").replace("بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ ", "")
                    val num = ayah.getInt("numberInSurah")
                    builder.append(text).append(" ﴿").append(num).append("﴾ ")
                }
                val result = builder.toString().trim()
                cachePrefs.edit().putString("surah_$surahNumber", result).apply()
                runOnUiThread {
                    progressBar.visibility = View.GONE
                    tvAyahs.text = result
                }
            } catch (e: Exception) {
                runOnUiThread {
                    progressBar.visibility = View.GONE
                    tvAyahs.text = getString(R.string.error_loading)
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        executor.shutdown()
    }
}
