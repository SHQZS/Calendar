package com.example.calendar

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.time.LocalDate

/**
 * 月视图适配器：CalendarAdapter
 * 这个 Adapter 负责把一个月的所有日期（包括上个月结尾和下个月开头，共42天）
 * 渲染到 RecyclerView 的网格中。
 */
// 构造函数传入一个 lambda 表达式 onItemClick，这样点击事件的处理逻辑可以交给外部（Fragment）去写，解耦！
class CalendarAdapter(
    private val onItemClick: (LocalDate) -> Unit
) : RecyclerView.Adapter<CalendarAdapter.CalendarViewHolder>() {

    // 数据源：存储要显示的日期列表
    private var days = emptyList<LocalDate>()

    // 获取今天的日期，用于判断是否高亮显示“今天”
    private val today = LocalDate.now()

    /**
     * 更新数据的方法
     * 当我们在 Fragment 里切换月份时，调用这个方法把新的 42 天传进来
     */
    fun submitList(newDays: List<LocalDate>) {
        days = newDays
        // 通知 RecyclerView 数据变了，重新刷新界面
        // 虽然有更高级的 DiffUtil，但在日历这种固定数量的场景下，notifyDataSetChanged 也够用了
        notifyDataSetChanged()
    }

    /**
     * 创建 ViewHolder
     * 这里有一个关键点：我们需要动态计算每个格子的高度
     */
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CalendarViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        // 加载 item_calendar_cell 布局
        val view = inflater.inflate(R.layout.item_calendar_cell, parent, false)

        // 【UI 调整关键点】
        // 为了让日历铺满屏幕（或者看起来像个正方形网格），我们需要动态修改 Item 的高度。
        // 因为月视图通常有 6 行，所以高度设为父容器高度的 1/6。
        val layoutParams = view.layoutParams
        layoutParams.height = (parent.height / 6)
        view.layoutParams = layoutParams

        return CalendarViewHolder(view)
    }

    // 绑定数据：把指定位置的日期数据，填入 ViewHolder
    override fun onBindViewHolder(holder: CalendarViewHolder, position: Int) {
        holder.bind(days[position])
    }

    // 告诉 RecyclerView 一共有多少个格子（通常是 42 个）
    override fun getItemCount(): Int = days.size

    /**
     * ViewHolder 内部类
     * 作用：持有 View 的引用，避免每次滚动都重复调用 findViewById，提高列表滑动的流畅度。
     */
    inner class CalendarViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        private val dayOfMonthText: TextView = itemView.findViewById(R.id.tvDayOfMonth)

        fun bind(date: LocalDate) {
            // 设置显示的数字（几号）
            dayOfMonthText.text = date.dayOfMonth.toString()

            // 【逻辑判断】根据日期的不同状态，显示不同的颜色
            // 我们取第15个日期（大概是月中）作为当前月的基准，判断当前格子是否属于“本月”
            if (date.monthValue != days[15].monthValue) {
                // 1. 如果不是本月的日期（是上个月或下个月的），显示灰色，表示不可用/次要
                dayOfMonthText.setTextColor(Color.GRAY)
            } else {
                // 2. 如果是本月日期
                if (date == today) {
                    // 2.1 如果是今天，变成蓝色粗体，醒目一点
                    dayOfMonthText.setTextColor(Color.BLUE)
                    dayOfMonthText.typeface = android.graphics.Typeface.DEFAULT_BOLD
                } else {
                    // 2.2 普通日期，黑色默认字体
                    dayOfMonthText.setTextColor(Color.BLACK)
                    dayOfMonthText.typeface = android.graphics.Typeface.DEFAULT
                }
            }

            // 设置点击事件，回调给外部
            itemView.setOnClickListener {
                onItemClick(date)
            }
        }
    }
}