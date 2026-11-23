
package com.example.nai_taro

import io.github.jan.supabase.postgrest.from
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Barang(
    val id: String,

    @SerialName("nama_barang")
    val namaBarang: String,

    val kategori: String,
    val jumlah: Int,
    val kondisi: String,
    val keterangan: String? = null
)

object BarangService {

    suspend fun getSemuaBarang(): List<Barang> {
        return SupabaseClient.client
            .from("barang")
            .select()
            .decodeList<Barang>()
    }
}
