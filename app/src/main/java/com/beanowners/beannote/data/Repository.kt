package com.beanowners.beannote.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * 앱 데이터 저장소.
 * - 기본 데이터는 앱 안(assets/beannote.json)에 들어 있어요.
 * - 새 학습 내용은 깃허브의 data/beannote.json에서 받아 휴대폰에 저장해요.
 *   앱을 새로 설치하지 않아도 학습 내용이 바로 반영돼요.
 */
class Repository(private val context: Context) {

    private val cacheFile get() = File(context.filesDir, "beannote.json")

    /** 앱 안 데이터와 받아 둔 데이터 중 더 최신 것을 돌려줘요. */
    suspend fun load(): BeanData = withContext(Dispatchers.IO) {
        val bundled = BeanData.parse(context.assets.open("beannote.json").bufferedReader().use { it.readText() })
        val cached = runCatching { BeanData.parse(cacheFile.readText()) }.getOrNull()
        if (cached != null && cached.dataVersion > bundled.dataVersion) cached else bundled
    }

    /** 깃허브에서 새 학습 데이터를 확인해요. 더 최신이면 저장하고 돌려줘요. */
    suspend fun fetchLatest(current: Int): BeanData? = withContext(Dispatchers.IO) {
        val text = httpGet(DATA_URL + "?t=" + System.currentTimeMillis())
        val remote = BeanData.parse(text)
        if (remote.dataVersion > current) {
            cacheFile.writeText(text)
            remote
        } else null
    }

    companion object {
        const val OWNER = "cljhcc2-design"
        const val REPO = "BeanNote"
        const val DATA_URL = "https://raw.githubusercontent.com/$OWNER/$REPO/main/data/beannote.json"

        fun httpGet(url: String): String {
            val conn = URL(url).openConnection() as HttpURLConnection
            conn.connectTimeout = 15000
            conn.readTimeout = 20000
            conn.setRequestProperty("Accept", "application/json")
            conn.setRequestProperty("User-Agent", "BeanNote-Android")
            try {
                if (conn.responseCode !in 200..299) error("HTTP ${conn.responseCode}")
                return conn.inputStream.bufferedReader().use { it.readText() }
            } finally {
                conn.disconnect()
            }
        }
    }
}
