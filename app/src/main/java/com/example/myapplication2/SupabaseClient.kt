package com.example.myapplication2

import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.storage.Storage
import io.github.jan.supabase.storage.storage
import kotlin.time.Duration.Companion.seconds

// --- CONFIGURATION ---
// TODO: Go to Supabase Console -> Settings -> API.
// Copy the "Project URL" and "anon" / "public" key.
val supabase = createSupabaseClient(
    supabaseUrl = "https://veekextzraihnbbjlvml.supabase.co",
    supabaseKey = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6InZlZWtleHR6cmFpaG5iYmpsdm1sIiwicm9sZSI6ImFub24iLCJpYXQiOjE3NjUyODUwNDksImV4cCI6MjA4MDg2MTA0OX0.n3H40y8xty3U9TgMPtkaArBEkyD3ZvSUrdqbnRTTVIk"                   // REPLACE THIS
) {
    install(Storage) {
        // Increase timeout for slow connections
        transferTimeout = 90.seconds
    }
}

// --- UPLOAD FUNCTION ---
// Modified: We removed the try/catch block. Now, if it fails, it throws an error
// that the Activity can catch and display.
suspend fun uploadFileToSupabase(
    byteArray: ByteArray,
    fileName: String,
    folder: String = "uploads" // It will save inside "class-files/uploads/"
): String {
    val bucket = supabase.storage.from("class-files")
    val path = "$folder/$fileName"

    // This will throw an exception (like 401 or 403) if it fails
    bucket.upload(path, byteArray) {
        upsert = true
    }

    // If we reach here, it worked
    return bucket.publicUrl(path)
}