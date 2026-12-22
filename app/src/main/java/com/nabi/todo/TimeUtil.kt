package com.nabi.todo


/** "17:30" -> "오후 5시 30분" */
fun fmtTimeKo(t: String): String {
    if (t.isEmpty()) return t
    val h = t.substringBefore(':').toIntOrNull() ?: return t
    val m = t.substringAfter(':', "0").toIntOrNull() ?: return t
    return fmtHm(h, m)
}

fun fmtHm(h: Int, m: Int): String {
    val ap = if (h < 12) "오전" else "오후"
    val h12 = if (h % 12 == 0) 12 else h % 12
    return if (m == 0) "$ap ${h12}시" else "$ap ${h12}시 ${m}분"
}

/** 제목에서 읽어 낸 시간(HH:mm)과 날짜 말(오늘/내일/모레) */
data class ParsedWhen(val hhmm: String?, val dayOffset: Int?)

private val RE_KO = Regex("(오전|오후|아침|새벽|저녁|밤|낮)?\\s*(\\d{1,2})\\s*시(?!간)\\s*(?:(\\d{1,2})\\s*분|(반))?")
private val RE_COLON = Regex("(\\d{1,2}):(\\d{2})\\s*(am|pm|AM|PM)?")
private val RE_AMPM = Regex("(\\d{1,2})\\s*(am|pm|AM|PM)")

private fun resolveHour(h: Int, ap: String?): Int? {
    if (h < 0 || h > 24) return null
    return when (ap) {
        "오전", "아침", "새벽", "am", "AM" -> if (h == 12) 0 else h
        "오후", "저녁", "낮", "pm", "PM" -> if (h < 12) h + 12 else h
        "밤" -> if (h == 12) 0 else if (h < 12) h + 12 else h
        else -> when {
            h in 1..6 -> h + 12 // "3시 회의" 는 보통 오후
            h == 24 -> 0
            else -> h
        }
    }?.takeIf { it in 0..23 }
}

fun parseKoTime(s: String): ParsedWhen? {
    val offset = when {
        s.contains("모레") -> 2
        s.contains("내일") -> 1
        s.contains("오늘") -> 0
        else -> null
    }
    var hhmm: String? = null
    RE_KO.find(s)?.let { m ->
        val h = resolveHour(m.groupValues[2].toInt(), m.groupValues[1].ifEmpty { null })
        val min = when {
            m.groupValues[4].isNotEmpty() -> 30
            m.groupValues[3].isNotEmpty() -> m.groupValues[3].toInt()
            else -> 0
        }
        if (h != null && min in 0..59) hhmm = String.format("%02d:%02d", h, min)
    }
    if (hhmm == null) RE_COLON.find(s)?.let { m ->
        val h = resolveHour(m.groupValues[1].toInt(), m.groupValues[3].ifEmpty { null })
        val min = m.groupValues[2].toInt()
        if (h != null && min in 0..59) hhmm = String.format("%02d:%02d", h, min)
    }
    if (hhmm == null) RE_AMPM.find(s)?.let { m ->
        val h = resolveHour(m.groupValues[1].toInt(), m.groupValues[2])
        if (h != null) hhmm = String.format("%02d:00", h)
    }
    if (hhmm == null && offset == null) return null
    return ParsedWhen(hhmm, offset)
}

fun remindLabel(min: Int): String = when {
    min < 0 -> "알림 없음"
    min == 0 -> "정각"
    min == 10 -> "10분 전"
    min == 30 -> "30분 전"
    min == 60 -> "1시간 전"
    min % 60 == 0 && min <= 1440 -> "${min / 60}시간 전"
    else -> "${min}분 전"
}

