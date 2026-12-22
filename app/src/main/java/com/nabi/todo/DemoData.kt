package com.nabi.todo

import java.time.LocalDate

const val DEMO_CID = "__demo__"

/** 스토어 스크린샷용 예시 일정(내 일정이 아님). 기기에도 서버에도 저장되지 않아요 */
object DemoData {
    val groups = listOf(
        Group("d1", "공부", 0xFF7AA7F0),
        Group("d2", "운동", 0xFF5FBF8F),
        Group("d3", "집안일", 0xFFF2C94C),
        Group("d4", "약속", 0xFFE5707E),
    )

    private fun mk(
        id: String, title: String, date: String?, time: String = "", gid: String = "d1", prio: Int = 0,
        done: Boolean = false, remind: Int = 10, end: String = "",
    ) = Task(
        id = id, title = title, note = "", date = date, time = time, groupId = gid, priority = prio,
        subs = emptyList(), repeat = "none", until = "", skip = emptyList(), remind = if (time.isEmpty()) -1 else remind,
        state = if (done) mapOf("once" to Occ(true, emptyMap())) else emptyMap(),
        order = id.hashCode().toDouble(), created = 0L, endDate = end,
    )

    fun tasks(): List<Task> {
        val t = LocalDate.now()
        fun d(off: Long) = t.plusDays(off).toString()
        val out = ArrayList<Task>()
        // 오늘
        out += mk("a1", "아침 스트레칭", d(0), "07:30", "d2", 0, done = true)
        out += mk("a2", "영어 단어 30개 외우기", d(0), "10:00", "d1", 1)
        out += mk("a3", "팀 회의 자료 정리", d(0), "14:00", "d1", 2)
        out += mk("a4", "장보기", d(0), "18:30", "d3", 0)
        out += mk("a5", "친구와 저녁 약속", d(0), "19:30", "d4", 1)
        out += mk("a6", "책 20쪽 읽기", d(0), "", "d1", 0)
        // 지난 날: 다 끝낸 날(고양이)
        for (k in 1L..6L) {
            if (k == 2L) continue
            out += mk("p${k}a", "운동 30분", d(-k), "07:00", "d2", 0, done = true)
            out += mk("p${k}b", "공부", d(-k), "", "d1", 0, done = true)
        }
        // 밀린 일 1개(표정 예시)
        out += mk("o1", "치과 예약 전화하기", d(-2), "", "d3", 1)
        // 앞으로
        out += mk("f1", "스터디 발표 준비", d(1), "16:00", "d1", 2)
        out += mk("f2", "여행 준비", d(3), "", "d4", 1, end = d(5))
        out += mk("f3", "엄마 생신 선물 사기", d(4), "", "d4", 2)
        out += mk("f4", "대청소", d(6), "10:00", "d3", 0)
        out += mk("f5", "헬스장 가기", d(2), "19:00", "d2", 0)
        // 나중에
        out += mk("l1", "여권 갱신하기", null, "", "d3", 1)
        out += mk("l2", "책상 정리하기", null, "", "d3", 0)
        out += mk("l3", "새 운동화 알아보기", null, "", "d2", 0)
        return out
    }
}
