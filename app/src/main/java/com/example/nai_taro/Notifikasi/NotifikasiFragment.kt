package com.example.nai_taro.Notifikasi

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.nai_taro.DetailPeminjamanActivity
import com.example.nai_taro.R
import com.example.nai_taro.core.NotifikasiItem
import com.example.nai_taro.core.NotificationHelper
import com.example.nai_taro.core.SessionManager
import com.example.nai_taro.core.SigapApiClient
import com.example.nai_taro.core.SigapLocalDb
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import kotlinx.coroutines.launch

class NotifikasiFragment : Fragment() {

    private var container: LinearLayout? = null
    private var tvFcm: TextView? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(R.layout.fragment_notifikasi, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        container = view.findViewById(R.id.containerNotifikasiList)
        tvFcm = view.findViewById(R.id.tvFcmStatus)

        val token = NotificationHelper.getOrCreateFcmToken(requireContext())
        tvFcm?.text = "🔔 Push Notification (FCM) Aktif • Device Token: ${token.take(22)}..."

        view.findViewById<MaterialButton>(R.id.btnRefreshNotif).setOnClickListener {
            loadNotifications()
        }

        loadNotifications()
    }

    private fun loadNotifications() {
        val ctx = context ?: return
        val userId = SessionManager.getUserId(ctx)
        val db = SigapLocalDb.getInstance(ctx)

        if (db.getNotifications(userId).isEmpty()) {
            db.addLocalNotification(
                userId,
                "Selamat Datang di SIGAP",
                "Notifikasi real-time akan muncul saat status peminjaman diperbarui.",
                "sistem"
            )
        }

        renderList(db.getNotifications(userId))

        viewLifecycleOwner.lifecycleScope.launch {
            val remote = SigapApiClient.fetchNotifikasi(ctx, userId)
            if (isAdded) renderList(remote)
        }
    }

    private fun renderList(list: List<NotifikasiItem>) {
        val ctx = context ?: return
        val box = container ?: return
        box.removeAllViews()

        if (list.isEmpty()) {
            box.addView(TextView(ctx).apply {
                text = "Belum ada notifikasi."
                setTextColor(ContextCompat.getColor(ctx, R.color.sigap_text_secondary))
            })
            return
        }

        list.forEach { n ->
            val card = MaterialCardView(ctx).apply {
                radius = 24f
                setCardBackgroundColor(
                    if (n.isRead) ContextCompat.getColor(ctx, R.color.sigap_surface)
                    else ContextCompat.getColor(ctx, R.color.sigap_surface_variant)
                )
                strokeWidth = 2
                strokeColor = ContextCompat.getColor(ctx, R.color.sigap_stroke)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = 20 }
            }

            val inner = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(32, 26, 32, 26)
            }

            val title = TextView(ctx).apply {
                text = (if (!n.isRead) "● " else "") + n.judul
                textSize = 15f
                setTypeface(null, android.graphics.Typeface.BOLD)
                setTextColor(ContextCompat.getColor(ctx, R.color.sigap_text_primary))
            }

            val msg = TextView(ctx).apply {
                text = n.pesan
                textSize = 13f
                setPadding(0, 8, 0, 6)
                setTextColor(ContextCompat.getColor(ctx, R.color.sigap_text_body))
            }

            val time = TextView(ctx).apply {
                text = "${n.tipe.uppercase()}  •  ${n.createdAt?.take(16)?.replace("T", " ") ?: ""}"
                textSize = 11f
                setTextColor(ContextCompat.getColor(ctx, R.color.sigap_text_secondary))
            }

            inner.addView(title)
            inner.addView(msg)
            inner.addView(time)
            card.addView(inner)

            card.setOnClickListener {
                SigapLocalDb.getInstance(ctx).markNotificationRead(n.id)
                if (!n.referensiId.isNullOrBlank() && SigapLocalDb.getInstance(ctx).getBookingById(n.referensiId) != null) {
                    startActivity(
                        Intent(ctx, DetailPeminjamanActivity::class.java)
                            .putExtra(DetailPeminjamanActivity.EXTRA_SUBMISSION_ID, n.referensiId)
                    )
                } else {
                    loadNotifications()
                }
            }

            box.addView(card)
        }
    }

    override fun onResume() {
        super.onResume()
        loadNotifications()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        container = null
        tvFcm = null
    }
}
