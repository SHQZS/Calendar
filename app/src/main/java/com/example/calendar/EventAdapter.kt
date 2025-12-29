package com.example.calendar

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import java.time.format.DateTimeFormatter

/**
 * 日程列表适配器：EventAdapter
 * 负责将数据库中的 CalendarEvent 数据，逐条填充到 item_event.xml 布局中。
 */
// 继承 ListAdapter 而不是普通的 RecyclerView.Adapter
// 优势：ListAdapter 配合 DiffUtil 可以自动计算出新旧数据的差异，
// 当数据变化时，它只会刷新变化的那几行，而不是整个列表闪烁刷新，性能更好，动画更丝滑。
class EventAdapter(
    private val onEventClick: (CalendarEvent) -> Unit
) : ListAdapter<CalendarEvent, EventAdapter.EventViewHolder>(EventComparator()) {

    // 创建 ViewHolder：加载布局文件
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): EventViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        val view = inflater.inflate(R.layout.item_event, parent, false)
        return EventViewHolder(view)
    }

    // 绑定数据：将指定位置的数据填入 ViewHolder
    override fun onBindViewHolder(holder: EventViewHolder, position: Int) {
        val currentEvent = getItem(position)
        holder.bind(currentEvent)
    }

    /**
     * ViewHolder：持有 UI 控件的引用
     */
    inner class EventViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        // 使用 findViewById 找到布局里的控件
        private val tvTitle: TextView = itemView.findViewById(R.id.tvTitle)
        private val tvDescription: TextView = itemView.findViewById(R.id.tvDescription)
        private val tvTime: TextView = itemView.findViewById(R.id.tvTime)

        fun bind(event: CalendarEvent) {
            tvTitle.text = event.title

            // 描述可能是空的，如果是 null 就不显示或者显示空字符串
            tvDescription.text = event.description ?: ""

            // 【时间格式化】
            // 将数据库里的 LocalDateTime 对象 (如 2025-12-28T10:00)
            // 格式化成易读的 "10:00" 字符串
            val formatter = DateTimeFormatter.ofPattern("HH:mm")
            val startStr = event.startTime.format(formatter)
            val endStr = event.endTime.format(formatter)

            // 拼接成 "10:00 - 11:00" 的格式
            tvTime.text = "$startStr - $endStr"

            // 设置卡片点击事件：调用外部传入的回调函数，把当前被点击的 event 传出去
            itemView.setOnClickListener {
                onEventClick(event)
            }
        }
    }

    /**
     * 数据差异对比工具：DiffUtil
     * 它可以帮我们判断两个列表中的数据是否一样，从而决定是否需要刷新 UI。
     */
    class EventComparator : DiffUtil.ItemCallback<CalendarEvent>() {
        // 1. 判断是不是同一个东西（通常比对 ID）
        override fun areItemsTheSame(oldItem: CalendarEvent, newItem: CalendarEvent): Boolean {
            return oldItem.id == newItem.id
        }

        // 2. 判断内容是不是完全一样（如果 ID 一样但标题变了，这里会返回 false，提示更新界面）
        override fun areContentsTheSame(oldItem: CalendarEvent, newItem: CalendarEvent): Boolean {
            return oldItem == newItem
        }
    }
}