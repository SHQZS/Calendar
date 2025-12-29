package com.example.calendar.ui

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import com.alamkanak.weekview.WeekView
import com.alamkanak.weekview.WeekViewEntity
import com.example.calendar.AppDatabase
import com.example.calendar.CalendarEvent
import com.example.calendar.EditEventActivity
import com.example.calendar.R
import kotlinx.coroutines.launch
import java.time.ZoneId
import java.util.Calendar

/**
 * 周视图/日视图 Fragment：WeekDayFragment
 * 作用：复用同一个 Fragment 来展示“周视图”和“日视图”。
 * 区别仅在于 WeekView 配置显示的列数是 7 还是 1。
 *
 * 【技术难点：第三方库适配】
 * 我们使用了 'Android-Week-View' 开源库来绘制复杂的时间轴。
 * 挑战在于：这个库底层使用的是旧版的 java.util.Calendar，而我们的数据库使用的是新版的 java.time.LocalDateTime。
 * 所以在 Adapter 里需要进行大量的时间类型转换。
 */
class WeekDayFragment : Fragment() {

    // 同样获取 Activity 级别的 SharedViewModel，以便响应 MainActivity 的日期切换
    private val sharedViewModel: SharedViewModel by activityViewModels()

    // 第三方库的核心控件
    private lateinit var weekView: WeekView

    // 数据库实例
    private val database by lazy { AppDatabase.getDatabase(requireContext()) }

    // 标记当前是周视图(true) 还是 日视图(false)，默认是周视图
    private var isWeekView: Boolean = true

    /**
     * 【核心内部类：适配器】
     * 继承自库提供的 SimpleAdapter。
     * 作用：把我们的 CalendarEvent（数据库实体）转换成 WeekViewEntity（UI 绘制对象）。
     */
    private val adapter = object : WeekView.SimpleAdapter<CalendarEvent>() {

        override fun onCreateEntity(item: CalendarEvent): WeekViewEntity {
            // 1. 【时间类型转换】
            // 库需要 java.util.Calendar，但 item.startTime 是 java.time.LocalDateTime。
            // 必须先转成 Instant，再转 Date，最后设置给 Calendar。虽然繁琐，但是为了兼容必须这么做。
            val startCalendar = Calendar.getInstance()
            startCalendar.time = java.util.Date.from(item.startTime.atZone(ZoneId.systemDefault()).toInstant())

            val endCalendar = Calendar.getInstance()
            endCalendar.time = java.util.Date.from(item.endTime.atZone(ZoneId.systemDefault()).toInstant())

            // 2. 定义样式 (蓝色背景，白色文字)
            val style = WeekViewEntity.Style.Builder()
                .setBackgroundColor(Color.parseColor("#2196F3"))
                .setTextColor(Color.WHITE)
                .build()

            // 3. 构建并返回库需要的实体对象
            return WeekViewEntity.Event.Builder(item)
                .setId(item.id)
                .setTitle(item.title)
                .setStartTime(startCalendar)
                .setEndTime(endCalendar)
                .setStyle(style)
                .build()
        }

        // 当用户点击某个日程块时 -> 跳转去编辑
        override fun onEventClick(data: CalendarEvent) {
            val intent = Intent(requireContext(), EditEventActivity::class.java)
            intent.putExtra("event_id", data.id) // 传递 ID，EditEventActivity 会去查数据库回显
            startActivity(intent)
        }

        // 当用户点击空白区域时 -> 跳转去新建
        // 注意：这里库回调给我们的 'date' 是 Calendar 类型
        override fun onEmptyViewClick(date: Calendar) {
            val intent = Intent(requireContext(), EditEventActivity::class.java)
            // 把点击的时间点转成毫秒数传过去，作为默认开始时间
            intent.putExtra("default_start_millis", date.timeInMillis)
            startActivity(intent)
        }
    }

    /**
     * 【设计模式：静态工厂方法】
     * 为什么不直接用构造函数传参？
     * 因为 Fragment 在屏幕旋转重建时，系统只调用无参构造函数。
     * 使用 newInstance + arguments (这里简化为属性赋值，标准做法是用 Bundle) 是更安全的做法。
     */
    companion object {
        fun newInstance(isWeekView: Boolean): WeekDayFragment {
            val fragment = WeekDayFragment()
            fragment.isWeekView = isWeekView
            return fragment
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_week_day, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        weekView = view.findViewById(R.id.weekView)

        setupWeekView()     // 1. 配置视图参数
        observeViewModel()  // 2. 监听数据变化
    }

    private fun setupWeekView() {
        // 绑定适配器
        weekView.adapter = adapter
        // 核心配置：如果是周视图显示 7 天，日视图显示 1 天
        weekView.numberOfVisibleDays = if (isWeekView) 7 else 1
    }

    private fun observeViewModel() {
        // 1. 监听选中日期的变化 (比如在月视图点了某天，或者按了顶部“下一个”按钮)
        sharedViewModel.selectedDate.observe(viewLifecycleOwner) { date ->
            // 将 LocalDate 转为 Calendar，让 WeekView 滚动到指定日期
            val calendar = Calendar.getInstance()
            calendar.set(date.year, date.monthValue - 1, date.dayOfMonth)
            weekView.scrollToDate(calendar)
        }

        // 2. 监听数据库的所有日程数据
        // 使用协程收集 Flow 数据，实现“数据变动 -> 界面自动刷新”
        lifecycleScope.launch {
            database.eventDao().getAllEvents().collect { events ->
                // 把最新的日程列表交给 Adapter，它会自动根据 onCreateEntity 里的逻辑去转换并显示
                adapter.submitList(events)
            }
        }
    }
}