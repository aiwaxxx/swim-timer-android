package com.akkaari.swimtimer.data

import com.akkaari.swimtimer.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.OffsetDateTime

/** Minimal PostgREST client for the public.swimming table. */
object SupabaseApi {
    private val endpoint = BuildConfig.SUPABASE_URL.trimEnd('/') + "/rest/v1/swimming"
    private val key = BuildConfig.SUPABASE_KEY

    private fun open(url: String, method: String): HttpURLConnection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 15_000
            readTimeout = 20_000
            setRequestProperty("apikey", key)
            setRequestProperty("Accept", "application/json")
        }

    private fun HttpURLConnection.readBody(): String {
        try {
            val code = responseCode
            val stream = if (code in 200..299) inputStream else errorStream
            val text = stream?.bufferedReader()?.use { it.readText() } ?: ""
            if (code !in 200..299) {
                val msg = runCatching { JSONObject(text).optString("message") }.getOrNull()
                throw IOException(if (!msg.isNullOrBlank()) msg else "Server error ($code)")
            }
            return text
        } finally {
            disconnect()
        }
    }

    suspend fun fetchAll(): List<SwimEntry> = withContext(Dispatchers.IO) {
        val conn = open("$endpoint?select=*&order=datetime.asc", "GET")
        val arr = JSONArray(conn.readBody())
        (0 until arr.length()).mapNotNull { parse(arr.getJSONObject(it)) }
    }

    suspend fun insert(entry: NewEntry): SwimEntry = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("name", entry.swimmer.label)
            Stroke.entries.forEach { s ->
                put(s.column, entry.times[s] ?: JSONObject.NULL)
            }
            put("datetime", entry.datetime.toString())
            put("notes", entry.notes?.takeIf { it.isNotBlank() } ?: JSONObject.NULL)
        }
        val conn = open(endpoint, "POST").apply {
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Prefer", "return=representation")
        }
        conn.outputStream.use { it.write(body.toString().toByteArray()) }
        val arr = JSONArray(conn.readBody())
        parse(arr.getJSONObject(0)) ?: throw IOException("Unexpected response")
    }

    suspend fun delete(id: Long) = withContext(Dispatchers.IO) {
        open("$endpoint?id=eq.$id", "DELETE").readBody()
        Unit
    }

    private fun parse(o: JSONObject): SwimEntry? {
        val swimmer = Swimmer.from(o.optString("name")) ?: return null
        val times = buildMap {
            Stroke.entries.forEach { s ->
                if (!o.isNull(s.column)) put(s, o.getDouble(s.column))
            }
        }
        val dt = runCatching { OffsetDateTime.parse(o.getString("datetime")) }.getOrNull() ?: return null
        return SwimEntry(
            id = o.getLong("id"),
            swimmer = swimmer,
            times = times,
            datetime = dt,
            notes = if (o.isNull("notes")) null else o.optString("notes"),
        )
    }
}
