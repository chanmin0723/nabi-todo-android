package com.nabi.todo

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import java.time.LocalDate

/** 오늘 할 일 + 언젠가 할 일 + 표정이 변하는 나비. 홈 화면과 (폰이 허용하면) 잠금 화면에 둘 수 있어요 */
class NabiTodayWidget : AppWidgetProvider() {

    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
        val rv = build(ctx)
        ids.forEach { mgr.updateAppWidget(it, rv) }
    }

    override fun onReceive(ctx: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_DATE_CHANGED, Intent.ACTION_TIMEZONE_CHANGED -> refresh(ctx)
            else -> super.onReceive(ctx, intent)
        }
    }

    companion object {
        private val ROWS = intArrayOf(R.id.td0, R.id.td1, R.id.td2, R.id.td3, R.id.td4, R.id.td5)

        fun refresh(ctx: Context) {
            val mgr = AppWidgetManager.getInstance(ctx)
            val ids = mgr.getAppWidgetIds(ComponentName(ctx, NabiTodayWidget::class.java))
            if (ids.isEmpty()) return
            val rv = build(ctx)
            ids.forEach { mgr.updateAppWidget(it, rv) }
        }

        private fun mark(p: Int) = when (p) { 2 -> "‼ "; 1 -> "! "; else -> "" }

        private fun build(ctx: Context): RemoteViews {
            val rv = RemoteViews(ctx.packageName, R.layout.widget_today)
            val today = LocalDate.now()
            val (_, tasks) = activeTasks(ctx)
            val mood = Mood.level(tasks)
            val onDay = tasksOnDay(tasks, today)
            val undone = onDay.filter { !it.isDone(today) }
            val later = tasks.filter { it.date == null && !it.isDone(today) }

            rv.setImageViewBitmap(R.id.td_cat, CatFace.bitmap(132, mood))
            rv.setTextViewText(
                R.id.td_head,
                if (onDay.isEmpty()) "오늘은 비었어요" else if (undone.isEmpty()) "오늘 할 일 끝! 🎉" else "오늘 할 일 ${undone.size}개 남음",
            )
            rv.setTextViewText(R.id.td_sub, Mood.text(mood))

            val lines = ArrayList<Pair<String, Int>>()
            val showToday = onDay.take(if (later.isEmpty()) 6 else 4)
            for (t in showToday) {
                val d = t.isDone(today)
                val tm = if (t.time.isNotEmpty()) fmtTimeKo(t.time) + " " else ""
                lines += ((if (d) "✓ " else "□ ") + mark(t.priority) + tm + t.title) to (if (d) 0xFF9A9BB0.toInt() else 0xFF2B2A4C.toInt())
            }
            if (onDay.size > showToday.size) lines += "외 ${onDay.size - showToday.size}개" to 0xFF5B5A80.toInt()
            if (later.isNotEmpty() && lines.size < 6) {
                val room = 6 - lines.size
                for (t in later.take(room)) lines += ("언젠가 · " + t.title) to 0xFF8A6A2C.toInt()
            }
            val shown = lines.take(6)
            for (i in ROWS.indices) {
                if (i < shown.size) {
                    rv.setViewVisibility(ROWS[i], View.VISIBLE)
                    rv.setTextViewText(ROWS[i], shown[i].first)
                    rv.setTextColor(ROWS[i], shown[i].second)
                } else rv.setViewVisibility(ROWS[i], View.GONE)
            }

            val open = Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            val pi = PendingIntent.getActivity(ctx, 300, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            rv.setOnClickPendingIntent(R.id.td_root, pi)
            return rv
        }
    }
}
