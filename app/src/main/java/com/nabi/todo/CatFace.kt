package com.nabi.todo

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.Dp
import java.time.temporal.ChronoUnit
import java.time.LocalDate
import java.time.LocalTime

/**
 * 할 일을 미룰수록 나비의 표정이 점점 화나요 (0 행복 → 4 폭발 직전).
 * 0: 오늘 할 일을 다 끝냈거나 없음 / 1: 오늘 할 일이 남음 / 2: 밀린 일 1개
 * 3: 밀린 일 2~3개 또는 3일 넘게 밀림 / 4: 밀린 일 4개 이상 또는 7일 넘게 밀림
 */
object Mood {
    fun level(tasks: List<Task>, today: LocalDate = LocalDate.now(), now: LocalTime = LocalTime.now()): Int {
        var overdue = 0
        var maxDays = 0L
        val todays = tasksOnDay(tasks, today)
        val pending = todays.filter { !it.isDone(today) }
        for (t in pending) {
            val tm = try { if (t.time.isNotEmpty()) LocalTime.parse(t.time) else null } catch (e: Exception) { null }
            if (tm != null && tm.isBefore(now)) overdue++
        }
        for (t in tasks) {
            if (!t.isOverdue(today)) continue
            overdue++
            val last = try { LocalDate.parse(t.endDate.ifEmpty { t.date ?: "" }) } catch (e: Exception) { today }
            maxDays = maxOf(maxDays, ChronoUnit.DAYS.between(last, today))
        }
        return when {
            overdue >= 4 || maxDays >= 7 -> 4
            overdue >= 2 || maxDays >= 3 -> 3
            overdue == 1 -> 2
            pending.isNotEmpty() -> 1
            else -> 0
        }
    }

    fun text(level: Int) = when (level) {
        0 -> "냐옹~ 기분 최고예요"
        1 -> "나비가 지켜보고 있어요"
        2 -> "밀린 일이 있어요… 슬슬 신경 쓰여요"
        3 -> "나비가 화났어요! 어서 끝내요"
        else -> "나비가 폭발 직전이에요!!"
    }
}

object CatFace {
    private fun p(color: Int, style: Paint.Style = Paint.Style.FILL, w: Float = 0f) =
        Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; this.style = style; strokeWidth = w; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }

    fun draw(c: Canvas, size: Float, mood: Int) {
        val u = size / 100f
        c.save()
        c.scale(u, u)
        val ink = Color.parseColor("#2B2A4C")
        val face = when (mood) { 0, 1 -> "#FFF6EA"; 2 -> "#FFEBDD"; 3 -> "#FFD9CF"; else -> "#FFB9A8" }
        val facePaint = p(Color.parseColor(face))
        val line = p(ink, Paint.Style.STROKE, 2.6f)

        // 귀
        val earL = Path().apply { moveTo(17f, 44f); lineTo(21f, 9f); lineTo(46f, 30f); close() }
        val earR = Path().apply { moveTo(83f, 44f); lineTo(79f, 9f); lineTo(54f, 30f); close() }
        c.drawPath(earL, p(Color.parseColor("#F4A259")))
        c.drawPath(earR, p(Color.parseColor("#9AA0B5")))
        c.drawPath(earL, line); c.drawPath(earR, line)
        val inL = Path().apply { moveTo(23f, 36f); lineTo(25f, 18f); lineTo(37f, 30f); close() }
        val inR = Path().apply { moveTo(77f, 36f); lineTo(75f, 18f); lineTo(63f, 30f); close() }
        val pink = p(Color.parseColor(if (mood >= 3) "#E8626F" else "#F9B7C0"))
        c.drawPath(inL, pink); c.drawPath(inR, pink)

        // 얼굴
        val head = RectF(12f, 26f, 88f, 90f)
        c.drawOval(head, facePaint)
        c.save(); c.clipPath(Path().apply { addOval(head, Path.Direction.CW) })
        c.drawOval(RectF(8f, 20f, 40f, 54f), p(Color.parseColor("#F4A259"))) // 이마 한쪽 주황 무늬
        c.drawOval(RectF(66f, 70f, 98f, 100f), p(Color.parseColor("#C7CBDB"))) // 볼 한쪽 회색 무늬
        c.restore()
        c.drawOval(head, line)

        val eyeY = 56f
        val lx = 36f
        val rx = 64f
        val inkFill = p(ink)
        val stroke = p(ink, Paint.Style.STROKE, 3f)
        when (mood) {
            0 -> { // 행복: ^ ^ + 볼터치
                c.drawArc(RectF(lx - 6, eyeY - 5, lx + 6, eyeY + 5), 200f, 140f, false, stroke)
                c.drawArc(RectF(rx - 6, eyeY - 5, rx + 6, eyeY + 5), 200f, 140f, false, stroke)
                val blush = p(Color.argb(120, 255, 140, 150))
                c.drawCircle(27f, 68f, 5f, blush); c.drawCircle(73f, 68f, 5f, blush)
            }
            1 -> { // 보통: 동그란 눈
                for (x in floatArrayOf(lx, rx)) {
                    c.drawCircle(x, eyeY, 5.2f, inkFill)
                    c.drawCircle(x - 1.6f, eyeY - 1.8f, 1.6f, p(Color.WHITE))
                }
            }
            2 -> { // 못마땅: 반쯤 감긴 눈
                for (x in floatArrayOf(lx, rx)) {
                    c.drawCircle(x, eyeY, 5.2f, inkFill)
                    c.drawRect(x - 7f, eyeY - 7f, x + 7f, eyeY - 1.5f, facePaint)
                    c.drawLine(x - 6.5f, eyeY - 1.5f, x + 6.5f, eyeY - 1.5f, stroke)
                }
            }
            3 -> { // 화남: 찌푸린 눈썹
                for (x in floatArrayOf(lx, rx)) c.drawOval(RectF(x - 6.5f, eyeY - 3.5f, x + 6.5f, eyeY + 3.5f), inkFill)
                val b = p(ink, Paint.Style.STROKE, 3.6f)
                c.drawLine(26f, 45f, 44f, 51f, b); c.drawLine(74f, 45f, 56f, 51f, b)
            }
            else -> { // 폭발 직전: 이글이글 눈
                for (x in floatArrayOf(lx, rx)) {
                    c.drawOval(RectF(x - 7f, eyeY - 4f, x + 7f, eyeY + 4f), p(Color.parseColor("#C0262D")))
                    c.drawOval(RectF(x - 4.5f, eyeY - 2.4f, x + 4.5f, eyeY + 2.4f), inkFill)
                    c.drawCircle(x - 1.5f, eyeY - 1f, 1.2f, p(Color.WHITE))
                }
                val b = p(ink, Paint.Style.STROKE, 4.4f)
                c.drawLine(24f, 42f, 45f, 52f, b); c.drawLine(76f, 42f, 55f, 52f, b)
                val red = p(Color.parseColor("#E03A3A"), Paint.Style.STROKE, 2.8f)
                // 💢 같은 핏줄 표시
                c.drawArc(RectF(76f, 10f, 86f, 20f), 180f, 90f, false, red)
                c.drawArc(RectF(88f, 10f, 98f, 20f), 270f, 90f, false, red)
                c.drawArc(RectF(76f, 22f, 86f, 32f), 90f, 90f, false, red)
                c.drawArc(RectF(88f, 22f, 98f, 32f), 0f, 90f, false, red)
                val flush = p(Color.argb(150, 230, 60, 60))
                c.drawCircle(26f, 68f, 6f, flush); c.drawCircle(74f, 68f, 6f, flush)
            }
        }

        // 코
        c.drawPath(Path().apply { moveTo(46f, 62f); lineTo(54f, 62f); lineTo(50f, 67f); close() }, p(Color.parseColor("#F27C8D")))

        // 입
        val m = p(ink, Paint.Style.STROKE, 2.8f)
        when (mood) {
            0 -> { c.drawArc(RectF(42f, 65f, 50f, 75f), 0f, 180f, false, m); c.drawArc(RectF(50f, 65f, 58f, 75f), 0f, 180f, false, m) }
            1 -> { c.drawArc(RectF(43f, 66f, 50f, 72f), 0f, 180f, false, m); c.drawArc(RectF(50f, 66f, 57f, 72f), 0f, 180f, false, m) }
            2 -> c.drawLine(44f, 73f, 56f, 73f, m)
            3 -> c.drawArc(RectF(42f, 72f, 58f, 84f), 200f, 140f, false, m)
            else -> {
                val z = Path().apply { moveTo(38f, 79f); lineTo(44f, 73f); lineTo(50f, 79f); lineTo(56f, 73f); lineTo(62f, 79f) }
                c.drawPath(z, p(ink, Paint.Style.STROKE, 3.2f))
            }
        }

        // 수염
        val w = p(Color.parseColor("#8A8CA8"), Paint.Style.STROKE, 1.6f)
        c.drawLine(10f, 62f, 28f, 65f, w); c.drawLine(10f, 71f, 28f, 69f, w)
        c.drawLine(90f, 62f, 72f, 65f, w); c.drawLine(90f, 71f, 72f, 69f, w)
        c.restore()
    }

    fun bitmap(px: Int, mood: Int): Bitmap {
        val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        draw(Canvas(bmp), px.toFloat(), mood)
        return bmp
    }
}

@Composable
fun CatFaceImage(mood: Int, size: Dp) {
    androidx.compose.foundation.Canvas(Modifier.size(size)) {
        drawIntoCanvas { c -> CatFace.draw(c.nativeCanvas, this.size.width, mood) }
    }
}

