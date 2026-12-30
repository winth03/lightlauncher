package com.lightlauncher.app.data.gate

import android.content.SharedPreferences
import android.util.Base64
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import org.json.JSONTokener
import java.io.IOException
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

class ApiError(val code: String, msg: String) : IOException("$msg ($code)")

/**
 * Port of the tuya-device-sharing-sdk protocol used by the Gate app.
 * All calls block, so callers must run them off the main thread.
 */
class TuyaClient(private val prefs: SharedPreferences) {
    private val clientId = "HA_3y9q4ak7g4ephrvke"
    private val login = "https://apigw.iotbing.com/v1.0/m/life/home-assistant/qrcode/tokens"
    private val http = OkHttpClient.Builder().callTimeout(10, TimeUnit.SECONDS).build()
    private val jsonType = "application/json".toMediaType()

    private fun pref(k: String) = prefs.getString(k, "")!!

    val loggedIn get() = pref("refresh_token").isNotEmpty()

    private fun fetch(r: Request) = http.newCall(r).execute().use {
        if (!it.isSuccessful) throw IOException("HTTP ${it.code}")
        JSONObject(it.body!!.string())
    }

    private fun check(j: JSONObject) {
        if (!j.optBoolean("success")) throw ApiError(j.optString("code"), j.optString("msg"))
    }

    fun requestQr(userCode: String): String {
        val url = login.toHttpUrl().newBuilder()
            .addQueryParameter("clientid", clientId)
            .addQueryParameter("usercode", userCode)
            .addQueryParameter("schema", "haauthorize").build()
        val j = fetch(Request.Builder().url(url).post("".toRequestBody()).build())
        check(j)
        return j.getJSONObject("result").getString("qrcode")
    }

    /** Returns false until the QR has been scanned and confirmed. */
    fun pollLogin(token: String, userCode: String): Boolean {
        val url = "$login/$token".toHttpUrl().newBuilder()
            .addQueryParameter("clientid", clientId)
            .addQueryParameter("usercode", userCode).build()
        val j = fetch(Request.Builder().url(url).build())
        if (!j.optBoolean("success")) return false
        val r = j.getJSONObject("result")
        // A fresh login invalidates the previously selected gate; never touches other app data.
        prefs.edit()
            .remove("device_id").remove("device_name").remove("dp")
            .remove("sw_open").remove("sw_stop").remove("sw_close")
            .putString("user_code", userCode)
            .putString("access_token", r.getString("access_token"))
            .putString("refresh_token", r.getString("refresh_token"))
            .putString("uid", r.getString("uid"))
            .putString("terminal_id", r.getString("terminal_id"))
            .putString("endpoint", r.getString("endpoint"))
            .putLong("expires", j.getLong("t") + r.getLong("expire_time") * 1000)
            .putLong("refreshed", System.currentTimeMillis())
            .apply()
        return true
    }

    private fun hex(b: ByteArray) = b.joinToString("") { "%02x".format(it) }

    private fun hmac(key: String, msg: String) = Mac.getInstance("HmacSHA256").run {
        init(SecretKeySpec(key.toByteArray(), "HmacSHA256"))
        hex(doFinal(msg.toByteArray()))
    }

    private fun b64(b: ByteArray) = Base64.encodeToString(b, Base64.NO_WRAP)

    private fun gcm(mode: Int, key: String, nonce: ByteArray, data: ByteArray) =
        Cipher.getInstance("AES/GCM/NoPadding").run {
            init(mode, SecretKeySpec(key.toByteArray(), "AES"), GCMParameterSpec(128, nonce))
            doFinal(data)
        }

    private fun encrypt(text: String, key: String): String {
        val abc = "ABCDEFGHJKMNPQRSTWXYZabcdefhijkmnprstwxyz2345678"
        val nonce = (1..12).map { abc.random() }.joinToString("").toByteArray()
        return b64(nonce) + b64(gcm(Cipher.ENCRYPT_MODE, key, nonce, text.toByteArray()))
    }

    private fun signed(path: String, query: JSONObject?, body: JSONObject?): JSONObject {
        val refresh = pref("refresh_token")
        val access = pref("access_token")
        val rid = UUID.randomUUID().toString()
        val hashKey = hex(MessageDigest.getInstance("MD5").digest((rid + refresh).toByteArray()))
        val secret = hmac(rid, hashKey).take(16)
        val q = query?.let { encrypt(it.toString(), secret) }
        val b = body?.let { encrypt(it.toString(), secret) }
        val time = System.currentTimeMillis().toString()
        val sign = hmac(
            hashKey,
            "X-appKey=$clientId||X-requestId=$rid||X-time=$time||X-token=$access" + (q ?: "") + (b ?: "")
        )
        val url = (pref("endpoint") + path).toHttpUrl().newBuilder()
        if (q != null) url.addQueryParameter("encdata", q)
        val req = Request.Builder().url(url.build())
            .header("X-appKey", clientId).header("X-requestId", rid).header("X-sid", "")
            .header("X-time", time).header("X-token", access).header("X-sign", sign)
        if (b != null) req.post(JSONObject().put("encdata", b).toString().toRequestBody(jsonType))
        val j = fetch(req.build())
        check(j)
        val enc = j.opt("result")
        if (enc is String && enc.isNotEmpty()) {
            val raw = Base64.decode(enc, Base64.DEFAULT)
            val plain = gcm(
                Cipher.DECRYPT_MODE, secret, raw.copyOfRange(0, 12),
                raw.copyOfRange(12, raw.size)
            )
            j.put("result", JSONTokener(String(plain)).nextValue())
        }
        return j
    }

    @Synchronized
    private fun refresh(stale: String) {
        if (pref("access_token") != stale) return // another thread already refreshed
        val j = signed("/v1.0/m/token/" + pref("refresh_token"), null, null)
        val r = j.getJSONObject("result")
        prefs.edit()
            .putString("access_token", r.getString("accessToken"))
            .putString("refresh_token", r.getString("refreshToken"))
            .putLong("expires", j.getLong("t") + r.getLong("expireTime") * 1000)
            .putLong("refreshed", System.currentTimeMillis())
            .commit()
    }

    /** Periodic ping: refreshes the token when older than 6 h, then returns the gate controller's online state (null if unknown). */
    fun keepAlive(deviceId: String): Boolean? {
        if (System.currentTimeMillis() - prefs.getLong("refreshed", 0) > 6 * 3600_000L) refresh(pref("access_token"))
        val list = call(
            "/v1.0/m/life/ha/devices/detail",
            JSONObject().put("devIds", deviceId)
        ) as org.json.JSONArray
        for (i in 0 until list.length()) {
            val d = list.getJSONObject(i)
            if (d.optString("id") == deviceId) return if (d.has("online")) d.getBoolean("online") else null
        }
        throw IOException("Gate not found in your account")
    }

    /** Signed call with token refresh and one retry. Returns "result". */
    fun call(
        path: String,
        query: JSONObject? = null,
        body: JSONObject? = null,
        stillWanted: () -> Boolean = { true }
    ): Any? {
        if (prefs.getLong("expires", 0) < System.currentTimeMillis() + 60_000) refresh(pref("access_token"))
        val used = pref("access_token")
        if (!stillWanted()) return null
        return try {
            signed(path, query, body).opt("result")
        } catch (e: ApiError) {
            if (e.code != "1010") throw e
            refresh(used)
            if (stillWanted()) signed(path, query, body).opt("result") else null
        }
    }
}
