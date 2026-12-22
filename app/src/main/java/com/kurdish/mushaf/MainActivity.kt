package com.kurdish.mushaf

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class MainActivity : AppCompatActivity() {

    private lateinit var adapter: SurahAdapter
    private lateinit var tvKhatmah: TextView
    private lateinit var btnContinue: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvKhatmah = findViewById(R.id.tvKhatmah)
        btnContinue = findViewById(R.id.btnContinue)
        val btnAthkar = findViewById<Button>(R.id.btnAthkar)
        val etSearch = findViewById<EditText>(R.id.etSearch)
        val rvSurahs = findViewById<RecyclerView>(R.id.rvSurahs)

        rvSurahs.layoutManager = LinearLayoutManager(this)
        adapter = SurahAdapter(SurahData.allSurahs, getBookmarks()) { surah ->
            openSurah(surah)
        }
        rvSurahs.adapter = adapter

        btnContinue.setOnClickListener {
            val prefs = getSharedPreferences("mushaf_prefs", Context.MODE_PRIVATE)
            val lastNum = prefs.getInt("last_surah", 1)
            val surah = SurahData.allSurahs.find { it.number == lastNum } ?: SurahData.allSurahs.first()
            openSurah(surah)
        }

        btnAthkar.setOnClickListener {
            startActivity(Intent(this, AthkarActivity::class.java))
        }

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val query = s?.toString()?.trim() ?: ""
                val filtered = if (query.isEmpty()) {
                    SurahData.allSurahs
                } else {
                    SurahData.allSurahs.filter {
                        it.name.contains(query) || it.number.toString() == query
                    }
                }
                adapter.updateList(filtered, getBookmarks())
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        updateStats()
    }

    override fun onResume() {
        super.onResume()
        adapter.updateBookmarks(getBookmarks())
        updateStats()
    }

    private fun openSurah(surah: Surah) {
        val intent = Intent(this, SurahActivity::class.java).apply {
            putExtra("surah_number", surah.number)
            putExtra("surah_name", surah.name)
        }
        startActivity(intent)
    }

    private fun getBookmarks(): Set<String> {
        val prefs = getSharedPreferences("mushaf_prefs", Context.MODE_PRIVATE)
        return prefs.getStringSet("bookmarks", emptySet()) ?: emptySet()
    }

    private fun updateStats() {
        val prefs = getSharedPreferences("mushaf_prefs", Context.MODE_PRIVATE)
        val readSet = prefs.getStringSet("read_surahs", emptySet()) ?: emptySet()
        tvKhatmah.text = "خەتمە: ${readSet.size} / 114 سوورەت"

        val lastNum = prefs.getInt("last_surah", 1)
        val lastSurah = SurahData.allSurahs.find { it.number == lastNum }
        if (lastSurah != null) {
            btnContinue.text = "بەردەوامبوون: ${lastSurah.name}"
        }
    }
}

class SurahAdapter(
    private var items: List<Surah>,
    private var bookmarks: Set<String>,
    private val onClick: (Surah) -> Unit
) : RecyclerView.Adapter<SurahAdapter.VH>() {

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val tvNumber: TextView = view.findViewById(R.id.tvSurahNumber)
        val tvName: TextView = view.findViewById(R.id.tvSurahName)
        val tvInfo: TextView = view.findViewById(R.id.tvSurahInfo)
        val tvBookmark: TextView = view.findViewById(R.id.tvBookmarkBadge)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_surah, parent, false)
        return VH(view)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val surah = items[position]
        holder.tvNumber.text = surah.number.toString()
        holder.tvName.text = surah.name
        holder.tvInfo.text = "${surah.type} • ${surah.ayahsCount} آية"
        holder.tvBookmark.visibility = if (bookmarks.contains(surah.number.toString())) View.VISIBLE else View.GONE
        holder.itemView.setOnClickListener { onClick(surah) }
    }

    override fun getItemCount(): Int = items.size

    fun updateList(newItems: List<Surah>, newBookmarks: Set<String>) {
        items = newItems
        bookmarks = newBookmarks
        notifyDataSetChanged()
    }

    fun updateBookmarks(newBookmarks: Set<String>) {
        bookmarks = newBookmarks
        notifyDataSetChanged()
    }
}
