
package com.example.nai_taro

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Ruangan(

    val id: String,

    @SerialName("nama_ruangan")
    val namaRuangan: String,

    val gedung: String? = null,

    val kapasitas: Int? = 0,

    val fasilitas: String? = null,

    val keterangan: String? = null,

    @SerialName("status_ruangan")
    val statusRuangan: String? = "Tersedia",

    @SerialName("created_at")
    val createdAt: String? = null

)
