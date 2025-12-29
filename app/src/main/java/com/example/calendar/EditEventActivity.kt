package com.example.calendar

import android.Manifest
import android.app.AlarmManager
import android.app.DatePickerDialog
import android.app.PendingIntent
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * 日程编辑页面：EditEventActivity
 * 功能：
 * 1. 新建日程：从主页跳转过来，填写信息后保存。
 * 2. 编辑日程：点击已有日程进入，回显数据，修改后保存。
 * 3. 核心逻辑：数据库写入 + 设置系统闹钟提醒。
 */
class EditEventActivity : AppCompatActivity() {

    // UI 控件声明
    private lateinit var etTitle: EditText
    private lateinit var etDesc: EditText
    private lateinit var tvStartDate: TextView
    private lateinit var tvStartTime: TextView
    private lateinit var tvEndDate: TextView
    private lateinit var tvEndTime: TextView
    private lateinit var btnSave: Button
    private lateinit var btnDelete: Button
    private lateinit var btnCancel: Button

    // 数据库实例 (懒加载)
    private val database by lazy { AppDatabase.getDatabase(this) }

    // 当前编辑的日程 ID (-1 表示是新建模式)
    private var eventId: Long = -1

    // 使用 LocalDateTime 暂存用户选择的时间
    // 默认开始时间：当前时间的下一分钟（去掉秒数，整洁一点）
    private var startDateTime: LocalDateTime = LocalDateTime.now().withSecond(0).withNano(0)
    // 默认结束时间：开始时间往后推 1 小时
    private var endDateTime: LocalDateTime = startDateTime.plusHours(1)

    // 时间格式化工具 (Java 8 API)
    private val dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_event)

        initViews()         // 1. 初始化控件
        checkIntentData()   // 2. 检查是“新建”还是“编辑”
        updateDateTimeViews() // 3. 刷新界面上的时间显示
        setupClickListeners() // 4. 设置按钮点击事件
    }

    private fun initViews() {
        etTitle = findViewById(R.id.etEventTitle)
        etDesc = findViewById(R.id.etEventDesc)
        tvStartDate = findViewById(R.id.tvStartDate)
        tvStartTime = findViewById(R.id.tvStartTime)
        tvEndDate = findViewById(R.id.tvEndDate)
        tvEndTime = findViewById(R.id.tvEndTime)
        btnSave = findViewById(R.id.btnSave)
        btnDelete = findViewById(R.id.btnDelete)
        btnCancel = findViewById(R.id.btnCancel)
    }

    /**
     * 解析 Intent 传来的数据
     * 逻辑：
     * - 如果有 "event_id"，说明是编辑旧日程 -> 查询数据库回显数据。
     * - 如果没有 "event_id"，说明是新建 -> 看看有没有默认时间 (比如从周视图空白处点进来的)。
     */
    private fun checkIntentData() {
        eventId = intent.getLongExtra("event_id", -1)
        if (eventId != -1L) {
            // 编辑模式：显示删除按钮，并加载数据
            btnDelete.visibility = View.VISIBLE
            loadEventData(eventId)
        } else {
            // 新建模式：检查是否有传入默认开始时间
            val defaultStartMillis = intent.getLongExtra("default_start_millis", -1)
            if (defaultStartMillis != -1L) {
                startDateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(defaultStartMillis), ZoneId.systemDefault())
                endDateTime = startDateTime.plusHours(1)
            }
        }
    }

    // 从数据库加载数据 (异步操作)
    private fun loadEventData(id: Long) {
        // lifecycleScope 是 Activity 专用的协程作用域，页面销毁时会自动取消任务，防止内存泄漏
        lifecycleScope.launch {
            val event = database.eventDao().getEventById(id)
            event?.let {
                etTitle.setText(it.title)
                etDesc.setText(it.description)
                startDateTime = it.startTime
                endDateTime = it.endTime
                updateDateTimeViews() // 数据加载完后，刷新界面
            }
        }
    }

    // 将内存中的 LocalDateTime 对象格式化成字符串，显示在 TextView 上
    private fun updateDateTimeViews() {
        tvStartDate.text = startDateTime.format(dateFormatter)
        tvStartTime.text = startDateTime.format(timeFormatter)
        tvEndDate.text = endDateTime.format(dateFormatter)
        tvEndTime.text = endDateTime.format(timeFormatter)
    }

    private fun setupClickListeners() {
        // 日期时间选择器
        tvStartDate.setOnClickListener { pickDate(true) }
        tvStartTime.setOnClickListener { pickTime(true) }
        tvEndDate.setOnClickListener { pickDate(false) }
        tvEndTime.setOnClickListener { pickTime(false) }

        // 保存前必须检查通知权限 (Android 13+ 新规)
        btnSave.setOnClickListener { checkPermissionAndSave() }

        btnDelete.setOnClickListener { deleteEvent() }
        btnCancel.setOnClickListener { finish() } // 直接关闭页面
    }

    /**
     * 权限检查逻辑 (Android 13 / API 33+)
     * 谷歌为了保护隐私，从 Android 13 开始，App 发通知必须先请求 POST_NOTIFICATIONS 权限。
     */
    private fun checkPermissionAndSave() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                // 如果没权限，弹窗申请
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
            } else {
                // 有权限，直接保存
                saveEvent()
            }
        } else {
            // Android 13 以下不需要动态申请，直接保存
            saveEvent()
        }
    }

    // 权限申请的回调：不管用户同不同意，我们都尝试保存日程
    // (如果用户拒绝了，只是收不到通知，但不影响他使用日历记录功能)
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 101) {
            saveEvent()
            if (grantResults.isNotEmpty() && grantResults[0] != PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "未开启通知权限，日程将不会提醒", Toast.LENGTH_LONG).show()
            }
        }
    }

    // 弹出日期选择器
    private fun pickDate(isStart: Boolean) {
        val current = if (isStart) startDateTime else endDateTime
        DatePickerDialog(this, { _, year, month, dayOfMonth ->
            val newDate = LocalDate.of(year, month + 1, dayOfMonth)
            if (isStart) {
                // 修改开始日期时，保持时间不变
                startDateTime = LocalDateTime.of(newDate, startDateTime.toLocalTime())
                // 逻辑校验：如果开始时间跑到了结束时间后面，自动把结束时间往后推
                if (startDateTime.isAfter(endDateTime)) endDateTime = startDateTime.plusHours(1)
            } else {
                endDateTime = LocalDateTime.of(newDate, endDateTime.toLocalTime())
            }
            updateDateTimeViews()
        }, current.year, current.monthValue - 1, current.dayOfMonth).show()
    }

    // 弹出时间选择器
    private fun pickTime(isStart: Boolean) {
        val current = if (isStart) startDateTime else endDateTime
        TimePickerDialog(this, { _, hourOfDay, minute ->
            val newTime = LocalTime.of(hourOfDay, minute)
            if (isStart) {
                startDateTime = LocalDateTime.of(startDateTime.toLocalDate(), newTime)
                if (startDateTime.isAfter(endDateTime)) endDateTime = startDateTime.plusHours(1)
            } else {
                endDateTime = LocalDateTime.of(endDateTime.toLocalDate(), newTime)
            }
            updateDateTimeViews()
        }, current.hour, current.minute, true).show()
    }

    /**
     * 核心方法：保存日程
     * 1. 校验输入
     * 2. 写入数据库 (Insert 或 Update)
     * 3. 设置闹钟
     */
    private fun saveEvent() {
        val title = etTitle.text.toString()
        if (title.isBlank()) {
            Toast.makeText(this, "请输入标题", Toast.LENGTH_SHORT).show()
            return
        }

        if (endDateTime.isBefore(startDateTime)) {
            Toast.makeText(this, "结束时间不能早于开始时间", Toast.LENGTH_SHORT).show()
            return
        }

        lifecycleScope.launch {
            // 构建对象
            val newEvent = CalendarEvent(
                id = if (eventId == -1L) 0 else eventId, // 如果是新建，ID填0，Room会自动生成
                title = title,
                description = etDesc.text.toString(),
                location = null,
                startTime = startDateTime,
                endTime = endDateTime
            )

            if (eventId == -1L) {
                // 【新建模式】
                // 先插入数据库，并获取 Room 自动生成的新 ID
                val newId = database.eventDao().insertEvent(newEvent)
                // 用新 ID 去设置闹钟 (必须用新 ID，否则无法区分不同日程的闹钟)
                scheduleNotification(newEvent.copy(id = newId), startDateTime)
            } else {
                // 【编辑模式】
                database.eventDao().updateEvent(newEvent)
                // 更新闹钟 (会覆盖掉旧的)
                scheduleNotification(newEvent, startDateTime)
            }
            finish() // 保存成功，关闭页面返回
        }
    }

    /**
     * 核心功能：设置定时提醒
     * 使用 Android 系统服务 AlarmManager 来实现
     */
    private fun scheduleNotification(event: CalendarEvent, dateTime: LocalDateTime) {
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager

        // 1. 准备 Intent：告诉系统闹钟响了之后要发送给谁 (EventAlarmReceiver)
        val intent = Intent(this, EventAlarmReceiver::class.java).apply {
            putExtra("event_id", event.id)
            putExtra("event_title", event.title)
            putExtra("event_desc", event.description)
        }

        // 2. 创建 PendingIntent：这是一个“等待意图”，允许 AlarmManager 在未来某个时间执行上面的 Intent
        // FLAG_IMMUTABLE: Android 12+ 强制要求，表示这个 Intent 不可被外部修改
        // FLAG_UPDATE_CURRENT: 如果已存在相同 ID 的 PendingIntent，则更新其数据 (比如标题改了)
        val pendingIntent = PendingIntent.getBroadcast(
            this,
            event.id.toInt(), // requestCode 使用 eventId，确保每个日程的闹钟是独立的
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        // 3. 计算触发时间 (毫秒)
        val triggerAtMillis = dateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val currentMillis = System.currentTimeMillis()

        // 调试日志：方便排查闹钟是否设置成功 (Logcat 搜索 "CalendarDebug")
        Log.d("CalendarDebug", "准备设置闹钟: 目标时间戳=$triggerAtMillis, 当前时间=$currentMillis")

        // 如果时间已经过了，就不设闹钟了
        if (triggerAtMillis <= currentMillis) return

        // 4. 正式设置闹钟
        try {
            // Android 6.0+ (API 23) 引入了 Doze 模式 (省电模式)，普通 set() 可能会被系统推迟
            // setExactAndAllowWhileIdle 即使在省电模式下也能准时唤醒，适合日历提醒
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
            Log.d("CalendarDebug", "闹钟设置成功！")
        } catch (e: SecurityException) {
            // 异常捕获：防止因缺少 SCHEDULE_EXACT_ALARM 权限导致崩溃
            Log.e("CalendarDebug", "闹钟权限缺失: ${e.message}")
            // 降级处理：使用不精确的闹钟
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }

    // 删除日程
    private fun deleteEvent() {
        if (eventId != -1L) {
            lifecycleScope.launch {
                val eventToDelete = database.eventDao().getEventById(eventId)
                eventToDelete?.let {
                    database.eventDao().deleteEvent(it)
                    // 删除时，记得取消对应的闹钟，释放资源
                    cancelNotification(it.id)
                }
                finish()
            }
        }
    }

    // 取消闹钟
    private fun cancelNotification(eventId: Long) {
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(this, EventAlarmReceiver::class.java)
        // FLAG_NO_CREATE: 如果该 PendingIntent 不存在，不要创建新的，直接返回 null
        val pendingIntent = PendingIntent.getBroadcast(
            this,
            eventId.toInt(),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_NO_CREATE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
        }
    }
}