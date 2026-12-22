package com.kurdish.mushaf

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject
import java.util.concurrent.Executors

data class AyahItem(
    val numberInSurah: Int,
    val globalNumber: Int,
    val text: String,
    val juz: Int,
    val page: Int
)

class SurahActivity : AppCompatActivity() {

    private lateinit var rootLayout: FrameLayout
    private lateinit var tvSurahHeader: TextView
    private lateinit var tvJuzHeader: TextView
    private lateinit var tvBismillah: TextView
    private lateinit var tvAyahs: TextView
    private lateinit var tvPageNumber: TextView
    private lateinit var tvRepeatStatus: TextView
    private lateinit var playerContainer: LinearLayout
    private lateinit var btnBookmark: TextView
    private lateinit var btnPlayPause: TextView
    private lateinit var btnRepeat: TextView
    private lateinit var btnSpeed: TextView
    private lateinit var btnReciter: TextView

    private var surahNumber = 1
    private var surahName = "الفاتحة"
    private var fontSize = 24f
    private var themeMode = 0 // 0 = Light, 1 = Paper, 2 = Dark
    private var ayahsList: List<AyahItem> = emptyList()
    private var currentAyahIndex = 0

    // Repeat state: -1 means infinite
    private var repeatTarget = 3
    private var repeatCurrent = 0

    // Audio state
    private var mediaPlayer: MediaPlayer? = null
    private var isPlaying = false
    private var playbackSpeed = 1.0f
    private val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f)
    private var speedIndex = 1

    private val reciters = listOf(
        "مشاري العفاسي" to "ar.alafasy",
        "عبد الباسط عبد الصمد" to "ar.abdulbasitmurattal",
        "محمود خليل الحصري" to "ar.husary",
        "محمد صديق المنشاوي" to "ar.minshawi"
    )
    private var reciterIndex = 0

    private val executor = Executors.newSingleThreadExecutor()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_surah)

        surahNumber = intent.getIntExtra("surah_number", 1)
        surahName = intent.getStringExtra("surah_name") ?: "الفاتحة"

        rootLayout = findViewById(R.id.rootLayout)
        tvSurahHeader = findViewById(R.id.tvSurahHeader)
        tvJuzHeader = findViewById(R.id.tvJuzHeader)
        tvBismillah = findViewById(R.id.tvBismillah)
        tvAyahs = findViewById(R.id.tvAyahs)
        tvPageNumber = findViewById(R.id.tvPageNumber)
        tvRepeatStatus = findViewById(R.id.tvRepeatStatus)
        playerContainer = findViewById(R.id.playerContainer)
        btnBookmark = findViewById(R.id.btnBookmark)
        btnPlayPause = findViewById(R.id.btnPlayPause)
        btnRepeat = findViewById(R.id.btnRepeat)
        btnSpeed = findViewById(R.id.btnSpeed)
        btnReciter = findViewById(R.id.btnReciter)

        val btnTopSearch = findViewById<TextView>(R.id.btnTopSearch)
        val btnTopMenu = findViewById<TextView>(R.id.btnTopMenu)
        val btnModePill = findViewById<TextView>(R.id.btnModePill)
        val btnClosePlayer = findViewById<TextView>(R.id.btnClosePlayer)
        val btnCollapsePlayer = findViewById<TextView>(R.id.btnCollapsePlayer)
        val btnTogglePlayer = findViewById<TextView>(R.id.btnTogglePlayer)
        val btnFont = findViewById<TextView>(R.id.btnFont)
        val btnPrevAyah = findViewById<TextView>(R.id.btnPrevAyah)
        val btnNextAyah = findViewById<TextView>(R.id.btnNextAyah)

        tvSurahHeader.text = "سُورَةُ $surahName"
        if (surahNumber == 1 || surahNumber == 9) {
            tvBismillah.visibility = View.GONE
        }

        val prefs = getSharedPreferences("mushaf_prefs", Context.MODE_PRIVATE)
        fontSize = prefs.getFloat("font_size", 24f)
        themeMode = prefs.getInt("theme_mode", 0)
        repeatTarget = prefs.getInt("repeat_target", 3)
        tvAyahs.textSize = fontSize
        updateRepeatLabel()
        applyTheme()

        // Mark surah read for Khatmah and save last read
        val readSet = prefs.getStringSet("read_surahs", emptySet())?.toMutableSet() ?: mutableSetOf()
        readSet.add(surahNumber.toString())
        prefs.edit()
            .putInt("last_surah", surahNumber)
            .putStringSet("read_surahs", readSet)
            .apply()

        updateBookmarkIcon()

        btnTopSearch.setOnClickListener { finish() }
        btnTopMenu.setOnClickListener { finish() }

        btnModePill.setOnClickListener {
            themeMode = (themeMode + 1) % 3
            prefs.edit().putInt("theme_mode", themeMode).apply()
            applyTheme()
        }

        btnBookmark.setOnClickListener {
            val bookmarks = prefs.getStringSet("bookmarks", emptySet())?.toMutableSet() ?: mutableSetOf()
            val key = surahNumber.toString()
            if (bookmarks.contains(key)) bookmarks.remove(key) else bookmarks.add(key)
            prefs.edit().putStringSet("bookmarks", bookmarks).apply()
            updateBookmarkIcon()
        }

        btnFont.setOnClickListener {
            fontSize = if (fontSize >= 34f) 20f else fontSize + 3f
            tvAyahs.textSize = fontSize
            prefs.edit().putFloat("font_size", fontSize).apply()
        }

        btnClosePlayer.setOnClickListener {
            stopAudio()
            playerContainer.visibility = View.GONE
        }

        btnCollapsePlayer.setOnClickListener {
            playerContainer.visibility = View.GONE
        }

        btnTogglePlayer.setOnClickListener {
            playerContainer.visibility = if (playerContainer.visibility == View.VISIBLE) View.GONE else View.VISIBLE
        }

        btnReciter.setOnClickListener {
            val names = reciters.map { it.first }.toTypedArray()
            AlertDialog.Builder(this)
                .setTitle("قاری هەڵبژێرە")
                .setItems(names) { _, which ->
                    reciterIndex = which
                    btnReciter.text = "▾ ${reciters[which].first}"
                    if (isPlaying) playCurrentAyah()
                }
                .show()
        }

        btnSpeed.setOnClickListener {
            speedIndex = (speedIndex + 1) % speeds.size
            playbackSpeed = speeds[speedIndex]
            btnSpeed.text = "${playbackSpeed}x"
            applyPlaybackSpeed()
        }

        btnRepeat.setOnClickListener {
            showRepeatDialog()
        }

        btnPrevAyah.setOnClickListener {
            if (ayahsList.isNotEmpty() && currentAyahIndex > 0) {
                currentAyahIndex--
                repeatCurrent = 0
                renderAyahs()
                if (isPlaying) playCurrentAyah()
            }
        }

        btnNextAyah.setOnClickListener {
            if (ayahsList.isNotEmpty() && currentAyahIndex < ayahsList.size - 1) {
                currentAyahIndex++
                repeatCurrent = 0
                renderAyahs()
                if (isPlaying) playCurrentAyah()
            }
        }

        btnPlayPause.setOnClickListener {
            if (isPlaying) {
                stopAudio()
            } else {
                repeatCurrent = 0
                playCurrentAyah()
            }
        }

        loadOfflineSurah()
    }

    private fun showRepeatDialog() {
        val options = arrayOf(
            "1 جار (بێ دووبارەکردنەوە)",
            "2 جار",
            "3 جار",
            "5 جار",
            "7 جار",
            "10 جار",
            "20 جار",
            "بێسنوور (∞)",
            "ژمارەیەکی تایبەت بنووسە..."
        )
        AlertDialog.Builder(this)
            .setTitle("دووبارەکردنەوەی ئایەت")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> setRepeatTarget(1)
                    1 -> setRepeatTarget(2)
                    2 -> setRepeatTarget(3)
                    3 -> setRepeatTarget(5)
                    4 -> setRepeatTarget(7)
                    5 -> setRepeatTarget(10)
                    6 -> setRepeatTarget(20)
                    7 -> setRepeatTarget(-1)
                    8 -> showCustomRepeatDialog()
                }
            }
            .show()
    }

    private fun showCustomRepeatDialog() {
        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            hint = "بۆ نموونە: 15 یان 50"
        }
        AlertDialog.Builder(this)
            .setTitle("ژمارەی دووبارەکردنەوە")
            .setView(input)
            .setPositiveButton("باشە") { _, _ ->
                val value = input.text.toString().toIntOrNull()
                if (value != null && value > 0) {
                    setRepeatTarget(value)
                }
            }
            .setNegativeButton("پاشگەزبوونەوە", null)
            .show()
    }

    private fun setRepeatTarget(target: Int) {
        repeatTarget = target
        repeatCurrent = 0
        getSharedPreferences("mushaf_prefs", Context.MODE_PRIVATE)
            .edit()
            .putInt("repeat_target", target)
            .apply()
        updateRepeatLabel()
    }

    private fun updateRepeatLabel() {
        btnRepeat.text = if (repeatTarget == -1) "↻ ∞" else "↻ $repeatTarget"
        tvRepeatStatus.text = if (repeatTarget == -1) {
            "دووبارەکردنەوە: ∞"
        } else {
            "دووبارەکردنەوە: ${repeatCurrent + 1}/$repeatTarget"
        }
    }

    private fun loadOfflineSurah() {
        executor.execute {
            try {
                val jsonText = assets.open("quran_uthmani.json").bufferedReader().use { it.readText() }
                val surahs = JSONObject(jsonText).getJSONObject("data").getJSONArray("surahs")
                val surahObj = surahs.getJSONObject(surahNumber - 1)
                val ayahs = surahObj.getJSONArray("ayahs")
                val loaded = mutableListOf<AyahItem>()
                for (i in 0 until ayahs.length()) {
                    val obj = ayahs.getJSONObject(i)
                    val rawText = obj.getString("text")
                    val cleanText = if (surahNumber != 1 && i == 0) {
                        rawText.replace("بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ ", "")
                    } else {
                        rawText
                    }
                    loaded.add(
                        AyahItem(
                            numberInSurah = obj.getInt("numberInSurah"),
                            globalNumber = obj.getInt("number"),
                            text = cleanText,
                            juz = obj.getInt("juz"),
                            page = obj.getInt("page")
                        )
                    )
                }
                runOnUiThread {
                    ayahsList = loaded
                    renderAyahs()
                }
            } catch (e: Exception) {
                runOnUiThread {
                    tvAyahs.text = getString(R.string.error_loading)
                }
            }
        }
    }

    private fun renderAyahs() {
        if (ayahsList.isEmpty()) return
        val current = ayahsList[currentAyahIndex]
        tvJuzHeader.text = "الجزء ${current.juz}"
        tvPageNumber.text = current.page.toString()

        val ssb = SpannableStringBuilder()
        val highlightColor = Color.parseColor("#E3F2FA")
        val markerColor = Color.parseColor("#0B699E")

        for (i in ayahsList.indices) {
            val ayah = ayahsList[i]
            val start = ssb.length
            ssb.append(ayah.text).append(" ")
            val markerStart = ssb.length
            ssb.append("﴿").append(ayah.numberInSurah.toString()).append("﴾ ")
            val end = ssb.length

            ssb.setSpan(
                ForegroundColorSpan(markerColor),
                markerStart,
                end,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )

            if (i == currentAyahIndex) {
                ssb.setSpan(
                    BackgroundColorSpan(highlightColor),
                    start,
                    end,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
        }
        tvAyahs.text = ssb
    }

    private fun playCurrentAyah() {
        if (ayahsList.isEmpty()) return
        val ayah = ayahsList[currentAyahIndex]
        val reciterId = reciters[reciterIndex].second
        val url = "https://cdn.islamic.network/quran/audio/128/$reciterId/${ayah.globalNumber}.mp3"

        try {
            mediaPlayer?.release()
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(url)
                setOnPreparedListener {
                    this@SurahActivity.isPlaying = true
                    btnPlayPause.text = "❚❚"
                    applyPlaybackSpeed()
                    start()
                    updateRepeatLabel()
                }
                setOnCompletionListener {
                    repeatCurrent++
                    if (repeatTarget == -1 || repeatCurrent < repeatTarget) {
                        playCurrentAyah()
                    } else {
                        repeatCurrent = 0
                        if (currentAyahIndex < ayahsList.size - 1) {
                            currentAyahIndex++
                            renderAyahs()
                            playCurrentAyah()
                        } else {
                            stopAudio()
                        }
                    }
                }
                setOnErrorListener { _, _, _ ->
                    Toast.makeText(
                        this@SurahActivity,
                        "دەنگ پێویستی بە ئینتەرنێتە، بەڵام خوێندنەوەکە بە تەواوی ئۆفلاینە.",
                        Toast.LENGTH_SHORT
                    ).show()
                    stopAudio()
                    true
                }
                prepareAsync()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "نەتوانرا دەنگەکە لێبدرێت", Toast.LENGTH_SHORT).show()
            stopAudio()
        }
    }

    private fun applyPlaybackSpeed() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                mediaPlayer?.let { mp ->
                    if (mp.isPlaying) {
                        mp.playbackParams = mp.playbackParams.setSpeed(playbackSpeed)
                    }
                }
            } catch (_: Exception) {}
        }
    }

    private fun stopAudio() {
        isPlaying = false
        btnPlayPause.text = "▶"
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        } catch (_: Exception) {}
        mediaPlayer = null
    }

    private fun updateBookmarkIcon() {
        val prefs = getSharedPreferences("mushaf_prefs", Context.MODE_PRIVATE)
        val bookmarks = prefs.getStringSet("bookmarks", emptySet()) ?: emptySet()
        btnBookmark.text = if (bookmarks.contains(surahNumber.toString())) "★" else "☆"
    }

    private fun applyTheme() {
        when (themeMode) {
            0 -> {
                rootLayout.setBackgroundColor(Color.parseColor("#FFFFFF"))
                tvAyahs.setTextColor(Color.parseColor("#141B20"))
                tvBismillah.setTextColor(Color.parseColor("#0B699E"))
            }
            1 -> {
                rootLayout.setBackgroundColor(Color.parseColor("#F7F2E4"))
                tvAyahs.setTextColor(Color.parseColor("#3E2F1C"))
                tvBismillah.setTextColor(Color.parseColor("#5C4326"))
            }
            else -> {
                rootLayout.setBackgroundColor(Color.parseColor("#12181E"))
                tvAyahs.setTextColor(Color.parseColor("#EAECEF"))
                tvBismillah.setTextColor(Color.parseColor("#64B5F6"))
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        stopAudio()
        executor.shutdown()
    }
}
