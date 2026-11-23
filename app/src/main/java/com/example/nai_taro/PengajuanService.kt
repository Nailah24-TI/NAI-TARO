
package com.example.nai_taro

import io.github.jan.supabase.postgrest.from
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PengajuanInsert(
    @SerialName("user_id")
    val userId: String,

    @SerialName("barang_id")
    val barangId: String,

    @SerialName("tanggal_pengajuan")
    val tanggalPengajuan: String,

    @SerialName("tanggal_kembali")
    val tanggalKembali: String,

    val status: String = "Menunggu",

    val keperluan: String
)

object PengajuanService {

    suspend fun tambahPengajuan(data: PengajuanInsert) {
        SupabaseClient.client
            .from("pengajuan_peminjaman")
            .insert(data)
    }
}
