package com.example.nai_taro

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.nai_taro.core.SessionManager
import com.example.nai_taro.core.SigapApiClient
import com.example.nai_taro.core.UserProfile
import com.example.nai_taro.databinding.ActivityAuthBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.launch

class AuthActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAuthBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityAuthBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }

        binding.btnSsoSiakad.setOnClickListener {
            startActivity(Intent(this, SsoSiakadActivity::class.java))
        }

        binding.btnLogin.setOnClickListener {
            loginAkun()
        }
    }

    private fun loginAkun() {
        val nomorInput = binding.etUsername.text.toString().trim()
        val password = binding.etPassword.text.toString()

        if (nomorInput.isEmpty() || password.isEmpty()) {
            tampilkanPesan("Login Gagal", "Nomor HP dan password wajib diisi.")
            return
        }

        val nomorHp = when {
            nomorInput.startsWith("08") -> "62" + nomorInput.substring(1)
            nomorInput.startsWith("+62") -> nomorInput.substring(1)
            nomorInput.startsWith("62") -> nomorInput
            else -> ""
        }

        if (nomorHp.isEmpty() || nomorHp.length < 10 || !nomorHp.all { it.isDigit() }) {
            tampilkanPesan(
                "Nomor HP Tidak Valid",
                "Gunakan nomor HP Indonesia, misalnya 08123456789."
            )
            return
        }

        val emailInternal = "$nomorHp@sigap.example.com"
        binding.btnLogin.isEnabled = false

        lifecycleScope.launch {
            try {
                SupabaseClient.client.auth.signInWith(Email) {
                    email = emailInternal
                    this.password = password
                }

                val user = SupabaseClient.client.auth.currentUserOrNull()
                val userId = user?.id ?: nomorHp

                val profile = runCatching {
                    SupabaseClient.client
                        .from("users")
                        .select { filter { eq("id", userId) } }
                        .decodeSingleOrNull<UserProfile>()
                }.getOrNull()

                SessionManager.saveSession(
                    context = this@AuthActivity,
                    userId = userId,
                    nama = profile?.nama ?: "Pengguna SIGAP",
                    username = profile?.username ?: nomorHp,
                    noHp = profile?.noHp ?: nomorHp,
                    email = profile?.email ?: emailInternal,
                    role = profile?.role ?: SessionManager.ROLE_PEMINJAM,
                    nimNip = profile?.nimNip ?: "",
                    prodiUnit = profile?.prodiUnit ?: "Politeknik Caltex Riau",
                    ssoSiakadId = profile?.ssoSiakadId ?: ""
                )

                runCatching { SigapApiClient.registerFcmToken(this@AuthActivity, userId) }

                startActivity(Intent(this@AuthActivity, MainActivity::class.java))
                finish()
            } catch (e: Exception) {
                tampilkanPesan("Login Gagal", e.message ?: "Nomor HP atau password salah.")
            } finally {
                binding.btnLogin.isEnabled = true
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
