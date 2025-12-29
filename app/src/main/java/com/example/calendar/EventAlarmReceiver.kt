package com.example.calendar

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat

/**
 * 广播接收器：EventAlarmReceiver
 * 作用：接收系统 AlarmManager 发出的“闹钟响了”的广播，并立即弹出一个通知栏消息提醒用户。
 *
 * 【知识点：BroadcastReceiver】
 * 它是 Android 四大组件之一，专门用于接收系统级或应用级的广播消息。
 * 在这个作业中，它充当了“闹钟响铃者”的角色。
 */
class EventAlarmReceiver : BroadcastReceiver() {

    /**
     * 当接收到广播时，系统会自动调用此方法
     * 注意：onReceive 运行在主线程，不能执行耗时操作（如网络请求），但发通知很快，没问题。
     */
    override fun onReceive(context: Context, intent: Intent) {
        // 1. 从 Intent 中解包数据
        // 这些数据是在 EditEventActivity 设置闹钟时塞进去的
        val eventId = intent.getLongExtra("event_id", -1)
        val title = intent.getStringExtra("event_title") ?: "日程提醒"
        val desc = intent.getStringExtra("event_desc") ?: ""

        // 获取系统通知服务
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "calendar_event_channel"

        // 2. 创建通知渠道 (Notification Channel)
        // 【兼容性适配关键点】
        // 从 Android 8.0 (API 26) 开始，Google 强制要求所有通知必须属于某个“渠道”。
        // 目的是让用户可以在系统设置里精细控制每一类通知（比如关掉广告推送，但保留重要提醒）。
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "日程提醒", // 這是用户在手机设置里看到的渠道名称
                NotificationManager.IMPORTANCE_HIGH // 设为 High，通知会弹出并发出声音
            ).apply {
                description = "当到达日程开始时间时显示的提醒"
                enableVibration(true) // 允许震动
            }
            notificationManager.createNotificationChannel(channel)
        }

        // 3. 设置“点击通知后跳转到哪里”
        // 这里我们让用户点击通知时，打开 App 的主页 (MainActivity)
        val tapIntent = Intent(context, MainActivity::class.java).apply {
            // FLAG_ACTIVITY_CLEAR_TASK: 清空任务栈，这样用户点返回键时是直接退出 App，而不是回到奇怪的中间页
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        // 【知识点：PendingIntent】
        // Intent 是“我想做某事”，PendingIntent 是“我授权给别人（这里是系统通知栏）在未来某个时间帮我做某事”。
        val pendingIntent = PendingIntent.getActivity(
            context,
            eventId.toInt(), // 使用 eventId 作为 requestCode，区分不同的通知点击事件
            tapIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        // 4. 构建通知样式
        // 使用 NotificationCompat 可以在低版本 Android 上也能正常显示
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_menu_my_calendar) // 状态栏小图标
            .setContentTitle(title)       // 标题
            .setContentText(desc)         // 内容
            .setStyle(NotificationCompat.BigTextStyle().bigText(desc)) // 如果描述很长，支持展开阅读
            .setPriority(NotificationCompat.PRIORITY_HIGH) // 适配 Android 7.1 及以下的高优先级
            .setContentIntent(pendingIntent) // 绑定点击跳转
            .setAutoCancel(true) // 用户点击后，通知自动消失
            .build()

        // 5. 正式发送通知
        // notify(id, notification): 这里的 id 很重要。
        // 如果所有通知 id 都一样，新通知会覆盖旧通知。
        // 我们用 eventId 做 id，这样每个日程的提醒都是独立的，可以共存。
        notificationManager.notify(eventId.toInt(), notification)
    }
}