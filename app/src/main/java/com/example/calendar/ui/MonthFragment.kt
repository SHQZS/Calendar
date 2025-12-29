package com.example.calendar.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.calendar.CalendarAdapter
import com.example.calendar.CalendarUtils
import com.example.calendar.EditEventActivity
import com.example.calendar.R
import java.time.LocalDate
import java.time.ZoneId

/**
 * 月视图 Fragment：MonthFragment
 * 作用：展示经典的 6行7列 日历网格。
 *
 * 【架构说明】
 * 这个 Fragment 并不自己管理“今天是几号”这种状态，而是完全依赖 SharedViewModel。
 * 这种“UI 只是数据的观察者”的设计模式，是 Google 推荐的 MVVM 架构的最佳实践。
 */
class MonthFragment : Fragment() {

    /**
     * 获取 ViewModel 实例
     * * 【核心知识点：activityViewModels() vs viewModels()】
     * 这里必须使用 activityViewModels()！
     * - viewModels(): 获取的 ViewModel 是属于当前 Fragment 的，Fragment 销毁它就没了。
     * - activityViewModels(): 获取的是属于 宿主 Activity 的 ViewModel。
     * 因为我们需要和 MainActivity 以及其他 Fragment (如周视图) 共享同一个“选中日期”，
     * 所以必须用 Activity 级别的作用域。
     */
    private val sharedViewModel: SharedViewModel by activityViewModels()

    private lateinit var calendarRecyclerView: RecyclerView
    private lateinit var calendarAdapter: CalendarAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        // 加载 fragment_month.xml 布局
        return inflater.inflate(R.layout.fragment_month, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        calendarRecyclerView = view.findViewById(R.id.recyclerView)

        initRecyclerView() // 1. 初始化列表配置
        observeViewModel() // 2. 开始监听数据
    }

    private fun initRecyclerView() {
        // 设置布局管理器为“网格布局”，跨度为 7
        // 因为一周有 7 天，所以我们让每一行显示 7 个格子
        calendarRecyclerView.layoutManager = GridLayoutManager(context, 7)

        // 初始化适配器，并传入点击事件的回调函数
        calendarAdapter = CalendarAdapter { clickedDate ->
            onDateClicked(clickedDate)
        }
        calendarRecyclerView.adapter = calendarAdapter
    }

    /**
     * 观察者模式：监听 ViewModel 的数据变化
     */
    private fun observeViewModel() {
        // 当 MainActivity 里点击了“上个月/下个月”按钮，sharedViewModel.selectedDate 会变。
        // 这里监听到变化后，立刻重新计算日历数据并刷新界面。
        sharedViewModel.selectedDate.observe(viewLifecycleOwner) { date ->
            updateCalendarView(date)
        }
    }

    /**
     * 刷新界面逻辑
     * @param date 当前选中的日期（比如 2025-12-28）
     */
    private fun updateCalendarView(date: LocalDate) {
        // 调用工具类，计算出这就个显示哪 42 天 (上月末尾 + 本月 + 下月开头)
        val daysInMonth = CalendarUtils.daysInMonthArray(date)
        // 将新数据提交给 Adapter，它会自动刷新 RecyclerView
        calendarAdapter.submitList(daysInMonth)
    }

    /**
     * 当用户点击某个日期格子时触发
     */
    private fun onDateClicked(date: LocalDate) {
        // 1. 同步状态：告诉 ViewModel 用户选了哪天，这样切回周视图时也能定位到这一天
        sharedViewModel.setSelectedDate(date)

        // 2. 页面跳转：去添加新日程
        val intent = Intent(requireContext(), EditEventActivity::class.java)

        // 这里的逻辑是：用户点了哪天，进去新增日程时，默认开始时间就是那天的 00:00
        val startMillis = date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        intent.putExtra("default_start_millis", startMillis)

        startActivity(intent)
    }
}