package com.nelo.browser

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Istoric salvat doar pe dispozitiv (fără filele incognito). Se șterge cu „Șterge datele de navigare”. */
object History {
    private const val KEY = "history"
    private const val MAX = 200

    private fun sp(ctx: Context) = ctx.getSharedPreferences("nelo", Context.MODE_PRIVATE)

    fun add(ctx: Context, url: String, title: String) {
        if (!url.startsWith("http")) return
        val arr = JSONArray(sp(ctx).getString(KEY, "[]") ?: "[]")
        val out = JSONArray()
        out.put(JSONObject().put("u", url).put("t", title).put("ts", System.currentTimeMillis()))
        var kept = 1
        for (i in 0 until arr.length()) {
            if (kept >= MAX) break
            val o = arr.getJSONObject(i)
            if (o.getString("u") != url) { out.put(o); kept++ }
        }
        sp(ctx).edit().putString(KEY, out.toString()).apply()
    }

    /** Cele mai recente n intrări: perechi (adresă, titlu). */
    fun list(ctx: Context, n: Int): List<Pair<String, String>> {
        val arr = JSONArray(sp(ctx).getString(KEY, "[]") ?: "[]")
        return (0 until minOf(n, arr.length())).map { i ->
            val o = arr.getJSONObject(i); o.getString("u") to o.optString("t")
        }
    }

    fun clear(ctx: Context) = sp(ctx).edit().remove(KEY).apply()
}
