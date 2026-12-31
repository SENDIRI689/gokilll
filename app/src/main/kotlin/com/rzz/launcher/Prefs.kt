package com.rzz.launcher

import android.content.Context
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStoreFile
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.ConcurrentHashMap
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

internal class Shared(val ds: DataStore<Preferences>, val cache: ConcurrentHashMap<String, Any>)

/** One DataStore + in-memory cache per store name. Old SharedPreferences files with the same name are migrated automatically. */
internal object Stores {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val map = HashMap<String, Shared>()

    @Synchronized fun get(ctx: Context, name: String): Shared = map.getOrPut(name) {
        val app = ctx.applicationContext
        val ds = PreferenceDataStoreFactory.create(
            migrations = listOf(SharedPreferencesMigration(app, name)),
            scope = scope,
            produceFile = { app.preferencesDataStoreFile(name) })
        val cache = ConcurrentHashMap<String, Any>()
        runBlocking { ds.data.first() }.asMap().forEach { (k, v) -> cache[k.name] = v }
        Shared(ds, cache)
    }
}

class Prefs(ctx: Context, name: String = "rzz") {
    private val sh = Stores.get(ctx, name)
    private val cache get() = sh.cache

    private fun put(k: String, v: Any, sync: Boolean = false) {
        cache[k] = v
        val job: suspend () -> Unit = {
            sh.ds.edit { p ->
                if (v is Int) p[intPreferencesKey(k)] = v
                else if (v is Boolean) p[booleanPreferencesKey(k)] = v
                else if (v is String) p[stringPreferencesKey(k)] = v
                else if (v is Set<*>) p[stringSetPreferencesKey(k)] = v.map { it.toString() }.toSet()
                Unit
            }
            Unit
        }
        if (sync) runBlocking { job() } else Stores.scope.launch { job() }
    }

    private fun drop(k: String) {
        cache.remove(k)
        Stores.scope.launch {
            sh.ds.edit { p ->
                p.remove(intPreferencesKey(k)); p.remove(booleanPreferencesKey(k))
                p.remove(stringPreferencesKey(k)); p.remove(stringSetPreferencesKey(k))
                Unit
            }
        }
    }

    fun remove(k: String) = drop(k)
    fun str(k: String, d: String) = (cache[k] as? String) ?: d
    fun setStr(k: String, v: String) = put(k, v)
    fun int(k: String, d: Int) = (cache[k] as? Int) ?: d
    fun setInt(k: String, v: Int) = put(k, v)
    fun bool(k: String, d: Boolean) = (cache[k] as? Boolean) ?: d
    fun setBool(k: String, v: Boolean) = put(k, v)
    private fun strSet(k: String): Set<String> = (cache[k] as? Set<*>)?.map { it.toString() }?.toSet() ?: emptySet()
    fun debugDump(): String = cache.values.joinToString("|")

    var columns: Int
        get() = int("columns", 4)
        set(v) = setInt("columns", v)
    var showLabels: Boolean
        get() = bool("labels", true)
        set(v) = setBool("labels", v)
    var iconSizeDp: Int
        get() = int("iconSize", 52)
        set(v) = setInt("iconSize", v)
    var cornerDp: Int
        get() = int("corner", 20)
        set(v) = setInt("corner", v)
    var dock: List<String>
        get() = str("dock", "").split(",").filter { it.isNotEmpty() }
        set(v) = setStr("dock", v.joinToString(","))
    var hidden: Set<String>
        get() = strSet("hidden")
        set(v) = put("hidden", v.toSet())

    fun style(comp: String): OsStyle = OsStyle.of(str("style_$comp", "RZZ"))
    fun setStyle(comp: String, s: OsStyle) = setStr("style_$comp", s.name)

    fun exportJson(): String {
        val data = JSONObject()
        for ((k, v) in cache) {
            if (k.startsWith("pin_") || k == "layout") continue
            val o = JSONObject()
            when (v) {
                is Int -> o.put("t", "i").put("v", v)
                is Boolean -> o.put("t", "b").put("v", v)
                is String -> o.put("t", "s").put("v", v)
                is Set<*> -> o.put("t", "set").put("v", JSONArray(v.map { it.toString() }))
                else -> continue
            }
            data.put(k, o)
        }
        return JSONObject().put("app", "com.rzz.launcher").put("version", 1).put("data", data).toString(2)
    }

    fun importJson(text: String): Result<Int> = runCatching {
        val root = JSONObject(text)
        require(root.optString("app") == "com.rzz.launcher") { "Bukan file konfigurasi RZZ" }
        require(root.optInt("version", -1) == 1) { "Versi konfigurasi tidak didukung" }
        val data = root.getJSONObject("data")
        var n = 0
        for (k in data.keys()) {
            if (k.startsWith("pin_") || k == "layout") continue
            val o = data.getJSONObject(k)
            when (o.getString("t")) {
                "i" -> put(k, o.getInt("v"))
                "b" -> put(k, o.getBoolean("v"))
                "s" -> put(k, o.getString("v"))
                "set" -> { val a = o.getJSONArray("v"); put(k, (0 until a.length()).map { a.getString(it) }.toSet()) }
                else -> continue
            }
            n++
        }
        n
    }

    fun reset() { cache.keys.toList().filter { !it.startsWith("pin_") }.forEach { drop(it) } }

    val hasPin get() = cache.containsKey("pin_hash")

    fun setPin(pin: String) {
        require(pin.matches(Regex("\\d{4}")))
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        put("pin_salt", Base64.encodeToString(salt, 0), true)
        put("pin_hash", hash(pin, salt), true)
    }
    fun clearPin() { drop("pin_salt"); drop("pin_hash") }
    fun checkPin(pin: String): Boolean {
        val salt = Base64.decode((cache["pin_salt"] as? String) ?: return false, 0)
        val expected = ((cache["pin_hash"] as? String) ?: return false).toByteArray()
        return MessageDigest.isEqual(expected, hash(pin, salt).toByteArray())
    }
    private fun hash(pin: String, salt: ByteArray): String {
        val k = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(PBEKeySpec(pin.toCharArray(), salt, 120_000, 256))
        return Base64.encodeToString(k.encoded, 0)
    }
}
