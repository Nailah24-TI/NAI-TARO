
package com.example.nai_taro

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PengajuanSaya(

    val id: String,

    @SerialName("user_id")
    val userId: String,

    @SerialName("barang_id")
    val barangId: String,

    @SerialName("tanggal_pengajuan")
    val tanggalPengajuan: String,

    @SerialName("tanggal_kembali")
    val tanggalKembali: String,

    val status: String = "Menunggu",

    val keperluan: String = ""
)
