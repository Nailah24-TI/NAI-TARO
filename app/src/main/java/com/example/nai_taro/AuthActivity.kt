
package com.example.nai_taro

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.nai_taro.databinding.ActivityAuthBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import kotlinx.coroutines.launch

class AuthActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAuthBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityAuthBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Tombol menuju halaman Register
        binding.btnRegister.setOnClickListener {
            startActivity(
                Intent(this, RegisterActivity::class.java)
            )
        }

        // Tombol Login
        binding.btnLogin.setOnClickListener {
            loginAkun()
        }
    }

    private fun loginAkun() {

        val nomorInput = binding.etUsername.text.toString().trim()
        val password = binding.etPassword.text.toString()

        // Validasi input
        if (nomorInput.isEmpty() || password.isEmpty()) {
            tampilkanPesan(
                "Login Gagal",
                "Nomor HP dan password wajib diisi."
            )
            return
        }

        // Normalisasi nomor HP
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
                "Gunakan nomor HP Indonesia, misalnya 08123456789."
            )
            return
        }

        // Membuat email internal yang sama dengan Register
        val emailInternal = "$nomorHp@sigap.example.com"

        binding.btnLogin.isEnabled = false

        lifecycleScope.launch {
            try {

                // Login menggunakan Supabase Email Auth
                SupabaseClient.client.auth.signInWith(Email) {
                    email = emailInternal
                    this.password = password
                }

                // Simpan status login, bukan password
                getSharedPreferences(
                    "SIGAP_PREF",
                    MODE_PRIVATE
                ).edit()
                    .putBoolean("isLogin", true)
                    .apply()

                // Masuk ke halaman utama
                startActivity(
                    Intent(
                        this@AuthActivity,
                        MainActivity::class.java
                    )
                )

                finish()

            } catch (e: Exception) {

                tampilkanPesan(
                    "Login Gagal",
                    e.message ?: "Nomor HP atau password salah."
                )

            } finally {
                binding.btnLogin.isEnabled = true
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
