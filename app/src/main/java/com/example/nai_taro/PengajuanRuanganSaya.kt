
package com.example.nai_taro

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PengajuanRuanganSaya(
    val id: String,

    @SerialName("user_id")
    val userId: String,

    @SerialName("ruangan_id")
    val ruanganId: String,

    @SerialName("tanggal_peminjaman")
    val tanggalPeminjaman: String,

    @SerialName("jam_mulai")
    val jamMulai: String,

    @SerialName("jam_selesai")
    val jamSelesai: String,

    val keperluan: String = "",
    val status: String = "Menunggu"
)
