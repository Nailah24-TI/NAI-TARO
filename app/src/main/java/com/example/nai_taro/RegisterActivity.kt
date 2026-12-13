package com.example.nai_taro

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.nai_taro.core.SessionManager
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

    private val roles = listOf(
        "Peminjam (Mahasiswa / Dosen)" to SessionManager.ROLE_PEMINJAM,
        "Pegawai Sarpras" to SessionManager.ROLE_SARPRAS,
        "Janitor / Teknisi" to SessionManager.ROLE_JANITOR
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            roles.map { it.first }
        )
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerRoleRegister.adapter = adapter

        binding.btnKembaliLogin.setOnClickListener { finish() }

        binding.btnDaftar.setOnClickListener { daftarAkun() }
    }

    private fun daftarAkun() {
        val nama = binding.etNama.text.toString().trim()
        val nimNip = binding.etNimNip.text.toString().trim()
        val nomorInput = binding.etHandphone.text.toString().trim()
        val username = binding.etUsername.text.toString().trim()
        val password = binding.etPassword.text.toString()
        val role = roles[binding.spinnerRoleRegister.selectedItemPosition].second

        if (nama.isEmpty() || nomorInput.isEmpty() || username.isEmpty() || password.isEmpty()) {
            tampilkanPesan("Registrasi Gagal", "Semua data wajib diisi.")
            return
        }

        if (username.length < 4) {
            tampilkanPesan("Username Tidak Valid", "Username minimal terdiri dari 4 karakter.")
            return
        }

        if (password.length < 6) {
            tampilkanPesan("Password Tidak Valid", "Password minimal terdiri dari 6 karakter.")
            return
        }

        val nomorHp = when {
            nomorInput.startsWith("08") -> "62" + nomorInput.substring(1)
            nomorInput.startsWith("+62") -> nomorInput.substring(1)
            nomorInput.startsWith("62") -> nomorInput
            else -> ""
        }

        if (nomorHp.isEmpty() || nomorHp.length < 10 || !nomorHp.all { it.isDigit() }) {
            tampilkanPesan("Nomor HP Tidak Valid", "Masukkan nomor HP Indonesia yang benar.")
            return
        }

        val emailInternal = "$nomorHp@sigap.example.com"
        binding.btnDaftar.isEnabled = false

        lifecycleScope.launch {
            try {
                val supabase = SupabaseClient.client
                supabase.auth.signUpWith(Email) {
                    email = emailInternal
                    this.password = password
                }

                val user = supabase.auth.currentUserOrNull()
                    ?: throw Exception("Akun diproses, tetapi sesi pengguna belum tersedia.")

                val dataUser = buildJsonObject {
                    put("id", user.id)
                    put("nama", nama)
                    put("no_hp", nomorHp)
                    put("username", username)
                    put("email", emailInternal)
                    put("role", role)
                    put("nim_nip", nimNip)
                }

                supabase.from("users").insert(dataUser)

                MaterialAlertDialogBuilder(this@RegisterActivity)
                    .setTitle("Registrasi Berhasil")
                    .setMessage(
                        "Akun SIGAP berhasil dibuat sebagai ${SessionManager.getRoleLabel(this@RegisterActivity, role)}. Silakan login menggunakan nomor HP dan password."
                    )
                    .setCancelable(false)
                    .setPositiveButton("OK") { _, _ ->
                        startActivity(
                            Intent(this@RegisterActivity, AuthActivity::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                            }
                        )
                        finish()
                    }
                    .show()
            } catch (e: Exception) {
                tampilkanPesan("Registrasi Gagal", e.message ?: "Terjadi kesalahan saat membuat akun.")
            } finally {
                binding.btnDaftar.isEnabled = true
            }
        }
    }

    private fun tampilkanPesan(judul: String, pesan: String) {
        MaterialAlertDialogBuilder(this)
            .setTitle(judul)
            .setMessage(pesan)
            .setPositiveButton("OK", null)
            .show()
    }
}
