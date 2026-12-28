package com.conectacecyte.app.data

import org.json.JSONArray
import org.json.JSONObject

internal fun encodeTimetable(t: Timetable): String {
    val slots = JSONArray()
    t.slots.forEach { s ->
        val cells = JSONArray()
        s.cells.forEach { c -> cells.put(JSONObject().put("s", c.subject).put("t", c.teacher)) }
        slots.put(
            JSONObject()
                .put("id", s.id)
                .put("start", s.startMin)
                .put("end", s.endMin)
                .put("break", s.isBreak)
                .put("cells", cells)
        )
    }
    return JSONObject()
        .put("days", t.days)
        .put("group", t.group)
        .put("period", t.period)
        .put("slots", slots)
        .toString()
}

internal fun decodeTimetable(json: String?): Timetable {
    if (json.isNullOrBlank()) return Timetable()
    return runCatching {
        val o = JSONObject(json)
        val arr = o.getJSONArray("slots")
        val slots = List(arr.length()) { i ->
            val so = arr.getJSONObject(i)
            val ca = so.getJSONArray("cells")
            val cells = List(MAX_DAYS) { d ->
                if (d < ca.length()) {
                    val co = ca.getJSONObject(d)
                    Cell(co.optString("s"), co.optString("t"))
                } else Cell()
            }
            Slot(so.getString("id"), so.getInt("start"), so.getInt("end"), so.optBoolean("break", false), cells)
        }
        Timetable(o.optInt("days", 5), o.optString("group"), o.optString("period"), slots)
    }.getOrDefault(Timetable())
}

internal fun encodeTasks(list: List<TaskItem>): String {
    val arr = JSONArray()
    list.forEach {
        arr.put(
            JSONObject()
                .put("id", it.id)
                .put("title", it.title)
                .put("subject", it.subject)
                .put("due", it.dueEpochDay ?: -1L)
                .put("priority", it.priority.name)
                .put("done", it.done)
        )
    }
    return arr.toString()
}

internal fun decodeTasks(json: String?): List<TaskItem> {
    if (json.isNullOrBlank()) return emptyList()
    return runCatching {
        val arr = JSONArray(json)
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            val due = o.optLong("due", -1L)
            TaskItem(
                id = o.getString("id"),
                title = o.optString("title", o.optString("text")),
                subject = o.optString("subject"),
                dueEpochDay = if (due >= 0) due else null,
                priority = runCatching { Priority.valueOf(o.optString("priority", "NORMAL")) }.getOrDefault(Priority.NORMAL),
                done = o.optBoolean("done", false)
            )
        }
    }.getOrDefault(emptyList())
}

internal fun encodeGrades(list: List<GradeEntry>): String {
    val arr = JSONArray()
    list.forEach {
        arr.put(
            JSONObject()
                .put("id", it.id)
                .put("subject", it.subject)
                .put("name", it.name)
                .put("score", it.score)
                .put("weight", it.weight)
        )
    }
    return arr.toString()
}

internal fun decodeGrades(json: String?): List<GradeEntry> {
    if (json.isNullOrBlank()) return emptyList()
    return runCatching {
        val arr = JSONArray(json)
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            GradeEntry(o.getString("id"), o.getString("subject"), o.optString("name"), o.getDouble("score"), o.getDouble("weight"))
        }
    }.getOrDefault(emptyList())
}

internal fun encodeAbsences(map: Map<String, Int>): String {
    val o = JSONObject()
    map.forEach { (k, v) -> o.put(k, v) }
    return o.toString()
}

internal fun decodeAbsences(json: String?): Map<String, Int> {
    if (json.isNullOrBlank()) return emptyMap()
    return runCatching {
        val o = JSONObject(json)
        o.keys().asSequence().associateWith { o.getInt(it) }
    }.getOrDefault(emptyMap())
}

internal fun encodeLongMap(map: Map<String, Long>): String {
    val o = JSONObject()
    map.forEach { (k, v) -> o.put(k, v) }
    return o.toString()
}

internal fun decodeLongMap(json: String?): Map<String, Long> {
    if (json.isNullOrBlank()) return emptyMap()
    return runCatching {
        val o = JSONObject(json)
        o.keys().asSequence().associateWith { o.getLong(it) }
    }.getOrDefault(emptyMap())
}
