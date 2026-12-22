package com.kurdish.mushaf

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

data class Thikr(val category: String, val text: String, val count: String)

class AthkarActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_athkar)

        findViewById<Button>(R.id.btnBack).setOnClickListener { finish() }

        val athkarList = listOf(
            Thikr("أذكار الصباح", "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لاَ إِلَهَ إِلاَّ اللَّهُ وَحْدَهُ لاَ شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ.", "١ جار"),
            Thikr("أذكار المساء", "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لاَ إِلَهَ إِلاَّ اللَّهُ وَحْدَهُ لاَ شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ.", "١ جار"),
            Thikr("التسبيح", "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ.", "١٠٠ جار"),
            Thikr("الاستغفار", "أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ وَأَتُوبُ إِلَيْهِ.", "١٠٠ جار"),
            Thikr("الصلاة على النبي", "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ.", "١٠ جار"),
            Thikr("دعاء الختم", "اللَّهُمَّ ارْحَمْنِي بِالْقُرْآنِ وَاجْعَلْهُ لِي إِمَامًا وَنُورًا وَهُدًى وَرَحْمَةً.", "١ جار")
        )

        val rv = findViewById<RecyclerView>(R.id.rvAthkar)
        rv.layoutManager = LinearLayoutManager(this)
        rv.adapter = AthkarAdapter(athkarList)
    }
}

class AthkarAdapter(private val items: List<Thikr>) : RecyclerView.Adapter<AthkarAdapter.VH>() {
    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val tvCategory: TextView = view.findViewById(R.id.tvThikrCategory)
        val tvText: TextView = view.findViewById(R.id.tvThikrText)
        val tvCount: TextView = view.findViewById(R.id.tvThikrCount)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_thikr, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        holder.tvCategory.text = item.category
        holder.tvText.text = item.text
        holder.tvCount.text = item.count
    }

    override fun getItemCount(): Int = items.size
}
