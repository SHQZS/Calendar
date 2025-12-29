package com.example.calendar

import java.time.LocalDate
import java.time.YearMonth

/**
 * 日历工具类：CalendarUtils
 * 这是一个单例对象 (object)，专门用来存放日期计算的逻辑，供 Adapter 调用。
 * 核心功能：计算出一个“月视图”里到底应该显示哪 42 天。
 */
object CalendarUtils {

    /**
     * 生成月视图的日期数据
     * @param date 当前选中的日期（比如 2025-12-28）
     * @return 返回一个包含 42 个 LocalDate 的列表
     *
     * 【思考：为什么是 42 个？】
     * 标准的月视图网格通常是 6 行 * 7 列。
     * 哪怕一个月只有 28 天，或者有 31 天且从周六开始，为了保证布局不塌陷、
     * 且能容纳所有情况（最坏情况需要跨越 6 个星期），我们固定生成 42 个格子。
     * 这个列表会包含：上个月底的几天 + 本月的所有天 + 下个月初的几天。
     */
    fun daysInMonthArray(date: LocalDate): List<LocalDate> {
        val daysInMonthArray = ArrayList<LocalDate>()

        // 获取本月的第一天 (例如 12月1日)
        val firstOfMonth = date.withDayOfMonth(1)

        // 算出 1 号是星期几
        // getValue() 返回 1 (周一) 到 7 (周日)
        val dayOfWeek = firstOfMonth.dayOfWeek.value

        // 【算法核心 1：计算前导偏移量】
        // 我们需要在 1 号前面补几个上个月的日期？
        // 假设我们的日历是从“周日”开始作为第一列的。
        // 如果 1 号是周日 (value=7)，前面补 0 个，1号直接放在第一个格子里。
        // 如果 1 号是周一 (value=1)，前面补 1 个 (即上周日)。
        val daysToPrepend = if (dayOfWeek == 7) 0 else dayOfWeek

        // 【算法核心 2：填充 42 个格子】
        for (i in 0 until 42) {
            // i 是格子的索引 (0 到 41)
            // 计算当前格子相对于“本月1号”的偏移天数
            // 比如 i=0, daysToPrepend=1 -> offset = -1
            val offset = i - daysToPrepend

            // 使用 plusDays 加负数，会自动变成上个月的日期；加正数就是下个月的。
            // 比如: 12月1日.plusDays(-1) -> 11月30日
            // 这样我们就不用自己写复杂的 if-else 去判断大小月或闰年了，API 全帮我们做了。
            daysInMonthArray.add(firstOfMonth.plusDays(offset.toLong()))
        }

        return daysInMonthArray
    }
}