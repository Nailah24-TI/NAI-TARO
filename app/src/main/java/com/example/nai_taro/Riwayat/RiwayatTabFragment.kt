package com.example.nai_taro.Riwayat

import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.nai_taro.DetailPeminjamanActivity
import com.example.nai_taro.R
import com.example.nai_taro.core.PengajuanAset
import com.example.nai_taro.core.SessionManager
import com.example.nai_taro.core.SigapApiClient
import com.example.nai_taro.core.SigapLocalDb
import com.google.android.material.card.MaterialCardView
import kotlinx.coroutines.launch
import java.io.File

class RiwayatTabFragment : Fragment() {

    companion object {
        private const val ARG_STATUS = "status"

        fun newInstance(status: String): RiwayatTabFragment {
            return RiwayatTabFragment().apply {
                arguments = Bundle().apply { putString(ARG_STATUS, status) }
            }
        }
    }

    private lateinit var containerRiwayat: LinearLayout

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(R.layout.fragment_riwayat_tab, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        containerRiwayat = view.findViewById(R.id.containerRiwayat)
        muatDanTampilkan()
    }

    override fun onResume() {
        super.onResume()
        if (::containerRiwayat.isInitialized) {
            muatDanTampilkan()
        }
    }

    private fun muatDanTampilkan() {
        val ctx = context ?: return
        val userId = SessionManager.getUserId(ctx)
        val localList = SigapLocalDb.getInstance(ctx).getBookings(userId)
        renderList(localList)

        viewLifecycleOwner.lifecycleScope.launch {
            val remoteList = SigapApiClient.fetchSemuaPengajuan(ctx, userId)
            if (isAdded) {
                renderList(remoteList)
            }
        }
    }

    private fun renderList(list: List<PengajuanAset>) {
        val ctx = context ?: return
        containerRiwayat.removeAllViews()
        val filterStatus = arguments?.getString(ARG_STATUS) ?: "Semua"

        val filtered = if (filterStatus == "Semua") list else list.filter {
            it.status.equals(filterStatus, ignoreCase = true)
        }

        if (filtered.isEmpty()) {
            val empty = TextView(ctx).apply {
                text = "Belum ada pengajuan dengan status $filterStatus."
                textSize = 14f
                setTextColor(ContextCompat.getColor(ctx, R.color.sigap_text_secondary))
                gravity = Gravity.CENTER
                setPadding(dp(24), dp(32), dp(24), dp(32))
            }
            containerRiwayat.addView(empty)
            return
        }

        val db = SigapLocalDb.getInstance(ctx)
        filtered.forEach { item ->
            val reviews = db.getReviewsForAsset(item.asetId).filter { it.pengajuanId == item.id }
            val card = MaterialCardView(ctx).apply {
                radius = dp(16).toFloat()
                cardElevation = dp(2).toFloat()
                setCardBackgroundColor(ContextCompat.getColor(ctx, R.color.sigap_surface))
                strokeWidth = dp(1)
                strokeColor = ContextCompat.getColor(ctx, R.color.sigap_stroke)
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(12) }
            }

            val box = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(16), dp(16), dp(16), dp(16))
            }

            val title = TextView(ctx).apply {
                text = "[${item.kategori}] ${item.namaAset}"
                textSize = 16f
                setTypeface(null, Typeface.BOLD)
                setTextColor(ContextCompat.getColor(ctx, R.color.sigap_text_primary))
            }

            val dateTv = TextView(ctx).apply {
                text = "${item.tanggalMulai} s.d. ${item.tanggalSelesai}  •  ${item.jamMulai}-${item.jamSelesai}"
                textSize = 12f
                setTextColor(ContextCompat.getColor(ctx, R.color.sigap_text_secondary))
                setPadding(0, dp(6), 0, dp(8))
            }

            val statusRow = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            val statusBadge = TextView(ctx).apply {
                text = item.status
                textSize = 12f
                setTypeface(null, Typeface.BOLD)
                setPadding(dp(10), dp(5), dp(10), dp(5))
                when (item.status.lowercase()) {
                    "menunggu" -> {
                        setTextColor(ContextCompat.getColor(ctx, R.color.sigap_warning))
                        setBackgroundColor(ContextCompat.getColor(ctx, R.color.sigap_warning_bg))
                    }
                    "ditolak" -> {
                        setTextColor(ContextCompat.getColor(ctx, R.color.sigap_danger))
                        setBackgroundColor(ContextCompat.getColor(ctx, R.color.sigap_danger_bg))
                    }
                    "dikembalikan", "selesai" -> {
                        setTextColor(ContextCompat.getColor(ctx, R.color.sigap_success))
                        setBackgroundColor(ContextCompat.getColor(ctx, R.color.sigap_success_bg))
                    }
                    else -> {
                        setTextColor(ContextCompat.getColor(ctx, R.color.sigap_blue))
                        setBackgroundColor(ContextCompat.getColor(ctx, R.color.sigap_surface_variant))
                    }
                }
            }

            val detailLink = TextView(ctx).apply {
                text = "QR & Detail  ›"
                textSize = 13f
                setTypeface(null, Typeface.BOLD)
                setTextColor(ContextCompat.getColor(ctx, R.color.sigap_blue))
                gravity = Gravity.END
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }

            statusRow.addView(statusBadge)
            statusRow.addView(detailLink)

            box.addView(title)
            box.addView(dateTv)
            box.addView(statusRow)

            if (!item.catatanAdmin.isNullOrBlank()) {
                box.addView(TextView(ctx).apply {
                    text = "Catatan Admin: ${item.catatanAdmin}"
                    textSize = 12f
                    setPadding(0, dp(8), 0, 0)
                    setTextColor(ContextCompat.getColor(ctx, R.color.sigap_text_body))
                })
            }

            val fotoPath = item.fotoBuktiUrl.orEmpty()
            if (fotoPath.isNotBlank() && File(fotoPath).exists()) {
                val img = ImageView(ctx).apply {
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    setImageBitmap(BitmapFactory.decodeFile(fotoPath))
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(140)
                    ).apply { topMargin = dp(10) }
                }
                box.addView(img)
            }

            if (reviews.isNotEmpty()) {
                val r = reviews.first()
                box.addView(TextView(ctx).apply {
                    text = "Rating Anda: ${"★".repeat(r.rating)}${"☆".repeat(5 - r.rating)} (${r.rating}/5) ${r.ulasan ?: ""}"
                    textSize = 12f
                    setPadding(0, dp(8), 0, 0)
                    setTextColor(ContextCompat.getColor(ctx, R.color.sigap_warning))
                })
            }

            card.addView(box)
            card.setOnClickListener {
                startActivity(
                    Intent(ctx, DetailPeminjamanActivity::class.java)
                        .putExtra(DetailPeminjamanActivity.EXTRA_SUBMISSION_ID, item.id)
                )
            }

            containerRiwayat.addView(card)
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
