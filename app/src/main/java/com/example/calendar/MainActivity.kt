package com.example.calendar

import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.ImageButton
import android.widget.Spinner
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.example.calendar.ui.CalendarViewMode
import com.example.calendar.ui.MonthFragment
import com.example.calendar.ui.SharedViewModel
import com.example.calendar.ui.WeekDayFragment
import java.time.format.DateTimeFormatter

/**
 * 主界面：MainActivity
 * * 【架构设计】
 * 本项目采用“单 Activity 多 Fragment”的架构。
 * - MainActivity 负责管理顶部的工具栏（Toolbar）和中间的 Fragment 容器。
 * - 具体的日历内容（月视图、周视图）由 Fragment 负责展示。
 * - 它们之间通过 SharedViewModel 进行数据通信，实现 UI 和数据的解耦。
 */
class MainActivity : AppCompatActivity() {

    // 使用 Jetpack 的 viewModels() 委托属性获取 ViewModel 实例
    // 优势：当 Activity 因为屏幕旋转等原因重建时，ViewModel 里的数据（如选中日期）不会丢失
    private val sharedViewModel: SharedViewModel by viewModels()

    // 顶部的日期显示文本（比如 "2025年 12月"）
    private lateinit var tvDateRange: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        initToolbar()       // 1. 初始化顶部按钮和下拉菜单
        observeViewModel()  // 2. 开始监听数据变化，实现 UI 的自动更新
    }

    /**
     * 初始化顶部工具栏
     * 包含：上一个/下一个按钮、日期标题、视图模式切换的下拉菜单
     */
    private fun initToolbar() {
        val btnPrev = findViewById<ImageButton>(R.id.btnPrev)
        val btnNext = findViewById<ImageButton>(R.id.btnNext)
        tvDateRange = findViewById(R.id.tvCurrentDateRange)
        val spinner = findViewById<Spinner>(R.id.spinnerViewMode)

        // 按钮点击时，只负责通知 ViewModel“用户点了按钮”，具体的日期计算逻辑交由 ViewModel 处理
        // 这样体现了 UI 层只负责展示，逻辑层负责计算的分层思想。
        btnPrev.setOnClickListener { sharedViewModel.onPreviousClick() }
        btnNext.setOnClickListener { sharedViewModel.onNextClick() }

        // 配置下拉菜单 (Spinner) 的选项
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, listOf("月视图", "周视图", "日视图"))
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinner.adapter = adapter

        // 监听下拉菜单的选择事件
        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                // 根据选中的位置，决定切换到哪种模式
                val mode = when (position) {
                    0 -> CalendarViewMode.MONTH
                    1 -> CalendarViewMode.WEEK
                    2 -> CalendarViewMode.DAY
                    else -> CalendarViewMode.MONTH
                }
                // 通知 ViewModel 模式变了，LiveData 会触发回调，进而切换 Fragment
                sharedViewModel.setViewMode(mode)

                // 小细节：强制修改 Spinner 选中项的文字颜色为白色，适配深色 Toolbar 背景
                (view as? TextView)?.setTextColor(getColor(android.R.color.white))
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    /**
     * 核心逻辑：观察 ViewModel 的数据变化 (Observer Pattern)
     * 只要 ViewModel 里的 LiveData 变了，这里就会自动收到通知并更新 UI。
     */
    private fun observeViewModel() {
        // 1. 监听“视图模式”变化 -> 动态切换 Fragment
        sharedViewModel.viewMode.observe(this) { mode ->
            val fragment: Fragment = when (mode) {
                CalendarViewMode.MONTH -> MonthFragment()
                // 周视图和日视图逻辑相似，复用同一个 WeekDayFragment，通过参数区分
                CalendarViewMode.WEEK -> WeekDayFragment.newInstance(isWeekView = true)
                CalendarViewMode.DAY -> WeekDayFragment.newInstance(isWeekView = false)
            }

            // Fragment 事务操作：替换 fragmentContainer 里的内容
            supportFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .commit()

            // 模式变了，标题文字也要立即刷新（比如从“12月”变成“12月28日”）
            updateTitleText()
        }

        // 2. 监听“选中日期”变化 -> 更新标题栏文字
        sharedViewModel.selectedDate.observe(this) {
            updateTitleText()
        }
    }

    /**
     * 更新顶部标题栏的文字
     * 根据当前的模式（月/周/日）和选中的日期，显示不同的格式。
     */
    private fun updateTitleText() {
        // 如果数据还没准备好（可能为 null），直接返回，避免空指针崩溃
        val date = sharedViewModel.selectedDate.value ?: return
        val mode = sharedViewModel.viewMode.value ?: return

        val text = when (mode) {
            // 月模式：显示 "2025年 12月"
            CalendarViewMode.MONTH -> date.format(DateTimeFormatter.ofPattern("yyyy年 M月"))
            // 日模式：显示 "2025年 12月 28日"
            CalendarViewMode.DAY -> date.format(DateTimeFormatter.ofPattern("yyyy年 M月 d日"))
            // 周模式：显示 "12月22日 - 12月28日"
            CalendarViewMode.WEEK -> {
                // 算法：计算出本周的“周一”和“周日”分别是几号
                // date.dayOfWeek.value 返回 1(周一) ~ 7(周日)
                // 比如今天是周三(3)，我们要减去 2 天才能回到周一
                val monday = date.minusDays(date.dayOfWeek.value.toLong() - 1)
                val sunday = monday.plusDays(6)
                "${monday.format(DateTimeFormatter.ofPattern("M月d日"))} - ${sunday.format(DateTimeFormatter.ofPattern("M月d日"))}"
            }
        }
        tvDateRange.text = text
    }
}