package com.beanowners.beannote.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** 한 종목의 현재 시세 */
data class Quote(
    val def: QuoteDef,
    val price: Double,
    val prevClose: Double,
    val currency: String,
    val time: Long,          // 마지막 체결 시각 (초)
    val points: List<Double>, // 오늘 흐름 (5분 간격)
) {
    val change get() = price - prevClose
    val changePct get() = if (prevClose != 0.0) change / prevClose * 100 else 0.0
}

/**
 * 야후 파이낸스 차트 정보로 시세를 받아요.
 * 선물·해외 주가는 거래소 사정에 따라 10~15분 늦을 수 있어요.
 */
object Quotes {

    /** 학습 데이터에 종목 목록이 없을 때 쓰는 기본 목록 */
    val DEFAULTS = listOf(
        QuoteDef("KC=F", "아라비카 커피 선물", "원두 시세", "¢/lb", "ICE 뉴욕, 최근월물"),
        QuoteDef("CC=F", "코코아 선물", "원두 시세", "$/t", "카페 메뉴 원가 참고"),
        QuoteDef("KRW=X", "원/달러 환율", "환율", "원", "생두 수입 단가에 바로 영향"),
        QuoteDef("BRL=X", "헤알/달러 환율", "환율", "헤알", "헤알이 약하면 브라질 농가가 더 팔아요"),
        QuoteDef("026960.KS", "동서", "국내 커피 주식", "원", "맥심·카누"),
        QuoteDef("003920.KS", "남양유업", "국내 커피 주식", "원", "커피믹스·컵커피"),
        QuoteDef("SBUX", "스타벅스", "해외 커피 주식", "$", ""),
        QuoteDef("NSRGY", "네슬레", "해외 커피 주식", "$", "네스카페·네스프레소 (미국 ADR)"),
        QuoteDef("KDP", "큐리그 닥터페퍼", "해외 커피 주식", "$", "JDE 피츠 인수"),
        QuoteDef("LKNCY", "루이싱 커피", "해외 커피 주식", "$", "중국 최대 커피 체인"),
        QuoteDef("BROS", "더치 브로스", "해외 커피 주식", "$", "미국 드라이브스루 커피"),
        QuoteDef("WEST", "웨스트록 커피", "해외 커피 주식", "$", "미국 로스팅·원료 공급"),
        QuoteDef("JVA", "커피 홀딩", "해외 커피 주식", "$", "미국 생두 수입·유통"),
    )

    suspend fun fetchAll(defs: List<QuoteDef>): List<Result<Quote>> = coroutineScope {
        defs.map { d -> async(Dispatchers.IO) { runCatching { fetch(d) } } }.awaitAll()
    }

    private fun fetch(d: QuoteDef): Quote {
        val sym = URLEncoder.encode(d.symbol, "UTF-8")
        val path = "/v8/finance/chart/$sym?range=1d&interval=5m"
        val text = runCatching { get("https://query1.finance.yahoo.com$path") }
            .getOrElse { get("https://query2.finance.yahoo.com$path") }
        val res = JSONObject(text).getJSONObject("chart").getJSONArray("result").getJSONObject(0)
        val meta = res.getJSONObject("meta")
        val closes = res.optJSONObject("indicators")?.optJSONArray("quote")?.optJSONObject(0)?.optJSONArray("close")
        val pts = mutableListOf<Double>()
        if (closes != null) for (i in 0 until closes.length()) {
            if (!closes.isNull(i)) pts.add(closes.getDouble(i))
        }
        val price = meta.optDouble("regularMarketPrice", pts.lastOrNull() ?: Double.NaN)
        val prev = meta.optDouble("previousClose", meta.optDouble("chartPreviousClose", price))
        return Quote(d, price, prev, meta.optString("currency"), meta.optLong("regularMarketTime"), pts)
    }

    private fun get(url: String): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 10000
        conn.readTimeout = 15000
        conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) BeanNote")
        conn.setRequestProperty("Accept", "application/json")
        try {
            if (conn.responseCode !in 200..299) error("HTTP ${conn.responseCode}")
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
