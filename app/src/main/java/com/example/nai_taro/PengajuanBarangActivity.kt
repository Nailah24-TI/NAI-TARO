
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
import com.example.nai_taro.databinding.ActivityPengajuanBarangBinding
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class PengajuanBarangActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPengajuanBarangBinding

    private var currentStep = 1
    private val totalSteps = 3

    private var jenisPeminjaman = ""

    private var daftarBarang: List<Barang> = emptyList()
    private var daftarRuangan: List<Ruangan> = emptyList()

    private var tanggalPengajuan = ""
    private var tanggalKembali = ""

    private var tanggalRuangan = ""
    private var jamMulai = ""
    private var jamSelesai = ""

    private var sedangMengirim = false
    private var barangSedangDimuat = false
    private var ruanganSedangDimuat = false

    // Mode edit
    private var pengajuanIdEdit: String? = null
    private var editDataSudahDimuat = false

    private val modeEdit: Boolean
        get() = !pengajuanIdEdit.isNullOrEmpty()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityPengajuanBarangBinding.inflate(layoutInflater)
        setContentView(binding.root)

        pengajuanIdEdit = intent.getStringExtra("pengajuan_id")
        jenisPeminjaman = intent.getStringExtra("jenis_peminjaman") ?: ""

        setupListener()
        showStep()

        loadBarang()
        loadRuangan()
    }

    // =====================================================
    // LISTENER
    // =====================================================

    private fun setupListener() {

        binding.radioGroupJenis.setOnCheckedChangeListener { _, checkedId ->
            jenisPeminjaman = when (checkedId) {
                R.id.rbBarang -> "Barang"
                R.id.rbRuangan -> "Ruangan"
                else -> ""
            }
        }

        binding.spinnerBarang.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {

                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    if (position in daftarBarang.indices) {
                        tampilkanInfoBarang(daftarBarang[position])
                    }
                }

                override fun onNothingSelected(parent: AdapterView<*>?) {
                    binding.tvInfoBarang.text =
                        "Belum ada barang yang dipilih."
                }
            }

        binding.spinnerRuangan.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {

                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    if (position in daftarRuangan.indices) {
                        tampilkanInfoRuangan(daftarRuangan[position])
                    }
                }

                override fun onNothingSelected(parent: AdapterView<*>?) {
                    binding.tvInfoRuangan.text =
                        "Belum ada ruangan yang dipilih."
                }
            }

        binding.btnTanggal.setOnClickListener {
            showDatePicker(false)
        }

        binding.btnTanggalKembali.setOnClickListener {
            if (tanggalPengajuan.isEmpty()) {
                toast("Pilih tanggal peminjaman terlebih dahulu")
            } else {
                showDatePicker(true)
            }
        }

        binding.btnTanggalRuangan.setOnClickListener {
            showDatePickerRuangan()
        }

        binding.btnJamMulai.setOnClickListener {
            showTimePicker(true)
        }

        binding.btnJamSelesai.setOnClickListener {
            if (jamMulai.isEmpty()) {
                toast("Pilih jam mulai terlebih dahulu")
            } else {
                showTimePicker(false)
            }
        }

        binding.btnKembali.setOnClickListener {

            if (sedangMengirim) return@setOnClickListener

            if (currentStep > 1) {
                currentStep--
                showStep()
            } else {
                showCancelDialog()
            }
        }

        binding.btnLanjut.setOnClickListener {

            if (sedangMengirim) return@setOnClickListener

            when (currentStep) {

                1 -> {
                    if (validateStepOne()) {
                        currentStep = 2
                        showStep()
                    }
                }

                2 -> {
                    if (validateStepTwo()) {
                        updateReview()
                        currentStep = 3
                        showStep()
                    }
                }

                3 -> {
                    saveSubmission()
                }
            }
        }
    }

    // =====================================================
    // LOAD BARANG
    // =====================================================

    private fun loadBarang() {

        barangSedangDimuat = true
        binding.spinnerBarang.isEnabled = false

        lifecycleScope.launch {
            try {

                daftarBarang = BarangService.getSemuaBarang()
                    .filter {
                        it.jumlah > 0 &&
                                it.kondisi.equals("Baik", ignoreCase = true)
                    }

                if (daftarBarang.isEmpty()) {

                    binding.tvInfoBarang.text =
                        "Belum ada barang dalam kondisi baik yang tersedia."

                } else {

                    pasangAdapterBarang()
                }

            } catch (e: Exception) {

                binding.tvInfoBarang.text =
                    "Gagal mengambil data barang dari Supabase."

                toast("Gagal memuat barang: ${e.message}")

            } finally {

                barangSedangDimuat = false
                cobaMuatDataEdit()
            }
        }
    }

    private fun pasangAdapterBarang() {

        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            daftarBarang.map { it.namaBarang }
        )

        adapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        binding.spinnerBarang.adapter = adapter
        binding.spinnerBarang.isEnabled = daftarBarang.isNotEmpty()

        if (daftarBarang.isNotEmpty()) {
            tampilkanInfoBarang(daftarBarang[0])
        }
    }

    private fun tampilkanInfoBarang(barang: Barang) {

        binding.tvInfoBarang.text = """
            Nama Barang: ${barang.namaBarang}

            Kategori: ${barang.kategori}

            Jumlah Tersedia: ${barang.jumlah}

            Kondisi: ${barang.kondisi}

            Keterangan: ${barang.keterangan ?: "-"}
        """.trimIndent()
    }

    // =====================================================
    // LOAD RUANGAN
    // =====================================================

    private fun loadRuangan() {

        ruanganSedangDimuat = true
        binding.spinnerRuangan.isEnabled = false

        lifecycleScope.launch {
            try {

                daftarRuangan = RuanganService.getRuanganTersedia()

                if (daftarRuangan.isEmpty()) {

                    binding.tvInfoRuangan.text =
                        "Belum ada ruangan yang tersedia."

                } else {

                    pasangAdapterRuangan()
                }

            } catch (e: Exception) {

                binding.tvInfoRuangan.text =
                    "Gagal mengambil data ruangan dari Supabase."

                toast("Gagal memuat ruangan: ${e.message}")

            } finally {

                ruanganSedangDimuat = false
                cobaMuatDataEdit()
            }
        }
    }

    private fun pasangAdapterRuangan() {

        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            daftarRuangan.map { it.namaRuangan }
        )

        adapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        binding.spinnerRuangan.adapter = adapter
        binding.spinnerRuangan.isEnabled = daftarRuangan.isNotEmpty()

        if (daftarRuangan.isNotEmpty()) {
            tampilkanInfoRuangan(daftarRuangan[0])
        }
    }

    private fun tampilkanInfoRuangan(ruangan: Ruangan) {

        binding.tvInfoRuangan.text = """
            Nama Ruangan: ${ruangan.namaRuangan}

            Gedung: ${ruangan.gedung ?: "-"}

            Kapasitas: ${ruangan.kapasitas ?: 0} orang

            Fasilitas: ${ruangan.fasilitas ?: "-"}

            Keterangan: ${ruangan.keterangan ?: "-"}
        """.trimIndent()
    }

    // =====================================================
    // MEMUAT DATA LAMA UNTUK EDIT
    // =====================================================

    private fun cobaMuatDataEdit() {

        if (!modeEdit) return
        if (barangSedangDimuat || ruanganSedangDimuat) return
        if (editDataSudahDimuat) return

        editDataSudahDimuat = true
        loadDataEdit()
    }

    private fun loadDataEdit() {

        val id = pengajuanIdEdit ?: return

        lifecycleScope.launch {
            try {

                val userId = SupabaseClient.client
                    .auth.currentUserOrNull()
                    ?.id
                    ?: run {
                        toast("Sesi login tidak ditemukan.")
                        return@launch
                    }

                when (jenisPeminjaman) {

                    "Barang" -> {

                        val data = SupabaseClient.client
                            .from("pengajuan_peminjaman")
                            .select {
                                filter {
                                    eq("id", id)
                                    eq("user_id", userId)
                                    eq("status", "Menunggu")
                                }
                            }
                            .decodeSingle<PengajuanSaya>()

                        // Pastikan barang lama tetap bisa dipilih
                        // meskipun tidak masuk daftar barang tersedia.
                        if (daftarBarang.none { it.id == data.barangId }) {

                            val semuaBarang = BarangService.getSemuaBarang()
                            val barangLama = semuaBarang.find {
                                it.id == data.barangId
                            }

                            if (barangLama != null) {
                                daftarBarang = daftarBarang + barangLama
                                pasangAdapterBarang()
                            }
                        }

                        val posisi = daftarBarang.indexOfFirst {
                            it.id == data.barangId
                        }

                        if (posisi == -1) {
                            toast("Barang pada pengajuan lama tidak ditemukan.")
                            return@launch
                        }

                        binding.radioGroupJenis.check(R.id.rbBarang)
                        binding.spinnerBarang.setSelection(posisi)

                        tanggalPengajuan = data.tanggalPengajuan
                        tanggalKembali = data.tanggalKembali

                        binding.btnTanggal.text =
                            formatTanggal(tanggalPengajuan)

                        binding.btnTanggalKembali.text =
                            formatTanggal(tanggalKembali)

                        binding.etTujuan.setText(data.keperluan)
                    }

                    "Ruangan" -> {

                        val data = SupabaseClient.client
                            .from("pengajuan_ruangan")
                            .select {
                                filter {
                                    eq("id", id)
                                    eq("user_id", userId)
                                    eq("status", "Menunggu")
                                }
                            }
                            .decodeSingle<PengajuanRuanganSaya>()

                        // Pastikan ruangan lama tetap bisa dipilih.
                        if (daftarRuangan.none { it.id == data.ruanganId }) {

                            val semuaRuangan =
                                RuanganService.getSemuaRuangan()

                            val ruanganLama = semuaRuangan.find {
                                it.id == data.ruanganId
                            }

                            if (ruanganLama != null) {
                                daftarRuangan = daftarRuangan + ruanganLama
                                pasangAdapterRuangan()
                            }
                        }

                        val posisi = daftarRuangan.indexOfFirst {
                            it.id == data.ruanganId
                        }

                        if (posisi == -1) {
                            toast("Ruangan pada pengajuan lama tidak ditemukan.")
                            return@launch
                        }

                        binding.radioGroupJenis.check(R.id.rbRuangan)
                        binding.spinnerRuangan.setSelection(posisi)

                        tanggalRuangan = data.tanggalPeminjaman
                        jamMulai = data.jamMulai
                        jamSelesai = data.jamSelesai

                        binding.btnTanggalRuangan.text =
                            formatTanggal(tanggalRuangan)

                        binding.btnJamMulai.text = jamMulai
                        binding.btnJamSelesai.text = jamSelesai

                        binding.etKeperluanRuangan.setText(data.keperluan)
                    }

                    else -> {
                        toast("Jenis pengajuan tidak dikenali.")
                        return@launch
                    }
                }

                currentStep = 2
                showStep()

                toast("Data pengajuan lama berhasil dimuat.")

            } catch (e: Exception) {

                toast(
                    "Gagal memuat data pengajuan: ${e.message}"
                )
            }
        }
    }

    // =====================================================
    // TAMPILAN WIZARD
    // =====================================================

    private fun showStep() {

        binding.step1.visibility =
            if (currentStep == 1) View.VISIBLE else View.GONE

        binding.step2.visibility =
            if (currentStep == 2) View.VISIBLE else View.GONE

        binding.step3.visibility =
            if (currentStep == 3) View.VISIBLE else View.GONE

        binding.formBarang.visibility =
            if (currentStep == 2 && jenisPeminjaman == "Barang") {
                View.VISIBLE
            } else {
                View.GONE
            }

        binding.formRuangan.visibility =
            if (currentStep == 2 && jenisPeminjaman == "Ruangan") {
                View.VISIBLE
            } else {
                View.GONE
            }

        binding.progressWizard.max = totalSteps
        binding.progressWizard.progress = currentStep

        binding.tvStep.text =
            "Langkah $currentStep dari $totalSteps"

        binding.btnKembali.text =
            if (currentStep == 1) "Batal" else "Kembali"

        binding.btnLanjut.text = when {
            currentStep == totalSteps && modeEdit ->
                "Simpan Perubahan"

            currentStep == totalSteps ->
                "Kirim Pengajuan"

            else ->
                "Lanjut"
        }
    }

    // =====================================================
    // VALIDASI LANGKAH 1
    // =====================================================

    private fun validateStepOne(): Boolean {

        if (jenisPeminjaman.isEmpty()) {
            toast("Silakan pilih jenis peminjaman terlebih dahulu")
            return false
        }

        if (jenisPeminjaman == "Barang") {

            if (barangSedangDimuat) {
                toast("Sedang memuat daftar barang")
                return false
            }

            if (daftarBarang.isEmpty()) {
                toast("Belum ada barang yang tersedia")
                return false
            }
        }

        if (jenisPeminjaman == "Ruangan") {

            if (ruanganSedangDimuat) {
                toast("Sedang memuat daftar ruangan")
                return false
            }

            if (daftarRuangan.isEmpty()) {
                toast("Belum ada ruangan yang tersedia")
                return false
            }
        }

        return true
    }

    // =====================================================
    // VALIDASI LANGKAH 2
    // =====================================================

    private fun validateStepTwo(): Boolean {

        if (jenisPeminjaman == "Barang") {

            if (daftarBarang.isEmpty()) {
                toast("Belum ada barang yang tersedia")
                return false
            }

            if (binding.spinnerBarang.selectedItemPosition !in daftarBarang.indices) {
                toast("Silakan pilih barang")
                return false
            }

            if (tanggalPengajuan.isEmpty()) {
                toast("Silakan pilih tanggal peminjaman")
                return false
            }

            if (tanggalKembali.isEmpty()) {
                toast("Silakan pilih tanggal kembali")
                return false
            }

            if (tanggalKembali < tanggalPengajuan) {
                toast("Tanggal kembali tidak boleh sebelum tanggal peminjaman")
                return false
            }

            if (binding.etTujuan.text.toString().trim().isEmpty()) {
                binding.etTujuan.error = "Keperluan wajib diisi"
                binding.etTujuan.requestFocus()
                return false
            }
        }

        if (jenisPeminjaman == "Ruangan") {

            if (daftarRuangan.isEmpty()) {
                toast("Belum ada ruangan yang tersedia")
                return false
            }

            if (binding.spinnerRuangan.selectedItemPosition !in daftarRuangan.indices) {
                toast("Silakan pilih ruangan")
                return false
            }

            if (tanggalRuangan.isEmpty()) {
                toast("Silakan pilih tanggal peminjaman ruangan")
                return false
            }

            if (jamMulai.isEmpty()) {
                toast("Silakan pilih jam mulai")
                return false
            }

            if (jamSelesai.isEmpty()) {
                toast("Silakan pilih jam selesai")
                return false
            }

            if (jamSelesai <= jamMulai) {
                toast("Jam selesai harus setelah jam mulai")
                return false
            }

            if (binding.etKeperluanRuangan.text.toString().trim().isEmpty()) {
                binding.etKeperluanRuangan.error = "Keperluan wajib diisi"
                binding.etKeperluanRuangan.requestFocus()
                return false
            }
        }

        return true
    }

    // =====================================================
    // DATE PICKER BARANG
    // =====================================================

    private fun showDatePicker(isReturn: Boolean) {

        val calendar = Calendar.getInstance()

        val datePicker = DatePickerDialog(
            this,
            { _, year, month, day ->

                val selectedCalendar = Calendar.getInstance().apply {
                    set(year, month, day, 12, 0, 0)
                    set(Calendar.MILLISECOND, 0)
                }

                val selectedDate = SimpleDateFormat(
                    "yyyy-MM-dd",
                    Locale.US
                ).format(selectedCalendar.time)

                val displayDate = SimpleDateFormat(
                    "dd MMMM yyyy",
                    Locale("id", "ID")
                ).format(selectedCalendar.time)

                if (isReturn) {

                    tanggalKembali = selectedDate
                    binding.btnTanggalKembali.text = displayDate

                } else {

                    tanggalPengajuan = selectedDate
                    binding.btnTanggal.text = displayDate

                    if (
                        tanggalKembali.isNotEmpty() &&
                        tanggalKembali < tanggalPengajuan
                    ) {
                        tanggalKembali = ""
                        binding.btnTanggalKembali.text =
                            "Pilih tanggal kembali"
                    }
                }
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        )

        datePicker.datePicker.minDate =
            if (isReturn) {
                parseTanggal(tanggalPengajuan)
                    ?: System.currentTimeMillis()
            } else {
                System.currentTimeMillis()
            }

        datePicker.show()
    }

    // =====================================================
    // DATE PICKER RUANGAN
    // =====================================================

    private fun showDatePickerRuangan() {

        val calendar = Calendar.getInstance()

        val datePicker = DatePickerDialog(
            this,
            { _, year, month, day ->

                val selectedCalendar = Calendar.getInstance().apply {
                    set(year, month, day, 12, 0, 0)
                    set(Calendar.MILLISECOND, 0)
                }

                tanggalRuangan = SimpleDateFormat(
                    "yyyy-MM-dd",
                    Locale.US
                ).format(selectedCalendar.time)

                binding.btnTanggalRuangan.text =
                    SimpleDateFormat(
                        "dd MMMM yyyy",
                        Locale("id", "ID")
                    ).format(selectedCalendar.time)
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        )

        datePicker.datePicker.minDate = System.currentTimeMillis()
        datePicker.show()
    }

    // =====================================================
    // TIME PICKER RUANGAN
    // =====================================================

    private fun showTimePicker(isStart: Boolean) {

        val calendar = Calendar.getInstance()

        val timePicker = TimePickerDialog(
            this,
            { _, hour, minute ->

                val selectedTime = String.format(
                    Locale.US,
                    "%02d:%02d",
                    hour,
                    minute
                )

                if (isStart) {

                    jamMulai = selectedTime
                    jamSelesai = ""

                    binding.btnJamMulai.text = selectedTime
                    binding.btnJamSelesai.text = "Pilih jam selesai"

                } else {

                    if (selectedTime <= jamMulai) {
                        toast("Jam selesai harus setelah jam mulai")
                        return@TimePickerDialog
                    }

                    jamSelesai = selectedTime
                    binding.btnJamSelesai.text = selectedTime
                }
            },
            calendar.get(Calendar.HOUR_OF_DAY),
            calendar.get(Calendar.MINUTE),
            true
        )

        timePicker.show()
    }

    // =====================================================
    // FORMAT TANGGAL
    // =====================================================

    private fun parseTanggal(tanggal: String): Long? {

        return try {
            SimpleDateFormat(
                "yyyy-MM-dd",
                Locale.US
            ).apply {
                isLenient = false
            }.parse(tanggal)?.time
        } catch (e: Exception) {
            null
        }
    }

    private fun formatTanggal(tanggal: String): String {

        return try {

            val date = SimpleDateFormat(
                "yyyy-MM-dd",
                Locale.US
            ).parse(tanggal)

            SimpleDateFormat(
                "dd MMMM yyyy",
                Locale("id", "ID")
            ).format(date!!)

        } catch (e: Exception) {
            tanggal
        }
    }

    // =====================================================
    // RINGKASAN PENGAJUAN
    // =====================================================

    private fun updateReview() {

        if (jenisPeminjaman == "Barang") {

            val posisi = binding.spinnerBarang.selectedItemPosition
            val barang = daftarBarang[posisi]

            val keperluan =
                binding.etTujuan.text.toString().trim()

            binding.tvRingkasan.text = """
                DETAIL PENGAJUAN PEMINJAMAN

                Jenis Peminjaman:
                Barang

                Nama Barang:
                ${barang.namaBarang}

                Kategori:
                ${barang.kategori}

                Tanggal Peminjaman:
                ${formatTanggal(tanggalPengajuan)}

                Tanggal Kembali:
                ${formatTanggal(tanggalKembali)}

                Keperluan:
                $keperluan

                Status:
                Menunggu
            """.trimIndent()

        } else {

            val posisi = binding.spinnerRuangan.selectedItemPosition
            val ruangan = daftarRuangan[posisi]

            val keperluan =
                binding.etKeperluanRuangan.text.toString().trim()

            binding.tvRingkasan.text = """
                DETAIL PENGAJUAN PEMINJAMAN

                Jenis Peminjaman:
                Ruangan

                Nama Ruangan:
                ${ruangan.namaRuangan}

                Gedung:
                ${ruangan.gedung ?: "-"}

                Kapasitas:
                ${ruangan.kapasitas ?: 0} orang

                Tanggal:
                ${formatTanggal(tanggalRuangan)}

                Jam Mulai:
                $jamMulai

                Jam Selesai:
                $jamSelesai

                Keperluan:
                $keperluan

                Status:
                Menunggu
            """.trimIndent()
        }
    }

    // =====================================================
    // SIMPAN / UPDATE PENGAJUAN
    // =====================================================

    private fun saveSubmission() {

        if (!validateStepOne() || !validateStepTwo()) {
            return
        }

        sedangMengirim = true

        binding.btnLanjut.isEnabled = false
        binding.btnKembali.isEnabled = false
        binding.btnLanjut.text =
            if (modeEdit) "Menyimpan..." else "Mengirim..."

        lifecycleScope.launch {

            try {

                val userId = SupabaseClient.client
                    .auth
                    .currentUserOrNull()
                    ?.id

                if (userId.isNullOrEmpty()) {
                    toast("Sesi login tidak ditemukan. Silakan login kembali.")
                    return@launch
                }

                if (jenisPeminjaman == "Barang") {

                    val barang = daftarBarang[
                        binding.spinnerBarang.selectedItemPosition
                    ]

                    val keperluan =
                        binding.etTujuan.text.toString().trim()

                    val dataPengajuan = PengajuanInsert(
                        userId = userId,
                        barangId = barang.id,
                        tanggalPengajuan = tanggalPengajuan,
                        tanggalKembali = tanggalKembali,
                        status = "Menunggu",
                        keperluan = keperluan
                    )

                    if (modeEdit) {

                        SupabaseClient.client
                            .from("pengajuan_peminjaman")
                            .update(dataPengajuan) {
                                filter {
                                    eq("id", pengajuanIdEdit!!)
                                    eq("user_id", userId)
                                    eq("status", "Menunggu")
                                }
                            }

                        tampilkanDialogBerhasil(
                            "Perubahan pengajuan barang berhasil disimpan.\n\n" +
                                    "Barang: ${barang.namaBarang}\n" +
                                    "Status: Menunggu",
                            true
                        )

                    } else {

                        PengajuanService.tambahPengajuan(dataPengajuan)

                        tampilkanDialogBerhasil(
                            "Pengajuan peminjaman barang berhasil dikirim.\n\n" +
                                    "Barang: ${barang.namaBarang}\n" +
                                    "Status: Menunggu",
                            false
                        )
                    }

                } else if (jenisPeminjaman == "Ruangan") {

                    val ruangan = daftarRuangan[
                        binding.spinnerRuangan.selectedItemPosition
                    ]

                    val keperluan =
                        binding.etKeperluanRuangan.text.toString().trim()

                    val dataPengajuan = PengajuanRuanganInsert(
                        userId = userId,
                        ruanganId = ruangan.id,
                        tanggalPeminjaman = tanggalRuangan,
                        jamMulai = jamMulai,
                        jamSelesai = jamSelesai,
                        keperluan = keperluan,
                        status = "Menunggu"
                    )

                    if (modeEdit) {

                        SupabaseClient.client
                            .from("pengajuan_ruangan")
                            .update(dataPengajuan) {
                                filter {
                                    eq("id", pengajuanIdEdit!!)
                                    eq("user_id", userId)
                                    eq("status", "Menunggu")
                                }
                            }

                        tampilkanDialogBerhasil(
                            "Perubahan pengajuan ruangan berhasil disimpan.\n\n" +
                                    "Ruangan: ${ruangan.namaRuangan}\n" +
                                    "Tanggal: ${formatTanggal(tanggalRuangan)}\n" +
                                    "Waktu: $jamMulai - $jamSelesai\n" +
                                    "Status: Menunggu",
                            true
                        )

                    } else {

                        PengajuanRuanganService.tambahPengajuan(dataPengajuan)

                        tampilkanDialogBerhasil(
                            "Pengajuan peminjaman ruangan berhasil dikirim.\n\n" +
                                    "Ruangan: ${ruangan.namaRuangan}\n" +
                                    "Tanggal: ${formatTanggal(tanggalRuangan)}\n" +
                                    "Waktu: $jamMulai - $jamSelesai\n" +
                                    "Status: Menunggu",
                            false
                        )
                    }
                }

            } catch (e: Exception) {

                toast(
                    "Gagal menyimpan pengajuan: ${e.message}"
                )

            } finally {

                sedangMengirim = false

                binding.btnLanjut.isEnabled = true
                binding.btnKembali.isEnabled = true

                binding.btnLanjut.text = when {
                    currentStep == totalSteps && modeEdit ->
                        "Simpan Perubahan"

                    currentStep == totalSteps ->
                        "Kirim Pengajuan"

                    else ->
                        "Lanjut"
                }
            }
        }
    }

    // =====================================================
    // DIALOG BERHASIL
    // =====================================================

    private fun tampilkanDialogBerhasil(
        pesan: String,
        isEdit: Boolean
    ) {

        AlertDialog.Builder(this)
            .setTitle(
                if (isEdit) "Perubahan Berhasil"
                else "Pengajuan Berhasil"
            )
            .setMessage(pesan)
            .setCancelable(false)
            .setPositiveButton("Selesai") { _, _ ->
                finish()
            }
            .show()
    }

    // =====================================================
    // DIALOG BATAL
    // =====================================================

    private fun showCancelDialog() {

        AlertDialog.Builder(this)
            .setTitle("Batalkan Pengajuan?")
            .setMessage("Data yang sudah diisi tidak akan disimpan.")
            .setNegativeButton("Lanjut Mengisi", null)
            .setPositiveButton("Batalkan") { _, _ ->
                finish()
            }
            .show()
    }

    // =====================================================
    // TOAST
    // =====================================================

    private fun toast(message: String) {

        Toast.makeText(
            this,
            message,
            Toast.LENGTH_LONG
        ).show()
    }
}
