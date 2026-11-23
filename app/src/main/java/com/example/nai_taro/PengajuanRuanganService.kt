
package com.example.nai_taro

import io.github.jan.supabase.postgrest.from

object PengajuanRuanganService {

    suspend fun tambahPengajuan(data: PengajuanRuanganInsert) {
        SupabaseClient.client
            .from("pengajuan_ruangan")
            .insert(data)
    }
}
