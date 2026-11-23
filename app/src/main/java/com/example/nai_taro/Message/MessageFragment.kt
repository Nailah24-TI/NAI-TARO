
package com.example.nai_taro.Message

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.nai_taro.BarangService
import com.example.nai_taro.PengajuanBarangActivity
import com.example.nai_taro.PengajuanRuanganSaya
import com.example.nai_taro.PengajuanSaya
import com.example.nai_taro.R
import com.example.nai_taro.RuanganService
import com.example.nai_taro.SupabaseClient
import com.example.nai_taro.databinding.FragmentMessageBinding
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.launch

class MessageFragment : Fragment() {

    private var _binding: FragmentMessageBinding? = null
    private val binding get() = _binding!!

    private data class ItemPengajuan(
        val id: String,
        val jenis: String,
        val judul: String,
        val detail: String,
        val status: String
    )

    private var daftarPengajuan: List<ItemPengajuan> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMessageBinding.inflate(
            inflater,
            container,
            false
        )
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnTambahPengajuan.setOnClickListener {
            startActivity(
                Intent(
                    requireContext(),
                    PengajuanBarangActivity::class.java
                )
            )
        }
    }

    private fun loadPengajuan() {
        if (_binding == null) return

        binding.progressPengajuan.visibility = View.VISIBLE
        binding.containerDaftarPengajuan.visibility = View.GONE
        binding.containerPengajuanKosong.visibility = View.GONE

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val userId = SupabaseClient.client.auth
                    .currentUserOrNull()?.id

                if (userId.isNullOrEmpty()) {
                    tampilkanKosong("Silakan login terlebih dahulu.")
                    return@launch
                }

                val hasil = mutableListOf<ItemPengajuan>()

                // Ambil pengajuan barang
                val pengajuanBarang = SupabaseClient.client
                    .from("pengajuan_peminjaman")
                    .select {
                        filter {
                            eq("user_id", userId)
                        }
                    }
                    .decodeList<PengajuanSaya>()

                val semuaBarang = BarangService.getSemuaBarang()

                pengajuanBarang
                    .filter { masihAktif(it.status) }
                    .forEach { pengajuan ->

                        val barang = semuaBarang.find {
                            it.id == pengajuan.barangId
                        }

                        hasil.add(
                            ItemPengajuan(
                                id = pengajuan.id,
                                jenis = "Barang",
                                judul = barang?.namaBarang
                                    ?: "Barang tidak ditemukan",
                                detail = """
                                    📦 Peminjaman Barang

                                    Tanggal pinjam: ${pengajuan.tanggalPengajuan}
                                    Tanggal kembali: ${pengajuan.tanggalKembali}
                                    Keperluan: ${pengajuan.keperluan}
                                """.trimIndent(),
                                status = pengajuan.status
                            )
                        )
                    }

                // Ambil pengajuan ruangan
                val pengajuanRuangan = SupabaseClient.client
                    .from("pengajuan_ruangan")
                    .select {
                        filter {
                            eq("user_id", userId)
                        }
                    }
                    .decodeList<PengajuanRuanganSaya>()

                val semuaRuangan = RuanganService.getSemuaRuangan()

                pengajuanRuangan
                    .filter { masihAktif(it.status) }
                    .forEach { pengajuan ->

                        val ruangan = semuaRuangan.find {
                            it.id == pengajuan.ruanganId
                        }

                        hasil.add(
                            ItemPengajuan(
                                id = pengajuan.id,
                                jenis = "Ruangan",
                                judul = ruangan?.namaRuangan
                                    ?: "Ruangan tidak ditemukan",
                                detail = """
                                    🏢 Peminjaman Ruangan

                                    Tanggal: ${pengajuan.tanggalPeminjaman}
                                    Jam: ${pengajuan.jamMulai} - ${pengajuan.jamSelesai}
                                    Keperluan: ${pengajuan.keperluan}
                                """.trimIndent(),
                                status = pengajuan.status
                            )
                        )
                    }

                daftarPengajuan = hasil

                binding.progressPengajuan.visibility = View.GONE

                if (hasil.isEmpty()) {
                    tampilkanKosong("Kamu belum memiliki pengajuan aktif.")
                } else {
                    tampilkanDaftar(hasil, userId)
                }

            } catch (e: Exception) {
                tampilkanKosong("Gagal memuat pengajuan: ${e.message}")
                if (isAdded) {
                    Toast.makeText(
                        requireContext(),
                        "Gagal mengambil data pengajuan.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun masihAktif(status: String): Boolean {
        return status.trim().lowercase() !in listOf(
            "selesai",
            "dikembalikan",
            "ditolak",
            "dibatalkan",
            "cancelled",
            "completed"
        )
    }

    private fun tampilkanDaftar(
        daftar: List<ItemPengajuan>,
        userId: String
    ) {
        val container = binding.containerDaftarPengajuan
        container.removeAllViews()

        daftar.forEach { item ->
            val card = MaterialCardView(requireContext()).apply {
                radius = 16f
                cardElevation = 2f
                setCardBackgroundColor(
                    ContextCompat.getColor(
                        requireContext(),
                        android.R.color.white
                    )
                )
                useCompatPadding = true
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = dp(12)
                }
            }

            val content = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(16), dp(16), dp(16), dp(16))
            }

            val title = TextView(requireContext()).apply {
                text = item.judul
                textSize = 17f
                setTextColor(0xFF172B4D.toInt())
                setTypeface(null, android.graphics.Typeface.BOLD)
            }

            val status = TextView(requireContext()).apply {
                text = "Status: ${item.status}"
                textSize = 13f
                setPadding(0, dp(8), 0, dp(8))
                setTextColor(
                    if (item.status.equals("Menunggu", true))
                        0xFFB7791F.toInt()
                    else
                        0xFF246BCE.toInt()
                )
            }

            val detail = TextView(requireContext()).apply {
                text = item.detail
                textSize = 13f
                setTextColor(0xFF718096.toInt())
            }

            content.addView(title)
            content.addView(status)
            content.addView(detail)

            // Tombol hanya tersedia untuk status Menunggu
            if (item.status.equals("Menunggu", ignoreCase = true)) {

                val buttonContainer = LinearLayout(requireContext()).apply {
                    orientation = LinearLayout.HORIZONTAL
                    setPadding(0, dp(14), 0, 0)
                }

                val btnEdit = MaterialButton(
                    requireContext()
                ).apply {
                    text = "Edit"
                    isAllCaps = false
                    setIconResource(R.drawable.ic_edit)
                    layoutParams = LinearLayout.LayoutParams(
                        0,
                        dp(46),
                        1f
                    ).apply {
                        marginEnd = dp(6)
                    }

                    setOnClickListener {
                        val intent = Intent(
                            requireContext(),
                            PengajuanBarangActivity::class.java
                        ).apply {
                            putExtra("pengajuan_id", item.id)
                            putExtra("jenis_peminjaman", item.jenis)
                        }
                        startActivity(intent)
                    }
                }

                val btnHapus = MaterialButton(
                    requireContext()
                ).apply {
                    text = "Hapus"
                    isAllCaps = false
                    setIconResource(R.drawable.ic_delete)
                    setBackgroundColor(0xFFDC2626.toInt())
                    setTextColor(android.graphics.Color.WHITE)
                    layoutParams = LinearLayout.LayoutParams(
                        0,
                        dp(46),
                        1f
                    ).apply {
                        marginStart = dp(6)
                    }

                    setOnClickListener {
                        konfirmasiHapus(item, userId)
                    }
                }

                buttonContainer.addView(btnEdit)
                buttonContainer.addView(btnHapus)
                content.addView(buttonContainer)
            }

            card.addView(content)
            container.addView(card)
        }

        binding.progressPengajuan.visibility = View.GONE
        binding.containerPengajuanKosong.visibility = View.GONE
        container.visibility = View.VISIBLE
    }

    private fun konfirmasiHapus(
        item: ItemPengajuan,
        userId: String
    ) {
        AlertDialog.Builder(requireContext())
            .setTitle("Hapus Pengajuan?")
            .setMessage(
                "Apakah kamu yakin ingin menghapus pengajuan ${item.judul}?"
            )
            .setNegativeButton("Batal", null)
            .setPositiveButton("Ya, Hapus") { _, _ ->
                hapusPengajuan(item, userId)
            }
            .show()
    }

    private fun hapusPengajuan(
        item: ItemPengajuan,
        userId: String
    ) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val namaTabel = if (item.jenis == "Barang") {
                    "pengajuan_peminjaman"
                } else {
                    "pengajuan_ruangan"
                }

                SupabaseClient.client
                    .from(namaTabel)
                    .delete {
                        filter {
                            eq("id", item.id)
                            eq("user_id", userId)
                            eq("status", "Menunggu")
                        }
                    }

                Toast.makeText(
                    requireContext(),
                    "Pengajuan berhasil dihapus.",
                    Toast.LENGTH_SHORT
                ).show()

                loadPengajuan()

            } catch (e: Exception) {
                Toast.makeText(
                    requireContext(),
                    "Gagal menghapus pengajuan: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun tampilkanKosong(pesan: String) {
        if (_binding == null) return

        binding.progressPengajuan.visibility = View.GONE
        binding.containerDaftarPengajuan.visibility = View.GONE
        binding.containerPengajuanKosong.visibility = View.VISIBLE
        binding.tvPengajuanKosong.text = pesan
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    override fun onResume() {
        super.onResume()
        if (_binding != null) {
            loadPengajuan()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
