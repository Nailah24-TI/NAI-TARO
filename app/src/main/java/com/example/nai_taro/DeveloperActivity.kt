package com.example.nai_taro

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.nai_taro.databinding.ActivityDeveloperBinding

class DeveloperActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDeveloperBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityDeveloperBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)

        supportActionBar?.apply {
            title = "Profil Developer & Komponen"
            setDisplayHomeAsUpEnabled(true)
            setDisplayShowHomeEnabled(true)
        }

        binding.tvKatalogHalamanKomponen.text = """
            1. SplashActivity — ImageView, Handler/Looper, SharedPreferences
            2. OnboardingActivity (3 Slide) — ViewPager2, FragmentStateAdapter, MaterialButton
            3. AuthActivity — ConstraintLayout, CardView, TextInputLayout, Supabase Auth
            4. SsoSiakadActivity — MaterialCardView, Spinner, TextInputLayout, WebView/SSO Sync
            5. RegisterActivity — ScrollView, Spinner (Role), TextInputLayout, Supabase Insert
            6. HomeFragment — GridLayout (5 Kategori), HorizontalScrollView, CalendarView
            7. KatalogAsetActivity — ChipGroup (5 Kategori), TextInputEditText Search, MaterialCardView
            8. DetailAsetActivity — MaterialToolbar, MaterialCardView, Rating Summary, Conflict Preview
            9. PengajuanBarangActivity (Step 1) — ProgressBar, RadioGroup (5 Kategori), MaterialButton
            10. PengajuanBarangActivity (Step 2) — Spinner, DatePickerDialog, TimePickerDialog, RPC Cek Bentrok
            11. PengajuanBarangActivity (Step 3) — Summary Card, Offline Queue / Supabase Insert
            12. MessageFragment — ScrollView, MaterialCardView, Dynamic Edit/Hapus Action
            13. RiwayatFragment & RiwayatTabFragment (6 Tab) — TabLayout, TabLayoutMediator, ViewPager2
            14. DetailPeminjamanActivity — ZXing QRCodeWriter, ImageView, Camera/Gallery ActivityResult
            15. QrScannerActivity — ZXing MultiFormatReader, BinaryBitmap, Check-In/Out Verifier
            16. LaporKondisiActivity — Multi Spinner, Camera/Gallery Upload, Supabase Storage/REST
            17. RatingUlasanActivity — RatingBar, TextInputLayout, Supabase rating_ulasan
            18. NotifikasiFragment — NotificationCompat Channel, FCM Token, Dynamic Card List
            19. LiveChatActivity — Polling Coroutine, Dynamic Chat Bubbles, Supabase pesan_chat
            20. ProfilFragment — MaterialSwitch (Dark Mode), ID/EN Locale Toggle, OfflineSyncManager
            21. EditProfilActivity — TextInputLayout, Spinner Role, Supabase Users Update
            22. StaffDashboardActivity — KPI Cards, Quick Approve/Reject, Janitor Condition Update
            23. AnalitikPrediktifActivity — Horizontal ProgressBar Risk Score, Predictive Failure Engine
            24. WebActivity — WebView, WebViewClient, OnBackPressedCallback
            25. PeminjamanAktifWidgetProvider — AppWidgetProvider, RemoteViews, PendingIntent
        """.trimIndent()
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }
}
