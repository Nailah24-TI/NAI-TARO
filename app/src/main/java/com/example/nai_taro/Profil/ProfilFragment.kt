package com.example.nai_taro.Profil

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.nai_taro.AnalitikPrediktifActivity
import com.example.nai_taro.AuthActivity
import com.example.nai_taro.EditProfilActivity
import com.example.nai_taro.R
import com.example.nai_taro.SsoSiakadActivity
import com.example.nai_taro.StaffDashboardActivity
import com.example.nai_taro.core.LocaleHelper
import com.example.nai_taro.core.NetworkMonitor
import com.example.nai_taro.core.OfflineSyncManager
import com.example.nai_taro.core.SessionManager
import com.example.nai_taro.core.SigapLocalDb
import com.example.nai_taro.core.ThemeManager
import com.example.nai_taro.databinding.FragmentProfilBinding
import kotlinx.coroutines.launch

class ProfilFragment : Fragment() {

    private var _binding: FragmentProfilBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfilBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnEditProfil.setOnClickListener {
            startActivity(Intent(requireContext(), EditProfilActivity::class.java))
        }

        binding.switchDarkMode.isChecked = ThemeManager.isDarkMode(requireContext())
        binding.switchDarkMode.setOnCheckedChangeListener { _, isChecked ->
            ThemeManager.setDarkMode(requireContext(), isChecked)
        }

        updateLanguageButtons()
        binding.btnLangId.setOnClickListener {
            LocaleHelper.setLanguage(requireContext(), "id")
            updateLanguageButtons()
        }
        binding.btnLangEn.setOnClickListener {
            LocaleHelper.setLanguage(requireContext(), "en")
            updateLanguageButtons()
        }

        binding.btnSyncNow.setOnClickListener {
            binding.btnSyncNow.isEnabled = false
            viewLifecycleOwner.lifecycleScope.launch {
                val count = OfflineSyncManager.syncNow(requireContext())
                if (_binding != null) {
                    binding.btnSyncNow.isEnabled = true
                    refreshProfileUi()
                    Toast.makeText(
                        requireContext(),
                        "Sinkronisasi selesai ($count antrean diproses).",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }

        binding.btnOpenStaffDashboard.setOnClickListener {
            startActivity(Intent(requireContext(), StaffDashboardActivity::class.java))
        }

        binding.btnOpenPredictive.setOnClickListener {
            startActivity(Intent(requireContext(), AnalitikPrediktifActivity::class.java))
        }

        binding.btnOpenSsoLink.setOnClickListener {
            startActivity(Intent(requireContext(), SsoSiakadActivity::class.java))
        }

        binding.btnLogoutProfil.setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setTitle("Konfirmasi Logout")
                .setMessage("Apakah Anda yakin ingin keluar dari akun SIGAP?")
                .setNegativeButton("Tidak", null)
                .setPositiveButton("Ya") { _, _ ->
                    SessionManager.logout(requireContext())
                    startActivity(
                        Intent(requireContext(), AuthActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        }
                    )
                    requireActivity().finish()
                }
                .show()
        }

        refreshProfileUi()
    }

    private fun updateLanguageButtons() {
        val isEn = LocaleHelper.isEnglish(requireContext())
        binding.btnLangId.alpha = if (!isEn) 1f else 0.55f
        binding.btnLangEn.alpha = if (isEn) 1f else 0.55f
    }

    private fun refreshProfileUi() {
        if (_binding == null) return
        val ctx = requireContext()
        val profile = SessionManager.getProfile(ctx)

        binding.tvProfilNama.text = profile.nama
        binding.tvProfilRole.text = SessionManager.getRoleLabel(ctx, profile.role)
        binding.tvProfilProdi.text = profile.prodiUnit ?: "Politeknik Caltex Riau"
        binding.tvProfilNimUsername.text =
            "${profile.nimNip?.ifBlank { "-" }}  •  @${profile.username ?: "-"}"
        binding.tvProfilKontak.text =
            "${profile.email?.ifBlank { "-" }}  •  ${profile.noHp?.ifBlank { "-" }}"
        binding.tvProfilSso.text = if (!profile.ssoSiakadId.isNullOrBlank()) {
            "✓ Terhubung (${profile.ssoSiakadId})"
        } else {
            "Akun Reguler (Belum tautkan SIAKAD)"
        }

        val online = NetworkMonitor.isNetworkAvailable(ctx)
        val pending = SigapLocalDb.getInstance(ctx).getPendingSyncCount()
        binding.tvSyncStatus.text = if (online) {
            "Online • Antrean belum tersinkron: $pending item"
        } else {
            "Offline • Antrean lokal menunggu jaringan: $pending item"
        }
    }

    override fun onResume() {
        super.onResume()
        refreshProfileUi()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
