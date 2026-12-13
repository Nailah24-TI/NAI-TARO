package com.example.nai_taro

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.nai_taro.core.PengajuanAset
import com.example.nai_taro.core.SigapApiClient
import com.example.nai_taro.core.SigapLocalDb
import com.example.nai_taro.databinding.ActivityDetailPeminjamanBinding
import com.example.nai_taro.widget.PeminjamanAktifWidgetProvider
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DetailPeminjamanActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDetailPeminjamanBinding

    private var submissionId: String = ""
    private var booking: PengajuanAset? = null
    private var fotoBuktiPath: String = ""

    private val cameraLauncher =
        registerForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
            if (bitmap != null) simpanFotoBukti(bitmap)
            else Toast.makeText(this, "Foto tidak diambil", Toast.LENGTH_SHORT).show()
        }

    private val galleryLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) {
                runCatching {
                    contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                }.getOrNull()?.let { simpanFotoBukti(it) }
                    ?: Toast.makeText(this, "Foto tidak dapat dibuka", Toast.LENGTH_SHORT).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDetailPeminjamanBinding.inflate(layoutInflater)
        setContentView(binding.root)

        submissionId = intent.getStringExtra(EXTRA_SUBMISSION_ID).orEmpty()
        if (submissionId.isBlank()) {
            Toast.makeText(this, "ID pengajuan tidak ditemukan", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        setupListeners()
        loadSubmission()
    }

    private fun loadSubmission() {
        val db = SigapLocalDb.getInstance(this)
        booking = db.getBookingById(submissionId)
        val item = booking
        if (item == null) {
            Toast.makeText(this, "Data pengajuan tidak ditemukan", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        binding.tvDetailId.text = "ID: ${item.id}  •  Kategori: ${item.kategori}"
        binding.tvDetailNamaAset.text = item.namaAset
        binding.tvDetailTanggal.text = "Tanggal: ${item.tanggalMulai} s.d. ${item.tanggalSelesai}"
        binding.tvDetailWaktu.text = "Waktu: ${item.jamMulai} - ${item.jamSelesai}"

        fotoBuktiPath = item.fotoBuktiUrl.orEmpty()
        if (fotoBuktiPath.isNotBlank() && File(fotoBuktiPath).exists()) {
            tampilkanFotoTersimpan()
        } else {
            binding.ivBuktiPengembalian.setImageDrawable(null)
            binding.tvStatusBukti.text = "Foto bukti belum dipilih"
            binding.tvStatusBukti.setTextColor(android.graphics.Color.RED)
        }

        val qrContent = item.qrPayload?.takeIf { it.isNotBlank() }
            ?: "SIGAP|${item.id}|${item.kategori}|${item.namaAset}"
        generateQrCode(qrContent)
        updateStatusDisplay()
    }

    private fun generateQrCode(content: String) {
        try {
            val size = 600
            val bitMatrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, size, size)
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.RGB_565)
            for (x in 0 until size) {
                for (y in 0 until size) {
                    bitmap.setPixel(
                        x,
                        y,
                        if (bitMatrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE
                    )
                }
            }
            binding.ivQrCode.setImageBitmap(bitmap)
        } catch (_: Exception) {
            Toast.makeText(this, "QR Code gagal dibuat", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupListeners() {
        binding.btnSimulasiSetujui.setOnClickListener {
            val item = booking ?: return@setOnClickListener
            if (item.status != "Menunggu") {
                Toast.makeText(this, "Pengajuan tidak lagi berstatus Menunggu", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            updateStatus("Disetujui", "Disetujui untuk demonstrasi / simulasi.")
        }

        binding.btnCheckIn.setOnClickListener {
            val item = booking ?: return@setOnClickListener
            if (item.status != "Disetujui") {
                Toast.makeText(this, "Pengajuan harus disetujui sebelum check-in", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val now = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date())
            updateStatus("Dipinjam", waktuCheckIn = now)
        }

        binding.btnAmbilFoto.setOnClickListener {
            val item = booking ?: return@setOnClickListener
            if (item.status != "Dipinjam") {
                Toast.makeText(this, "Foto bukti hanya saat status Dipinjam", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            cameraLauncher.launch(null)
        }

        binding.btnPilihGaleri.setOnClickListener {
            val item = booking ?: return@setOnClickListener
            if (item.status != "Dipinjam") {
                Toast.makeText(this, "Foto bukti hanya saat status Dipinjam", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            galleryLauncher.launch("image/*")
        }

        binding.btnCheckOut.setOnClickListener {
            val item = booking ?: return@setOnClickListener
            if (item.status != "Dipinjam") {
                Toast.makeText(this, "Transaksi belum dalam status Dipinjam", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val file = File(fotoBuktiPath)
            if (fotoBuktiPath.isBlank() || !file.exists()) {
                Toast.makeText(this, "Upload foto bukti pengembalian terlebih dahulu", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }
            val now = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date())
            updateStatus("Dikembalikan", waktuCheckOut = now, fotoPath = fotoBuktiPath)
        }

        binding.btnBeriRating.setOnClickListener {
            val item = booking ?: return@setOnClickListener
            if (item.status != "Dikembalikan") return@setOnClickListener
            startActivity(
                Intent(this, RatingUlasanActivity::class.java).apply {
                    putExtra(RatingUlasanActivity.EXTRA_SUBMISSION_ID, item.id)
                }
            )
        }
    }

    private fun updateStatus(
        newStatus: String,
        catatan: String? = null,
        waktuCheckIn: String? = null,
        waktuCheckOut: String? = null,
        fotoPath: String? = null
    ) {
        lifecycleScope.launch {
            SigapApiClient.updateStatusPengajuan(
                context = this@DetailPeminjamanActivity,
                pengajuanId = submissionId,
                newStatus = newStatus,
                catatanAdmin = catatan,
                waktuCheckIn = waktuCheckIn,
                waktuCheckOut = waktuCheckOut,
                fotoBuktiPath = fotoPath
            )
            PeminjamanAktifWidgetProvider.updateAllWidgets(this@DetailPeminjamanActivity)
            loadSubmission()
            Toast.makeText(this@DetailPeminjamanActivity, "Status diperbarui: $newStatus", Toast.LENGTH_SHORT).show()
        }
    }

    private fun simpanFotoBukti(bitmap: Bitmap) {
        try {
            val namaFile = "bukti_${submissionId.replace(Regex("[^A-Za-z0-9_-]"), "_")}.jpg"
            val file = File(filesDir, namaFile)
            FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 85, it) }
            fotoBuktiPath = file.absolutePath

            val current = booking ?: return
            val updated = current.copy(fotoBuktiUrl = fotoBuktiPath)
            SigapLocalDb.getInstance(this).upsertBooking(this, updated)
            booking = updated

            binding.ivBuktiPengembalian.setImageBitmap(bitmap)
            binding.tvStatusBukti.text = "✓ Foto bukti berhasil disimpan"
            binding.tvStatusBukti.setTextColor(android.graphics.Color.rgb(21, 128, 61))
            updateStatusDisplay()
        } catch (_: Exception) {
            Toast.makeText(this, "Gagal menyimpan foto bukti", Toast.LENGTH_SHORT).show()
        }
    }

    private fun tampilkanFotoTersimpan() {
        val file = File(fotoBuktiPath)
        if (file.exists()) {
            BitmapFactory.decodeFile(file.absolutePath)?.let {
                binding.ivBuktiPengembalian.setImageBitmap(it)
                binding.tvStatusBukti.text = "✓ Foto bukti sudah tersedia"
                binding.tvStatusBukti.setTextColor(android.graphics.Color.rgb(21, 128, 61))
            }
        }
    }

    private fun updateStatusDisplay() {
        val item = booking ?: return
        val status = item.status
        binding.tvDetailStatus.text = "Status: $status"

        binding.btnSimulasiSetujui.isEnabled = status == "Menunggu"
        binding.btnCheckIn.isEnabled = status == "Disetujui" && item.waktuCheckIn.isNullOrBlank()

        val bolehUpload = status == "Dipinjam" && item.waktuCheckOut.isNullOrBlank()
        binding.btnAmbilFoto.isEnabled = bolehUpload
        binding.btnPilihGaleri.isEnabled = bolehUpload

        val fileFoto = File(fotoBuktiPath)
        binding.btnCheckOut.isEnabled = status == "Dipinjam" && fotoBuktiPath.isNotBlank() && fileFoto.exists()

        val sudahRating = SigapLocalDb.getInstance(this)
            .getReviewsForAsset(item.asetId)
            .any { it.pengajuanId == item.id }

        binding.btnBeriRating.visibility = if (status == "Dikembalikan") View.VISIBLE else View.GONE
        binding.btnBeriRating.text = if (sudahRating) "Ulasan Sudah Terkirim" else "Beri Rating & Ulasan"
        binding.btnBeriRating.isEnabled = status == "Dikembalikan" && !sudahRating
    }

    override fun onResume() {
        super.onResume()
        if (::binding.isInitialized && submissionId.isNotBlank()) {
            loadSubmission()
        }
    }

    companion object {
        const val EXTRA_SUBMISSION_ID = "extra_submission_id"
    }
}
