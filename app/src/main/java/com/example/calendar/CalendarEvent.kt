package com.example.calendar

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDateTime

/**
 * 数据库实体类：日程表 (events)
 * 这个类定义了数据库中一张表的结构，每一个对象代表一条具体的日程记录。
 */
@Entity(tableName = "events") // 定义表名为 "events"
data class CalendarEvent(

    // 主键 ID，设置 autoGenerate = true 让数据库自动生成唯一的 ID
    // 这样我们在新建日程时就不需要手动管理 ID 了
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    // 日程标题
    val title: String,

    // 日程描述（可以是空的，所以用 String?）
    val description: String?,

    // 日程地点（预留字段，暂时没用到，但也设置为可空）
    val location: String?,

    // 开始时间和结束时间
    // 这里使用 Java 8 的 LocalDateTime 类型，比传统的时间戳更好用。
    // 注意：数据库不直接支持这个类型，所以我们在 AppDatabase 里配置了 TypeConverters 来进行转换。
    val startTime: LocalDateTime,
    val endTime: LocalDateTime
)