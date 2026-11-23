
package com.example.nai_taro

import io.github.jan.supabase.postgrest.from

object RuanganService {

    suspend fun getSemuaRuangan(): List<Ruangan> {
        return SupabaseClient.client
            .from("ruangan")
            .select()
            .decodeList<Ruangan>()
    }

    suspend fun getRuanganTersedia(): List<Ruangan> {
        return getSemuaRuangan().filter { ruangan ->
            ruangan.statusRuangan
                ?.trim()
                ?.equals("Tersedia", ignoreCase = true) == true
        }
    }
}
