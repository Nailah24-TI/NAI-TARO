package com.example.nai_taro

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.nai_taro.core.AsetSarpras
import com.example.nai_taro.core.NetworkMonitor
import com.example.nai_taro.core.PengajuanAset
import com.example.nai_taro.core.SessionManager
import com.example.nai_taro.core.SigapApiClient
import com.example.nai_taro.core.SigapKategori
import com.example.nai_taro.core.SigapLocalDb
import com.example.nai_taro.databinding.ActivityPengajuanBarangBinding
import com.example.nai_taro.widget.PeminjamanAktifWidgetProvider
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID

class PengajuanBarangActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPengajuanBarangBinding

    private var currentStep = 1
    private val totalSteps = 3

    private var kategoriDipilih = ""
    private var preselectedAsetId: String? = null
    private var pengajuanIdEdit: String? = null

    private var semuaAset: List<AsetSarpras> = emptyList()
    private var asetFiltered: List<AsetSarpras> = emptyList()
    private var semuaBooking: List<PengajuanAset> = emptyList()

    private var tanggalMulai = ""
    private var tanggalSelesai = ""
    private var jamMulai = "08:00"
    private var jamSelesai = "10:00"
    private var sedangProses = false

    private val modeEdit: Boolean
        get() = !pengajuanIdEdit.isNullOrBlank()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPengajuanBarangBinding.inflate(layoutInflater)
        setContentView(binding.root)

        pengajuanIdEdit = intent.getStringExtra("pengajuan_id")
        kategoriDipilih = intent.getStringExtra("jenis_peminjaman") ?: ""
        preselectedAsetId = intent.getStringExtra("aset_id")

        setupListeners()
        loadInitialData()
        showStep()
    }

    private fun setupListeners() {
        binding.radioGroupJenis.setOnCheckedChangeListener { _, checkedId ->
            kategoriDipilih = when (checkedId) {
                R.id.rbBarang -> SigapKategori.BARANG
                R.id.rbRuangan -> SigapKategori.RUANGAN
                R.id.rbLab -> SigapKategori.LAB
                R.id.rbAsrama -> SigapKategori.ASRAMA
                R.id.rbLapangan -> SigapKategori.LAPANGAN
                else -> ""
            }
            if (kategoriDipilih.isNotEmpty()) {
                filterAsetByKategori()
            }
        }

        binding.spinnerAset.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (position in asetFiltered.indices) {
                    tampilkanInfoAset(asetFiltered[position])
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        binding.btnTanggalMulai.setOnClickListener { showDatePicker(false) }
        binding.btnTanggalKembali.setOnClickListener {
            if (tanggalMulai.isEmpty()) toast("Pilih tanggal peminjaman terlebih dahulu")
            else showDatePicker(true)
        }
        binding.btnJamMulai.setOnClickListener { showTimePicker(true) }
        binding.btnJamSelesai.setOnClickListener { showTimePicker(false) }

        binding.btnKembali.setOnClickListener {
            if (sedangProses) return@setOnClickListener
            if (currentStep > 1) {
                currentStep--
                showStep()
            } else {
                showCancelDialog()
            }
        }

        binding.btnLanjut.setOnClickListener {
            if (sedangProses) return@setOnClickListener
            when (currentStep) {
                1 -> {
                    if (kategoriDipilih.isEmpty()) {
                        toast("Silakan pilih salah satu dari 5 kategori aset.")
                    } else {
                        filterAsetByKategori()
                        currentStep = 2
                        showStep()
                    }
                }

                2 -> validateStepTwoAndCheckConflict()
                3 -> saveSubmission()
            }
        }
    }

    private fun loadInitialData() {
        lifecycleScope.launch {
            semuaAset = SigapApiClient.fetchSemuaAset(this@PengajuanBarangActivity)
            semuaBooking = SigapApiClient.fetchSemuaPengajuan(this@PengajuanBarangActivity, null)

            if (modeEdit) {
                val existing = SigapLocalDb.getInstance(this@PengajuanBarangActivity)
                    .getBookingById(pengajuanIdEdit!!)
                if (existing != null) {
                    kategoriDipilih = existing.kategori
                    preselectedAsetId = existing.asetId
                    tanggalMulai = existing.tanggalMulai
                    tanggalSelesai = existing.tanggalSelesai
                    jamMulai = existing.jamMulai
                    jamSelesai = existing.jamSelesai
                    binding.btnTanggalMulai.text = formatTanggal(tanggalMulai)
                    binding.btnTanggalKembali.text = formatTanggal(tanggalSelesai)
                    binding.btnJamMulai.text = jamMulai
                    binding.btnJamSelesai.text = jamSelesai
                    binding.etTujuan.setText(existing.keperluan)
                }
            }

            if (kategoriDipilih.isNotEmpty()) {
                checkRadioForKategori(kategoriDipilih)
                filterAsetByKategori()
                if (!preselectedAsetId.isNullOrBlank()) {
                    currentStep = 2
                    showStep()
                }
            }
        }
    }

    private fun checkRadioForKategori(kat: String) {
        val id = when (kat) {
            SigapKategori.BARANG -> R.id.rbBarang
            SigapKategori.RUANGAN -> R.id.rbRuangan
            SigapKategori.LAB -> R.id.rbLab
            SigapKategori.ASRAMA -> R.id.rbAsrama
            SigapKategori.LAPANGAN -> R.id.rbLapangan
            else -> -1
        }
        if (id != -1) binding.radioGroupJenis.check(id)
    }

    private fun filterAsetByKategori() {
        asetFiltered = semuaAset.filter {
            it.kategori.equals(kategoriDipilih, true) && !it.statusAset.equals("Maintenance", true)
        }
        val names = if (asetFiltered.isEmpty()) listOf("Belum ada aset tersedia") else asetFiltered.map { it.namaAset }
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, names)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerAset.adapter = adapter
        binding.spinnerAset.isEnabled = asetFiltered.isNotEmpty()

        val idx = if (!preselectedAsetId.isNullOrBlank()) {
            asetFiltered.indexOfFirst { it.id == preselectedAsetId }.coerceAtLeast(0)
        } else 0
        if (asetFiltered.isNotEmpty()) {
            binding.spinnerAset.setSelection(idx)
            tampilkanInfoAset(asetFiltered[idx])
        }

        val isBarangAtauAsrama = kategoriDipilih == SigapKategori.BARANG || kategoriDipilih == SigapKategori.ASRAMA
        binding.groupTanggalKembali.visibility = if (isBarangAtauAsrama) View.VISIBLE else View.GONE
        binding.groupJam.visibility = if (kategoriDipilih == SigapKategori.BARANG) View.GONE else View.VISIBLE
    }

    private fun tampilkanInfoAset(aset: AsetSarpras) {
        binding.tvInfoAset.text = """
            Nama: ${aset.namaAset}
            Kategori: ${aset.kategori}  •  Lokasi: ${aset.gedungLokasi ?: "-"}
            Kapasitas / Stok: ${aset.kapasitasStok}  •  Kondisi: ${aset.kondisi}
            Fasilitas: ${aset.fasilitas ?: "-"}
        """.trimIndent()

        val active = semuaBooking.filter {
            it.asetId == aset.id &&
                it.id != pengajuanIdEdit &&
                it.status.lowercase() in setOf("menunggu", "disetujui", "dipinjam")
        }

        binding.tvSlotTerbooking.text = if (active.isEmpty()) {
            "✓ Jadwal Terbooking: Belum ada peminjaman aktif pada aset ini."
        } else {
            "⚠ Jadwal Sudah Terisi:\n" + active.take(4).joinToString("\n") {
                "• ${it.tanggalMulai} (${it.jamMulai}-${it.jamSelesai}) [${it.status}]"
            }
        }
        binding.tvBentrokWarning.visibility = View.GONE
    }

    private fun showStep() {
        binding.step1.visibility = if (currentStep == 1) View.VISIBLE else View.GONE
        binding.step2.visibility = if (currentStep == 2) View.VISIBLE else View.GONE
        binding.step3.visibility = if (currentStep == 3) View.VISIBLE else View.GONE

        binding.progressWizard.max = totalSteps
        binding.progressWizard.progress = currentStep
        binding.tvStep.text = "Langkah $currentStep dari $totalSteps"
        binding.btnKembali.text = if (currentStep == 1) "Batal" else "Kembali"
        binding.btnLanjut.text = when {
            currentStep == totalSteps && modeEdit -> "Simpan Perubahan"
            currentStep == totalSteps -> "Kirim Pengajuan"
            else -> "Lanjut"
        }

        if (currentStep == 3) {
            binding.tvModeKoneksiWizard.text = if (NetworkMonitor.isNetworkAvailable(this)) {
                "Status: Online — Akan langsung dikirim ke Supabase & tersinkron ke Web."
            } else {
                "Status: Offline — Disimpan ke antrean lokal & akan otomatis dikirim saat online."
            }
        }
    }

    private fun validateStepTwoAndCheckConflict() {
        if (asetFiltered.isEmpty()) {
            toast("Belum ada aset tersedia pada kategori ini")
            return
        }
        val aset = asetFiltered[binding.spinnerAset.selectedItemPosition]
        if (tanggalMulai.isEmpty()) {
            toast("Pilih tanggal peminjaman terlebih dahulu")
            return
        }
        val isMultiDay = kategoriDipilih == SigapKategori.BARANG || kategoriDipilih == SigapKategori.ASRAMA
        val tglEnd = if (isMultiDay) tanggalSelesai else tanggalMulai
        if (isMultiDay && tanggalSelesai.isEmpty()) {
            toast("Pilih tanggal kembali terlebih dahulu")
            return
        }
        if (tglEnd < tanggalMulai) {
            toast("Tanggal selesai tidak boleh sebelum tanggal mulai")
            return
        }
        if (kategoriDipilih != SigapKategori.BARANG && jamSelesai <= jamMulai) {
            toast("Jam selesai harus setelah jam mulai")
            return
        }
        if (binding.etTujuan.text.toString().trim().isEmpty()) {
            binding.etTujuan.error = "Keperluan wajib diisi"
            binding.etTujuan.requestFocus()
            return
        }

        sedangProses = true
        binding.btnLanjut.isEnabled = false
        binding.btnLanjut.text = "Cek Jadwal..."

        lifecycleScope.launch {
            val conflict = SigapApiClient.cekJadwalBentrok(
                context = this@PengajuanBarangActivity,
                asetId = aset.id,
                tanggalMulai = tanggalMulai,
                tanggalSelesai = tglEnd,
                jamMulai = if (kategoriDipilih == SigapKategori.BARANG) "00:00" else jamMulai,
                jamSelesai = if (kategoriDipilih == SigapKategori.BARANG) "23:59" else jamSelesai,
                excludeId = pengajuanIdEdit
            )

            sedangProses = false
            binding.btnLanjut.isEnabled = true
            binding.btnLanjut.text = "Lanjut"

            if (conflict.bentrok) {
                binding.tvBentrokWarning.visibility = View.VISIBLE
                binding.tvBentrokWarning.text = "⛔ TIDAK DAPAT SUBMIT: ${conflict.pesanKonflik}"
                toast("Jadwal bentrok! Silakan pilih waktu atau aset lain.")
            } else {
                binding.tvBentrokWarning.visibility = View.GONE
                updateReview(aset, tglEnd)
                currentStep = 3
                showStep()
            }
        }
    }

    private fun updateReview(aset: AsetSarpras, tglEnd: String) {
        val keperluan = binding.etTujuan.text.toString().trim()
        binding.tvRingkasan.text = """
            RINGKASAN PENGAJUAN PEMINJAMAN

            Kategori: ${aset.kategori}
            Nama Aset: ${aset.namaAset}
            Lokasi: ${aset.gedungLokasi ?: "-"}
            Tanggal Mulai: ${formatTanggal(tanggalMulai)}
            Tanggal Selesai: ${formatTanggal(tglEnd)}
            Waktu: ${if (kategoriDipilih == SigapKategori.BARANG) "Harian" else "$jamMulai - $jamSelesai"}
            Keperluan: $keperluan
            Status Awal: Menunggu
        """.trimIndent()
    }

    private fun saveSubmission() {
        val aset = asetFiltered[binding.spinnerAset.selectedItemPosition]
        val isMultiDay = kategoriDipilih == SigapKategori.BARANG || kategoriDipilih == SigapKategori.ASRAMA
        val tglEnd = if (isMultiDay) tanggalSelesai else tanggalMulai
        val keperluan = binding.etTujuan.text.toString().trim()
        val userId = SessionManager.getUserId(this)

        sedangProses = true
        binding.btnLanjut.isEnabled = false
        binding.btnKembali.isEnabled = false
        binding.btnLanjut.text = "Menyimpan..."

        lifecycleScope.launch {
            val id = pengajuanIdEdit ?: UUID.randomUUID().toString()
            val booking = PengajuanAset(
                id = id,
                userId = userId,
                asetId = aset.id,
                kategori = aset.kategori,
                namaAset = aset.namaAset,
                tanggalMulai = tanggalMulai,
                tanggalSelesai = tglEnd,
                jamMulai = if (kategoriDipilih == SigapKategori.BARANG) "08:00" else jamMulai,
                jamSelesai = if (kategoriDipilih == SigapKategori.BARANG) "17:00" else jamSelesai,
                keperluan = keperluan,
                status = "Menunggu",
                qrPayload = "SIGAP|$id|${aset.kategori}|${aset.namaAset}"
            )

            val synced = SigapApiClient.submitPengajuan(this@PengajuanBarangActivity, booking)
            PeminjamanAktifWidgetProvider.updateAllWidgets(this@PengajuanBarangActivity)

            sedangProses = false
            binding.btnLanjut.isEnabled = true
            binding.btnKembali.isEnabled = true

            val msg = if (synced) {
                "Pengajuan ${aset.namaAset} berhasil dikirim ke server & siap dipantau real-time."
            } else {
                "Sedang offline: Pengajuan ${aset.namaAset} disimpan di perangkat dan akan tersinkron otomatis saat koneksi kembali."
            }

            AlertDialog.Builder(this@PengajuanBarangActivity)
                .setTitle(if (synced) "Pengajuan Berhasil" else "Disimpan (Mode Offline)")
                .setMessage(msg)
                .setCancelable(false)
                .setPositiveButton("Selesai") { _, _ -> finish() }
                .show()
        }
    }

    private fun showDatePicker(isReturn: Boolean) {
        val cal = Calendar.getInstance()
        val picker = DatePickerDialog(
            this,
            { _, year, month, day ->
                val c = Calendar.getInstance().apply {
                    set(year, month, day, 12, 0, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val iso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(c.time)
                val disp = SimpleDateFormat("dd MMMM yyyy", Locale("id", "ID")).format(c.time)

                if (isReturn) {
                    tanggalSelesai = iso
                    binding.btnTanggalKembali.text = disp
                } else {
                    tanggalMulai = iso
                    binding.btnTanggalMulai.text = disp
                    if (tanggalSelesai.isNotEmpty() && tanggalSelesai < tanggalMulai) {
                        tanggalSelesai = ""
                        binding.btnTanggalKembali.text = "Pilih tanggal kembali"
                    }
                }
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        )
        picker.datePicker.minDate = System.currentTimeMillis() - 1000
        picker.show()
    }

    private fun showTimePicker(isStart: Boolean) {
        val cal = Calendar.getInstance()
        TimePickerDialog(
            this,
            { _, hour, minute ->
                val t = String.format(Locale.US, "%02d:%02d", hour, minute)
                if (isStart) {
                    jamMulai = t
                    binding.btnJamMulai.text = t
                } else {
                    if (t <= jamMulai) {
                        toast("Jam selesai harus setelah jam mulai")
                    } else {
                        jamSelesai = t
                        binding.btnJamSelesai.text = t
                    }
                }
            },
            cal.get(Calendar.HOUR_OF_DAY),
            cal.get(Calendar.MINUTE),
            true
        ).show()
    }

    private fun formatTanggal(tanggal: String): String {
        return try {
            val d = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(tanggal)
            SimpleDateFormat("dd MMMM yyyy", Locale("id", "ID")).format(d!!)
        } catch (_: Exception) {
            tanggal
        }
    }

    private fun showCancelDialog() {
        AlertDialog.Builder(this)
            .setTitle("Batalkan Pengajuan?")
            .setMessage("Data yang sudah diisi tidak akan disimpan.")
            .setNegativeButton("Lanjut Mengisi", null)
            .setPositiveButton("Batalkan") { _, _ -> finish() }
            .show()
    }

    private fun toast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
    }
}
