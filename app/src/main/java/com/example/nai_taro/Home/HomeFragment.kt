
package com.example.nai_taro.Home

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CalendarView
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.example.nai_taro.BarangActivity
import com.example.nai_taro.R
import com.example.nai_taro.WebActivity
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class HomeFragment : Fragment() {

    private var calendarView: CalendarView? = null
    private var tvTanggal: TextView? = null
    private var tvJadwal: TextView? = null

    private val formatTanggal = SimpleDateFormat(
        "yyyy-MM-dd",
        Locale.US
    )

    private val formatTampilan = SimpleDateFormat(
        "EEEE, dd MMMM yyyy",
        Locale("id", "ID")
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(
            R.layout.fragment_home,
            container,
            false
        )
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)

        // Klik kartu Barang: buka katalog barang
        view.findViewById<View>(R.id.cardBarang)
            .setOnClickListener {
                startActivity(
                    Intent(
                        requireContext(),
                        BarangActivity::class.java
                    )
                )
            }

        // Klik kartu Ruangan
        // Aktifkan setelah RuangActivity dibuat

        // Klik tombol Website PCR
        view.findViewById<View>(R.id.btnWebsite)
            .setOnClickListener {
                startActivity(
                    Intent(
                        requireContext(),
                        WebActivity::class.java
                    )
                )
            }

        // Menyiapkan kalender
        setupKalender(view)
    }

    private fun setupKalender(view: View) {

        calendarView = view.findViewById(R.id.calendarPeminjaman)
        tvTanggal = view.findViewById(R.id.tvTanggalKalender)
        tvJadwal = view.findViewById(R.id.tvJadwalKalender)

        calendarView?.setOnDateChangeListener { _, year, month, day ->

            val tanggal = Calendar.getInstance().apply {
                set(year, month, day, 12, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }

            tampilkanJadwal(tanggal.timeInMillis)
        }

        tampilkanJadwal(
            calendarView?.date ?: System.currentTimeMillis()
        )
    }

    private fun tampilkanJadwal(millis: Long) {

        val tanggalDipilih = formatTanggal.format(Date(millis))

        tvTanggal?.text = formatTampilan.format(Date(millis))

        val preferences = requireContext().getSharedPreferences(
            "SIGAP_PREF",
            Context.MODE_PRIVATE
        )

        val jsonString = preferences.getString(
            "pengajuan_barang_list",
            "[]"
        ) ?: "[]"

        val daftarJadwal = mutableListOf<String>()

        try {

            val data = JSONArray(jsonString)

            for (i in 0 until data.length()) {

                val item = data.optJSONObject(i) ?: continue

                if (item.optString("tanggal") != tanggalDipilih) {
                    continue
                }

                val kategori = item.optString("kategori", "Aset")
                val namaAset = item.optString("namaAset", "-")
                val jamMulai = item.optString("jamMulai", "-")
                val jamSelesai = item.optString("jamSelesai", "-")
                val status = item.optString("status", "Menunggu")

                daftarJadwal.add(
                    "• $kategori: $namaAset\n" +
                            "  Waktu: $jamMulai - $jamSelesai\n" +
                            "  Status: $status"
                )
            }

            tvJadwal?.text = if (daftarJadwal.isEmpty()) {
                "Belum ada pengajuan pada tanggal ini."
            } else {
                daftarJadwal.joinToString("\n\n")
            }

        } catch (e: Exception) {

            tvJadwal?.text = "Data jadwal tidak dapat dibaca."
        }
    }

    override fun onResume() {
        super.onResume()

        calendarView?.date?.let {
            tampilkanJadwal(it)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()

        calendarView = null
        tvTanggal = null
        tvJadwal = null
    }
}
