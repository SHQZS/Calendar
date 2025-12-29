package com.example.calendar.ui

/**
 * 视图模式枚举：CalendarViewMode
 * 作用：定义日历当前处于哪种显示模式。
 *
 * 【设计思路】
 * 我们使用枚举 (Enum) 来管理状态，而不是用 0, 1, 2 这种魔法数字 (Magic Number)。
 * 这样做的好处是代码可读性强，而且类型安全，防止传错参数。
 */
enum class CalendarViewMode {
    /** 月视图模式 (6x7 网格) */
    MONTH,

    /** 周视图模式 (显示一周 7 天的时间轴) */
    WEEK,

    /** 日视图模式 (显示一天 24 小时的时间轴) */
    DAY
}