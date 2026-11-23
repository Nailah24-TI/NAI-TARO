
package com.example.nai_taro

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.nai_taro.databinding.ActivityBarangBinding
import kotlinx.coroutines.launch

class BarangActivity : AppCompatActivity() {

    private lateinit var binding: ActivityBarangBinding

    private var daftarBarang: List<Barang> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityBarangBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Tombol kembali
        binding.btnKembali.setOnClickListener {
            finish()
        }

        // Memuat daftar barang dari Supabase
        loadBarang()
    }

    private fun loadBarang() {

        binding.progressBarang.visibility = View.VISIBLE
        binding.listBarang.visibility = View.GONE
        binding.tvKosong.visibility = View.GONE

        lifecycleScope.launch {
            try {

                // Mengambil semua data barang dari Supabase
                val semuaBarang = BarangService.getSemuaBarang()

                // Hanya menampilkan barang yang tersedia dan kondisinya baik
                daftarBarang = semuaBarang.filter { barang ->
                    barang.jumlah > 0 &&
                            barang.kondisi.equals("Baik", ignoreCase = true)
                }

                binding.progressBarang.visibility = View.GONE

                // Jika tidak ada barang tersedia
                if (daftarBarang.isEmpty()) {
                    binding.tvKosong.visibility = View.VISIBLE
                    binding.tvKosong.text =
                        "Belum ada barang dalam kondisi baik yang tersedia."

                    return@launch
                }

                // Menampilkan informasi setiap barang
                val informasiBarang = daftarBarang.map { barang ->
                    """
                    ${barang.namaBarang}

                    Kategori: ${barang.kategori}
                    Jumlah tersedia: ${barang.jumlah}
                    Kondisi: ${barang.kondisi}
                    Keterangan: ${barang.keterangan ?: "-"}
                    """.trimIndent()
                }

                // Adapter untuk ListView
                val adapter = ArrayAdapter(
                    this@BarangActivity,
                    android.R.layout.simple_list_item_1,
                    informasiBarang
                )

                binding.listBarang.adapter = adapter
                binding.listBarang.visibility = View.VISIBLE

                // Klik barang untuk membuka halaman pengajuan
                binding.listBarang.setOnItemClickListener { _, _, position, _ ->

                    val barangDipilih = daftarBarang[position]

                    val intent = Intent(
                        this@BarangActivity,
                        PengajuanBarangActivity::class.java
                    )

                    intent.putExtra("barang_id", barangDipilih.id)
                    intent.putExtra("nama_barang", barangDipilih.namaBarang)

                    startActivity(intent)
                }

            } catch (e: Exception) {

                binding.progressBarang.visibility = View.GONE
                binding.tvKosong.visibility = View.VISIBLE
                binding.tvKosong.text =
                    "Gagal memuat barang: ${e.message}"

                Toast.makeText(
                    this@BarangActivity,
                    "Gagal mengambil data barang: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
}
