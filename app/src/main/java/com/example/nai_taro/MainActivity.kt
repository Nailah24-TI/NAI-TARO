package com.example.nai_taro

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.nai_taro.Home.HomeFragment
import com.example.nai_taro.Message.MessageFragment
import com.example.nai_taro.Notifikasi.NotifikasiFragment
import com.example.nai_taro.Profil.ProfilFragment
import com.example.nai_taro.Riwayat.RiwayatFragment
import com.example.nai_taro.core.OfflineSyncManager
import com.example.nai_taro.core.SessionManager
import com.example.nai_taro.databinding.ActivityMainBinding
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    private val requestNotifPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            title = getString(R.string.sigap_title)
            subtitle = getString(R.string.sarpras)
        }

        requestNotificationPermissionIfNeeded()

        binding.bottomNavigation.setOnItemSelectedListener { item ->
            val fragment: Fragment? = when (item.itemId) {
                R.id.nav_home -> HomeFragment()
                R.id.nav_pengajuan -> MessageFragment()
                R.id.nav_riwayat -> RiwayatFragment()
                R.id.nav_notifikasi -> NotifikasiFragment()
                R.id.nav_profil -> ProfilFragment()
                else -> null
            }
            if (fragment != null) {
                replaceFragment(fragment)
                true
            } else {
                false
            }
        }

        if (savedInstanceState == null) {
            val openTab = intent.getStringExtra("open_tab")
            val targetMenu = when (openTab) {
                "pengajuan" -> R.id.nav_pengajuan
                "riwayat" -> R.id.nav_riwayat
                "notifikasi" -> R.id.nav_notifikasi
                "profil" -> R.id.nav_profil
                else -> R.id.nav_home
            }
            binding.bottomNavigation.selectedItemId = targetMenu
        }

        lifecycleScope.launch {
            OfflineSyncManager.syncNow(this@MainActivity)
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                requestNotifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun replaceFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commit()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_search -> {
                startActivity(Intent(this, KatalogAsetActivity::class.java))
                true
            }

            R.id.action_settings -> {
                binding.bottomNavigation.selectedItemId = R.id.nav_profil
                true
            }

            R.id.action_developer -> {
                startActivity(Intent(this, DeveloperActivity::class.java))
                true
            }

            R.id.action_logout -> {
                showLogoutDialog()
                true
            }

            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun showLogoutDialog() {
        AlertDialog.Builder(this)
            .setTitle("Konfirmasi Logout")
            .setMessage("Apakah Anda yakin ingin logout?")
            .setNegativeButton("Tidak", null)
            .setPositiveButton("Ya") { _, _ ->
                SessionManager.logout(this)
                startActivity(Intent(this@MainActivity, AuthActivity::class.java))
                finish()
            }
            .show()
    }
}
