package com.example.nai_taro.Home

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CalendarView
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.nai_taro.AnalitikPrediktifActivity
import com.example.nai_taro.KatalogAsetActivity
import com.example.nai_taro.LaporKondisiActivity
import com.example.nai_taro.LiveChatActivity
import com.example.nai_taro.PengajuanBarangActivity
import com.example.nai_taro.QrScannerActivity
import com.example.nai_taro.R
import com.example.nai_taro.StaffDashboardActivity
import com.example.nai_taro.WebActivity
import com.example.nai_taro.core.NetworkMonitor
import com.example.nai_taro.core.PengajuanAset
import com.example.nai_taro.core.SessionManager
import com.example.nai_taro.core.SigapApiClient
import com.example.nai_taro.core.SigapKategori
import com.example.nai_taro.core.SigapLocalDb
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class HomeFragment : Fragment() {

    private var calendarView: CalendarView? = null
    private var tvTanggal: TextView? = null
    private var tvJadwal: TextView? = null
    private var tvHalo: TextView? = null
    private var tvRoleBadge: TextView? = null
    private var tvSyncBadge: TextView? = null

    private var cachedBookings: List<PengajuanAset> = emptyList()
    private var selectedDateMillis: Long = System.currentTimeMillis()

    private val formatTanggal = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val formatTampilan = SimpleDateFormat("EEEE, dd MMMM yyyy", Locale("id", "ID"))

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(R.layout.fragment_home, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        tvHalo = view.findViewById(R.id.tvHaloUser)
        tvRoleBadge = view.findViewById(R.id.tvRoleBadgeHome)
        tvSyncBadge = view.findViewById(R.id.tvHomeSyncBadge)
        calendarView = view.findViewById(R.id.calendarPeminjaman)
        tvTanggal = view.findViewById(R.id.tvTanggalKalender)
        tvJadwal = view.findViewById(R.id.tvJadwalKalender)

        // 5 Kategori Aset
        view.findViewById<View>(R.id.cardBarang).setOnClickListener { openKatalog(SigapKategori.BARANG) }
        view.findViewById<View>(R.id.cardRuang).setOnClickListener { openKatalog(SigapKategori.RUANGAN) }
        view.findViewById<View>(R.id.cardLab).setOnClickListener { openKatalog(SigapKategori.LAB) }
        view.findViewById<View>(R.id.cardAsrama).setOnClickListener { openKatalog(SigapKategori.ASRAMA) }
        view.findViewById<View>(R.id.cardLapangan).setOnClickListener { openKatalog(SigapKategori.LAPANGAN) }

        view.findViewById<View>(R.id.cardAjukanCepat).setOnClickListener {
            startActivity(Intent(requireContext(), PengajuanBarangActivity::class.java))
        }

        // Quick Actions
        view.findViewById<View>(R.id.btnQuickLapor).setOnClickListener {
            startActivity(Intent(requireContext(), LaporKondisiActivity::class.java))
        }
        view.findViewById<View>(R.id.btnQuickChat).setOnClickListener {
            startActivity(Intent(requireContext(), LiveChatActivity::class.java))
        }
        view.findViewById<View>(R.id.btnQuickScanQr).setOnClickListener {
            startActivity(Intent(requireContext(), QrScannerActivity::class.java))
        }
        view.findViewById<View>(R.id.btnQuickStaff).setOnClickListener {
            startActivity(Intent(requireContext(), StaffDashboardActivity::class.java))
        }
        view.findViewById<View>(R.id.btnQuickAnalytics).setOnClickListener {
            startActivity(Intent(requireContext(), AnalitikPrediktifActivity::class.java))
        }
        view.findViewById<View>(R.id.btnWebsite).setOnClickListener {
            startActivity(Intent(requireContext(), WebActivity::class.java))
        }

        calendarView?.setOnDateChangeListener { _, year, month, day ->
            val cal = Calendar.getInstance().apply {
                set(year, month, day, 12, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }
            selectedDateMillis = cal.timeInMillis
            tampilkanJadwal(selectedDateMillis)
        }

        refreshHeaderAndData()
    }

    private fun openKatalog(kategori: String) {
        startActivity(
            Intent(requireContext(), KatalogAsetActivity::class.java).apply {
                putExtra("kategori", kategori)
            }
        )
    }

    private fun refreshHeaderAndData() {
        val ctx = context ?: return
        val profile = SessionManager.getProfile(ctx)
        tvHalo?.text = "Halo, ${profile.nama.substringBefore(" ")} 👋"
        tvRoleBadge?.text = SessionManager.getRoleLabel(ctx, profile.role)

        val online = NetworkMonitor.isNetworkAvailable(ctx)
        val pending = SigapLocalDb.getInstance(ctx).getPendingSyncCount()
        tvSyncBadge?.text = if (online) {
            "🟢 ${getString(R.string.online_synced)}"
        } else {
            "🟠 ${getString(R.string.offline_banner)} ($pending)"
        }

        cachedBookings = SigapLocalDb.getInstance(ctx).getBookings()
        tampilkanJadwal(selectedDateMillis)

        viewLifecycleOwner.lifecycleScope.launch {
            val remote = SigapApiClient.fetchSemuaPengajuan(ctx, null)
            if (isAdded) {
                cachedBookings = remote
                tampilkanJadwal(selectedDateMillis)
            }
        }
    }

    private fun tampilkanJadwal(millis: Long) {
        val tanggalDipilih = formatTanggal.format(Date(millis))
        tvTanggal?.text = formatTampilan.format(Date(millis))

        val cocok = cachedBookings.filter { b ->
            tanggalDipilih >= b.tanggalMulai && tanggalDipilih <= b.tanggalSelesai &&
                !b.status.equals("Ditolak", true) && !b.status.equals("Dibatalkan", true)
        }

        tvJadwal?.text = if (cocok.isEmpty()) {
            "✓ Tidak ada jadwal terbooking pada tanggal ini (semua aset tersedia)."
        } else {
            cocok.joinToString("\n\n") { b ->
                "• [${b.kategori}] ${b.namaAset}\n" +
                    "  Waktu: ${b.jamMulai} - ${b.jamSelesai}\n" +
                    "  Status: ${b.status}"
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshHeaderAndData()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        calendarView = null
        tvTanggal = null
        tvJadwal = null
        tvHalo = null
        tvRoleBadge = null
        tvSyncBadge = null
    }
}
