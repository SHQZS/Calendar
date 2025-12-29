package com.example.calendar

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * 数据访问对象 (DAO)：EventDao
 * 作用：这是 Room 数据库中最关键的部分，用来定义我们能对数据库做什么操作。
 *
 * 【知识点：DAO】
 * 我们不需要自己写复杂的 JDBC 或者 SQLiteOpenHelper 代码，
 * 只需要定义这样一个接口，Room 会在编译时自动帮我们生成对应的 SQL 实现代码。
 * 它是 App 和 Database 之间的“桥梁”。
 */
@Dao
interface EventDao {

    /**
     * 【增】插入一条新日程
     * @return Long: 返回新插入数据的行号 (ID)，这在设置闹钟时非常重要
     * suspend 关键字：表示这是一个耗时操作，必须在协程中运行，防止卡死主线程 (UI线程)
     */
    @Insert
    suspend fun insertEvent(event: CalendarEvent): Long

    /**
     * 【改】更新已有的日程
     * Room 会根据传入对象的 ID 自动找到数据库里对应的行进行修改
     */
    @Update
    suspend fun updateEvent(event: CalendarEvent)

    /**
     * 【删】删除日程
     */
    @Delete
    suspend fun deleteEvent(event: CalendarEvent)

    /**
     * 【查】获取所有日程
     * ORDER BY startTime ASC: 按照开始时间从早到晚排序
     * * 【核心知识点：Flow】
     * 返回 Flow<List<...>> 是 Kotlin 的“流式数据”。
     * 它的神奇之处在于：它是一个“活”的链接。
     * 只要数据库里的数据发生了变化（比如我们新建了一个日程），
     * Flow 会自动监测到并发出最新的列表，Activity 里的观察者就能立马刷新界面。
     * 这样我们就不需要手动写“刷新”逻辑了。
     */
    @Query("SELECT * FROM events ORDER BY startTime ASC")
    fun getAllEvents(): Flow<List<CalendarEvent>>

    /**
     * 【查】查询某一天（或某段时间）的日程
     * :start 和 :end 是参数占位符，Room 会自动把方法参数填进去，防止 SQL 注入
     * * 场景：用户点击了日历上的“12月25日”，我们需要只查这一天的日程显示在列表里。
     */
    @Query("SELECT * FROM events WHERE startTime >= :start AND startTime <= :end ORDER BY startTime ASC")
    fun getEventsBetween(start: Long, end: Long): Flow<List<CalendarEvent>>

    /**
     * 【查】根据 ID 获取单个日程详情
     * LIMIT 1: 只需要找一条，找到就停，提高效率
     * * 场景：用户在列表里点击某条日程，跳转到编辑页面时，需要回显它的详细信息。
     */
    @Query("SELECT * FROM events WHERE id = :id LIMIT 1")
    suspend fun getEventById(id: Long): CalendarEvent?
}