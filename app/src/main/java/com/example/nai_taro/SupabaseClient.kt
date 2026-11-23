
package com.example.nai_taro

import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.postgrest.Postgrest

object SupabaseClient {

    val client = createSupabaseClient(
        supabaseUrl = "https://drqytljpgtiluedowvbb.supabase.co",
        supabaseKey = "sb_publishable_UMYwRWygNoXh8cFnAR_8yw_OoyxK3Ka"
    ) {
        install(Auth)
        install(Postgrest)
    }
}
