package com.beanowners.beannote.data

import org.json.JSONArray
import org.json.JSONObject

data class Term(
    val id: String,
    val name: String,
    val en: String,
    val category: String,
    val summary: String,
    val details: List<String>,
    val related: List<String>,
)

data class Origin(
    val id: String,
    val name: String,
    val continent: String,
    val summary: String,
    val harvest: String,
    val processes: String,
    val varieties: String,
    val grades: String,
    val notes: List<String>,
    val beans: List<GreenBean> = emptyList(),
)

/** 그 나라에서 거래되는 생두 하나 (유통명 기준) */
data class GreenBean(
    val name: String,
    val en: String,
    val region: String,
    val grade: String,
    val process: String,
    val varieties: String,
    val altitude: String,
    val flavor: String,
    val type: String,
    val note: String,
    val base: String = name,
    val baseEn: String = en,
    val lineNote: String = "",
)

data class NewsItem(
    val date: String,
    val category: String,
    val title: String,
    val body: String,
    val source: String,
)

/** 시세 화면에 보여줄 종목 (야후 파이낸스 코드) */
data class QuoteDef(
    val symbol: String,
    val name: String,
    val group: String,
    val unit: String = "",
    val note: String = "",
)

data class BeanData(
    val dataVersion: Int,
    val label: String,
    val updatedAt: String,
    val terms: List<Term>,
    val origins: List<Origin>,
    val news: List<NewsItem>,
    val quotes: List<QuoteDef> = emptyList(),
) {
    fun termById(id: String) = terms.firstOrNull { it.id == id }
    fun originById(id: String) = origins.firstOrNull { it.id == id }

    companion object {
        fun parse(text: String): BeanData {
            val o = JSONObject(text)
            return BeanData(
                dataVersion = o.optInt("dataVersion", 0),
                label = o.optString("label"),
                updatedAt = o.optString("updatedAt"),
                terms = o.optJSONArray("terms").objects().map {
                    Term(
                        id = it.getString("id"),
                        name = it.getString("name"),
                        en = it.optString("en"),
                        category = it.optString("category"),
                        summary = it.optString("summary"),
                        details = it.optJSONArray("details").strings(),
                        related = it.optJSONArray("related").strings(),
                    )
                },
                origins = o.optJSONArray("origins").objects().map {
                    Origin(
                        id = it.getString("id"),
                        name = it.getString("name"),
                        continent = it.optString("continent"),
                        summary = it.optString("summary"),
                        harvest = it.optString("harvest"),
                        processes = it.optString("processes"),
                        varieties = it.optString("varieties"),
                        grades = it.optString("grades"),
                        notes = it.optJSONArray("notes").strings(),
                        beans = it.optJSONArray("beans").objects().map { b ->
                            GreenBean(
                                name = b.optString("name"), en = b.optString("en"),
                                region = b.optString("region"), grade = b.optString("grade"),
                                process = b.optString("process"), varieties = b.optString("varieties"),
                                altitude = b.optString("altitude"), flavor = b.optString("flavor"),
                                type = b.optString("type"), note = b.optString("note"),
                                base = b.optString("base").ifBlank { b.optString("name") },
                                baseEn = b.optString("baseEn").ifBlank { b.optString("en") },
                                lineNote = b.optString("lineNote"),
                            )
                        },
                    )
                },
                news = o.optJSONArray("news").objects().map {
                    NewsItem(
                        date = it.optString("date"),
                        category = it.optString("category"),
                        title = it.optString("title"),
                        body = it.optString("body"),
                        source = it.optString("source"),
                    )
                }.sortedByDescending { it.date },
                quotes = o.optJSONArray("quotes").objects().map {
                    QuoteDef(
                        symbol = it.getString("symbol"),
                        name = it.optString("name"),
                        group = it.optString("group"),
                        unit = it.optString("unit"),
                        note = it.optString("note"),
                    )
                },
            )
        }
    }
}

private fun JSONArray?.objects(): List<JSONObject> =
    if (this == null) emptyList() else (0 until length()).map { getJSONObject(it) }

private fun JSONArray?.strings(): List<String> =
    if (this == null) emptyList() else (0 until length()).map { getString(it) }
