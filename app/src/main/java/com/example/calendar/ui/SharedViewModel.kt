package com.example.calendar.ui

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import java.time.LocalDate

/**
 * 共享视图模型：SharedViewModel
 * 作用：负责管理整个 App 的公共状态（比如当前选中的日期、当前的视图模式）。
 *
 * 【核心设计思想：数据驱动 UI】
 * 这个 ViewModel 是 Activity 级别的（在 MainActivity 和所有 Fragment 之间共享）。
 * 1. 它可以让 Fragment 之间轻松通信（比如 MonthFragment 改了日期，WeekDayFragment 也能立马知道）。
 * 2. 它能在屏幕旋转、配置改变时存活下来，保证数据不丢失。
 */
class SharedViewModel : ViewModel() {

    /**
     * 【知识点：LiveData 的封装】
     * 为什么要有 _selectedDate (私有) 和 selectedDate (公开) 两个变量？
     * 1. MutableLiveData (_xxx): 只有 ViewModel 内部才能修改它（读写）。
     * 2. LiveData (xxx): 暴露给外部（Activity/Fragment）观察使用，只能读，不能改。
     * 这样保证了数据的安全性，防止 UI 层乱改数据，符合“单向数据流”原则。
     */

    // 当前选中的日期（默认为今天）
    private val _selectedDate = MutableLiveData<LocalDate>(LocalDate.now())
    val selectedDate: LiveData<LocalDate> = _selectedDate

    // 当前的视图模式（默认为月视图）
    private val _viewMode = MutableLiveData<CalendarViewMode>(CalendarViewMode.MONTH)
    val viewMode: LiveData<CalendarViewMode> = _viewMode

    /**
     * 处理顶部“上一个”按钮点击事件
     * 逻辑：根据当前是月视图、周视图还是日视图，决定时间往前推多久。
     */
    fun onPreviousClick() {
        // value 可能是空的（虽然概率很小），给个默认值 LocalDate.now() 保底
        val current = _selectedDate.value ?: LocalDate.now()

        _selectedDate.value = when (_viewMode.value) {
            CalendarViewMode.MONTH -> current.minusMonths(1) // 月视图：上个月
            CalendarViewMode.WEEK -> current.minusWeeks(1)   // 周视图：上一周
            CalendarViewMode.DAY -> current.minusDays(1)     // 日视图：前一天
            else -> current.minusMonths(1)
        }
    }

    /**
     * 处理顶部“下一个”按钮点击事件
     */
    fun onNextClick() {
        val current = _selectedDate.value ?: LocalDate.now()

        _selectedDate.value = when (_viewMode.value) {
            CalendarViewMode.MONTH -> current.plusMonths(1) // 月视图：下个月
            CalendarViewMode.WEEK -> current.plusWeeks(1)   // 周视图：下一周
            CalendarViewMode.DAY -> current.plusDays(1)     // 日视图：后一天
            else -> current.plusMonths(1)
        }
    }

    /**
     * 切换视图模式
     * 场景：用户在下拉菜单里选择了“周视图”
     */
    fun setViewMode(mode: CalendarViewMode) {
        // 只有当模式真的改变时才更新，避免不必要的 UI 刷新
        if (_viewMode.value != mode) {
            _viewMode.value = mode
        }
    }

    /**
     * 更新选中日期
     * 场景：用户在月视图里点击了具体的某一天
     */
    fun setSelectedDate(date: LocalDate) {
        _selectedDate.value = date
    }
}