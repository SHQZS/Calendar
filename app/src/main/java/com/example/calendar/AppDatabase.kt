package com.example.calendar

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

/**
 * 数据库核心类：AppDatabase
 * 这里是 Room 数据库的入口，负责管理数据库连接和所有的表（Entity）。
 * 继承自 RoomDatabase，必须是抽象类。
 */
// 1. entities: 告诉数据库我们有哪些表（这里目前只有 CalendarEvent 一张表）
// 2. version: 数据库版本号。如果我们修改了表结构（比如加了字段），需要升级版本号。
// 3. exportSchema:是否导出数据库架构文件，作业里一般不需要，设为 false。
@Database(entities = [CalendarEvent::class], version = 2, exportSchema = false)
// 注册类型转换器：因为 SQLite 原生不认识 LocalDateTime，需要 Converters 帮忙转成 Long 才能存
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    // 提供给外部获取 EventDao 的接口，Room 会自动帮我们生成具体实现代码
    abstract fun eventDao(): EventDao

    // companion object 相当于 Java 中的 static 静态块
    companion object {
        // @Volatile 保证 INSTANCE 变量在多线程环境下的可见性
        // 也就是说，一旦一个线程创建了数据库实例，其他线程立马就能看到，不会拿到空的
        @Volatile
        private var INSTANCE: AppDatabase? = null

        /**
         * 获取数据库实例（单例模式）
         * 为什么用单例？
         * 因为创建数据库连接非常消耗资源（耗时、耗内存）。
         * 我们希望整个 App 运行期间，只创建一个数据库实例复用，而不是每次读写都新建。
         */
        fun getDatabase(context: Context): AppDatabase {
            // 如果 INSTANCE 不为空，直接返回（第一次之后的调用）
            // ?: 表示如果为空，则执行后面的 synchronized 代码块（第一次调用）
            return INSTANCE ?: synchronized(this) {
                // 双重检查锁：再次检查是否为空，防止多个线程同时冲进来创建了多个实例
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "calendar_database" // 手机里实际生成的数据库文件名
                )
                    // 【重要】开发阶段专用配置：
                    // 如果我们修改了表结构（比如加了列）但没有写迁移规则 (Migration)，
                    // 也就是 version 升级了，Room 默认会报错崩溃。
                    // 加上这个 fallbackToDestructiveMigration()，Room 就会暴力删除旧表，重建新表。
                    // 缺点是旧数据会丢失，但在做作业/开发调试阶段非常方便。
                    .fallbackToDestructiveMigration()
                    .build()

                INSTANCE = instance
                instance
            }
        }
    }
}