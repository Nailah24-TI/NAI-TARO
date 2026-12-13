package com.example.nai_taro

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.nai_taro.core.PengajuanAset
import com.example.nai_taro.core.RatingUlasan
import com.example.nai_taro.core.SessionManager
import com.example.nai_taro.core.SigapApiClient
import com.example.nai_taro.core.SigapLocalDb
import com.example.nai_taro.databinding.ActivityRatingUlasanBinding
import kotlinx.coroutines.launch

class RatingUlasanActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRatingUlasanBinding
    private var submissionId = ""
    private var booking: PengajuanAset? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRatingUlasanBinding.inflate(layoutInflater)
        setContentView(binding.root)

        submissionId = intent.getStringExtra(EXTRA_SUBMISSION_ID).orEmpty()
        booking = SigapLocalDb.getInstance(this).getBookingById(submissionId)

        val item = booking
        if (item == null || item.status != "Dikembalikan") {
            Toast.makeText(this, "Rating tersedia setelah fasilitas dikembalikan.", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        binding.tvNamaFasilitasRating.text = "[${item.kategori}] ${item.namaAset}"

        binding.ratingBarFasilitas.setOnRatingBarChangeListener { _, rating, _ ->
            binding.tvLabelRating.text = when (rating.toInt()) {
                1 -> "Sangat kurang"
                2 -> "Kurang"
                3 -> "Cukup"
                4 -> "Baik"
                5 -> "Sangat baik"
                else -> "Pilih bintang 1–5"
            }
        }

        binding.btnKirimUlasan.setOnClickListener { simpanUlasan(item) }
        binding.btnBatalUlasan.setOnClickListener { finish() }
    }

    private fun simpanUlasan(item: PengajuanAset) {
        val rating = binding.ratingBarFasilitas.rating.toInt()
        val ulasan = binding.etUlasan.text?.toString()?.trim().orEmpty()

        if (rating !in 1..5) {
            Toast.makeText(this, "Silakan pilih rating 1–5 bintang", Toast.LENGTH_SHORT).show()
            return
        }

        binding.btnKirimUlasan.isEnabled = false
        lifecycleScope.launch {
            val review = RatingUlasan(
                pengajuanId = item.id,
                userId = SessionManager.getUserId(this@RatingUlasanActivity),
                asetId = item.asetId,
                namaFasilitas = item.namaAset,
                kategori = item.kategori,
                rating = rating,
                ulasan = ulasan
            )
            val synced = SigapApiClient.submitRating(this@RatingUlasanActivity, review)
            Toast.makeText(
                this@RatingUlasanActivity,
                if (synced) "Rating & ulasan tersinkron ke Supabase." else "Rating disimpan lokal (antrean offline).",
                Toast.LENGTH_LONG
            ).show()
            setResult(RESULT_OK)
            finish()
        }
    }

    companion object {
        const val EXTRA_SUBMISSION_ID = "extra_rating_submission_id"
    }
}
