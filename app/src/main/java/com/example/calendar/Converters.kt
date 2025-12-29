package com.example.calendar

import androidx.room.TypeConverter
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * 数据库类型转换器：Converters
 * * 【为什么要写这个类？】
 * Room 数据库底层是 SQLite，它只认识基本类型（如整数、字符串、浮点数），
 * 不认识 Java 8 的高级时间类型 LocalDateTime。
 * * 所以我们需要写两个方法：
 * 1. 把 LocalDateTime 转成 Long (毫秒时间戳)，存进数据库。
 * 2. 把数据库里的 Long 读出来，转回 LocalDateTime 给 App 使用。
 */
class Converters {

    /**
     * 读数据：将数据库里的 Long (时间戳) 转回 LocalDateTime 对象
     * @param value 从数据库读出的毫秒数
     */
    @TypeConverter
    fun fromTimestamp(value: Long?): LocalDateTime? {
        // value?.let 意思是：如果 value 不为空，就执行后面的代码
        return value?.let {
            // Instant.ofEpochMilli(it): 把毫秒变成“时刻”
            // atZone(...): 把“时刻”结合当前手机的时区，变成“本地时间”
            LocalDateTime.ofInstant(Instant.ofEpochMilli(it), ZoneId.systemDefault())
        }
    }

    /**
     * 存数据：将 LocalDateTime 对象转成 Long (时间戳)
     * @param date App 里的时间对象
     */
    @TypeConverter
    fun dateToTimestamp(date: LocalDateTime?): Long? {
        // 先把本地时间转成 Instant (时刻)，再提取出毫秒数 (EpochMilli)
        return date?.atZone(ZoneId.systemDefault())?.toInstant()?.toEpochMilli()
    }
}