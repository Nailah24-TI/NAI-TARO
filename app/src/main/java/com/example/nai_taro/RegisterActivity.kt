
package com.example.nai_taro

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.nai_taro.databinding.ActivityRegisterBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnKembaliLogin.setOnClickListener {
            finish()
        }

        binding.btnDaftar.setOnClickListener {
            daftarAkun()
        }
    }

    private fun daftarAkun() {

        val nama = binding.etNama.text.toString().trim()
        val nomorInput = binding.etHandphone.text.toString().trim()
        val username = binding.etUsername.text.toString().trim()
        val password = binding.etPassword.text.toString()

        if (
            nama.isEmpty() ||
            nomorInput.isEmpty() ||
            username.isEmpty() ||
            password.isEmpty()
        ) {
            tampilkanPesan(
                "Registrasi Gagal",
                "Semua data wajib diisi."
            )
            return
        }

        if (username.length < 4) {
            tampilkanPesan(
                "Username Tidak Valid",
                "Username minimal terdiri dari 4 karakter."
            )
            return
        }

        if (password.length < 6) {
            tampilkanPesan(
                "Password Tidak Valid",
                "Password minimal terdiri dari 6 karakter."
            )
            return
        }

        // Mengubah nomor HP menjadi format 628
        val nomorHp = when {
            nomorInput.startsWith("08") ->
                "62" + nomorInput.substring(1)

            nomorInput.startsWith("+62") ->
                nomorInput.substring(1)

            nomorInput.startsWith("62") ->
                nomorInput

            else -> ""
        }

        if (
            nomorHp.isEmpty() ||
            nomorHp.length < 10 ||
            !nomorHp.all { it.isDigit() }
        ) {
            tampilkanPesan(
                "Nomor HP Tidak Valid",
                "Masukkan nomor HP Indonesia yang benar."
            )
            return
        }

        // Email internal untuk Supabase Auth
        val emailInternal = "$nomorHp@sigap.example.com"

        binding.btnDaftar.isEnabled = false

        lifecycleScope.launch {
            try {

                val supabase = SupabaseClient.client

                // 1. Membuat akun melalui Supabase Email Auth
                supabase.auth.signUpWith(Email) {
                    email = emailInternal
                    this.password = password
                }

                // 2. Mengambil user yang berhasil didaftarkan
                val user = supabase.auth.currentUserOrNull()

                if (user == null) {
                    throw Exception(
                        "Akun berhasil diproses, tetapi sesi pengguna " +
                                "belum tersedia. Periksa pengaturan Confirm Email."
                    )
                }

                // 3. Menyimpan profil ke tabel users
                val dataUser = buildJsonObject {
                    put("id", user.id)
                    put("nama", nama)
                    put("no_hp", nomorHp)
                    put("username", username)
                }

                supabase.from("users").insert(dataUser)

                // 4. Menampilkan pesan berhasil
                MaterialAlertDialogBuilder(this@RegisterActivity)
                    .setTitle("Registrasi Berhasil")
                    .setMessage(
                        "Akun SIGAP berhasil dibuat. " +
                                "Silakan login menggunakan nomor HP dan password."
                    )
                    .setCancelable(false)
                    .setPositiveButton("OK") { _, _ ->

                        startActivity(
                            Intent(
                                this@RegisterActivity,
                                AuthActivity::class.java
                            ).apply {
                                flags =
                                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                                            Intent.FLAG_ACTIVITY_SINGLE_TOP
                            }
                        )

                        finish()
                    }
                    .show()

            } catch (e: Exception) {

                tampilkanPesan(
                    "Registrasi Gagal",
                    e.message ?: "Terjadi kesalahan saat membuat akun."
                )

            } finally {
                binding.btnDaftar.isEnabled = true
            }
        }
    }

    private fun tampilkanPesan(
        judul: String,
        pesan: String
    ) {
        MaterialAlertDialogBuilder(this)
            .setTitle(judul)
            .setMessage(pesan)
            .setPositiveButton("OK", null)
            .show()
    }
}
