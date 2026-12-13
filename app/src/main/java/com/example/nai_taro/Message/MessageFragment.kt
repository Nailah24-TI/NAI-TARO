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
import com.example.nai_taro.DetailPeminjamanActivity
import com.example.nai_taro.PengajuanBarangActivity
import com.example.nai_taro.R
import com.example.nai_taro.SupabaseClient
import com.example.nai_taro.core.PengajuanAset
import com.example.nai_taro.core.SessionManager
import com.example.nai_taro.core.SigapApiClient
import com.example.nai_taro.core.SigapLocalDb
import com.example.nai_taro.databinding.FragmentMessageBinding
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.launch

class MessageFragment : Fragment() {

    private var _binding: FragmentMessageBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMessageBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnTambahPengajuan.setOnClickListener {
            startActivity(Intent(requireContext(), PengajuanBarangActivity::class.java))
        }
    }

    private fun loadPengajuan() {
        if (_binding == null) return

        binding.progressPengajuan.visibility = View.VISIBLE
        binding.containerDaftarPengajuan.visibility = View.GONE
        binding.containerPengajuanKosong.visibility = View.GONE

        viewLifecycleOwner.lifecycleScope.launch {
            val userId = SessionManager.getUserId(requireContext())
            val semua = SigapApiClient.fetchSemuaPengajuan(requireContext(), userId)
            val aktif = semua.filter { masihAktif(it.status) }

            if (_binding == null) return@launch
            binding.progressPengajuan.visibility = View.GONE

            if (aktif.isEmpty()) {
                tampilkanKosong("Kamu belum memiliki pengajuan aktif.")
            } else {
                tampilkanDaftar(aktif, userId)
            }
        }
    }

    private fun masihAktif(status: String): Boolean {
        return status.trim().lowercase() !in listOf(
            "selesai", "dikembalikan", "ditolak", "dibatalkan", "cancelled", "completed"
        )
    }

    private fun tampilkanDaftar(daftar: List<PengajuanAset>, userId: String) {
        val container = binding.containerDaftarPengajuan
        container.removeAllViews()

        daftar.forEach { item ->
            val card = MaterialCardView(requireContext()).apply {
                radius = dp(16).toFloat()
                cardElevation = dp(2).toFloat()
                setCardBackgroundColor(ContextCompat.getColor(requireContext(), R.color.sigap_surface))
                strokeWidth = dp(1)
                strokeColor = ContextCompat.getColor(requireContext(), R.color.sigap_stroke)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(12) }
            }

            val content = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(16), dp(16), dp(16), dp(16))
            }

            val title = TextView(requireContext()).apply {
                text = "[${item.kategori}] ${item.namaAset}"
                textSize = 16f
                setTextColor(ContextCompat.getColor(requireContext(), R.color.sigap_text_primary))
                setTypeface(null, android.graphics.Typeface.BOLD)
            }

            val status = TextView(requireContext()).apply {
                val syncTag = if (item.isSynced) "" else "  • (Offline Queue)"
                text = "Status: ${item.status}$syncTag"
                textSize = 13f
                setPadding(0, dp(6), 0, dp(6))
                setTextColor(
                    if (item.status.equals("Menunggu", true))
                        ContextCompat.getColor(requireContext(), R.color.sigap_warning)
                    else
                        ContextCompat.getColor(requireContext(), R.color.sigap_blue)
                )
            }

            val detail = TextView(requireContext()).apply {
                text = """
                    Tanggal: ${item.tanggalMulai} s.d. ${item.tanggalSelesai}
                    Jam: ${item.jamMulai} - ${item.jamSelesai}
                    Keperluan: ${item.keperluan}
                """.trimIndent()
                textSize = 13f
                setTextColor(ContextCompat.getColor(requireContext(), R.color.sigap_text_secondary))
            }

            content.addView(title)
            content.addView(status)
            content.addView(detail)

            val buttonContainer = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, dp(12), 0, 0)
            }

            val btnDetail = MaterialButton(requireContext()).apply {
                text = "Detail / QR"
                isAllCaps = false
                layoutParams = LinearLayout.LayoutParams(0, dp(44), 1f).apply { marginEnd = dp(4) }
                setOnClickListener {
                    startActivity(
                        Intent(requireContext(), DetailPeminjamanActivity::class.java)
                            .putExtra(DetailPeminjamanActivity.EXTRA_SUBMISSION_ID, item.id)
                    )
                }
            }
            buttonContainer.addView(btnDetail)

            if (item.status.equals("Menunggu", ignoreCase = true)) {
                val btnEdit = MaterialButton(requireContext()).apply {
                    text = "Edit"
                    isAllCaps = false
                    layoutParams = LinearLayout.LayoutParams(0, dp(44), 1f).apply {
                        marginStart = dp(4)
                        marginEnd = dp(4)
                    }
                    setOnClickListener {
                        startActivity(
                            Intent(requireContext(), PengajuanBarangActivity::class.java).apply {
                                putExtra("pengajuan_id", item.id)
                                putExtra("jenis_peminjaman", item.kategori)
                                putExtra("aset_id", item.asetId)
                            }
                        )
                    }
                }

                val btnHapus = MaterialButton(requireContext()).apply {
                    text = "Hapus"
                    isAllCaps = false
                    setBackgroundColor(0xFFDC2626.toInt())
                    setTextColor(android.graphics.Color.WHITE)
                    layoutParams = LinearLayout.LayoutParams(0, dp(44), 1f).apply { marginStart = dp(4) }
                    setOnClickListener { konfirmasiHapus(item, userId) }
                }

                buttonContainer.addView(btnEdit)
                buttonContainer.addView(btnHapus)
            }

            content.addView(buttonContainer)
            card.addView(content)
            container.addView(card)
        }

        binding.progressPengajuan.visibility = View.GONE
        binding.containerPengajuanKosong.visibility = View.GONE
        container.visibility = View.VISIBLE
    }

    private fun konfirmasiHapus(item: PengajuanAset, userId: String) {
        AlertDialog.Builder(requireContext())
            .setTitle("Hapus Pengajuan?")
            .setMessage("Apakah kamu yakin ingin menghapus pengajuan ${item.namaAset}?")
            .setNegativeButton("Batal", null)
            .setPositiveButton("Ya, Hapus") { _, _ -> hapusPengajuan(item, userId) }
            .show()
    }

    private fun hapusPengajuan(item: PengajuanAset, userId: String) {
        viewLifecycleOwner.lifecycleScope.launch {
            runCatching {
                SupabaseClient.client.from("pengajuan_aset").delete {
                    filter {
                        eq("id", item.id)
                        eq("user_id", userId)
                    }
                }
            }
            SigapLocalDb.getInstance(requireContext()).deleteBookingLocal(requireContext(), item.id)
            Toast.makeText(requireContext(), "Pengajuan berhasil dihapus.", Toast.LENGTH_SHORT).show()
            loadPengajuan()
        }
    }

    private fun tampilkanKosong(pesan: String) {
        if (_binding == null) return
        binding.progressPengajuan.visibility = View.GONE
        binding.containerDaftarPengajuan.visibility = View.GONE
        binding.containerPengajuanKosong.visibility = View.VISIBLE
        binding.tvPengajuanKosong.text = pesan
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onResume() {
        super.onResume()
        if (_binding != null) loadPengajuan()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
