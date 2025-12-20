package com.rednote.ui.main.message

import androidx.lifecycle.ViewModel
import com.rednote.data.model.message.ConversationVO
import com.rednote.ui.base.BaseViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class MessageViewModel : BaseViewModel() {

    private val _conversationList = MutableStateFlow<List<ConversationVO>>(emptyList())
    val conversationList = _conversationList.asStateFlow()

    init {
        loadMockData()
    }

    private fun loadMockData() {
        val mockList = listOf(
            ConversationVO("1", 1001, "Note 官方账号", "", "欢迎来到 RedNote！点击查看新手指南...", "昨天", 1),
            ConversationVO("2", 1002, "一只开心", "https://sns-avatar-qc.xhscdn.com/avatar/64639e803d520e79391054ee.jpg", "谢谢你的喜欢！", "10:30", 0),
            ConversationVO("3", 1003, "Traveler", "", "那边的天气怎么样？", "星期一", 2),
            ConversationVO("4", 1004, "Design Daily", "", "上次的项目文件发你了，查收一下。", "星期日", 0),
            ConversationVO("5", 1005, "美食探店", "", "那家火锅店只有晚上排队吗？", "09-20", 0)
        )
        _conversationList.value = mockList
    }
}
