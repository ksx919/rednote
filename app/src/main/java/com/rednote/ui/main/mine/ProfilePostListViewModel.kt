package com.rednote.ui.main.mine

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.rednote.data.api.RetrofitClient
import com.rednote.data.model.post.PendingPost
import com.rednote.data.model.post.PostInfo
import com.rednote.ui.base.BaseViewModel
import com.rednote.utils.FeedUIConfig
import com.rednote.utils.ImageSizeUtils
import com.rednote.utils.PostUploadManager
import com.rednote.utils.TextMeasureUtils
import com.rednote.utils.UserManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ProfilePostListViewModel(
    private val listType: Int
) : BaseViewModel() {

    companion object {
        const val TYPE_MY_POSTS = 0
        const val TYPE_COLLECTED = 1
        const val TYPE_LIKED = 2
    }

    // 服务器返回的帖子列表
    private val _serverPosts = MutableStateFlow<List<PostInfo>>(emptyList())

    // 本地点赞状态缓存
    private val _localLikeUpdates = MutableStateFlow<Map<Long, Pair<Boolean, Int>>>(emptyMap())

    // 最终列表
    val feedList: StateFlow<List<PostInfo>> = if (listType == TYPE_MY_POSTS) {
        // "我的笔记" 需要合并待发布的帖子
        combine(
            PostUploadManager.pendingPosts,
            _serverPosts,
            _localLikeUpdates
        ) { pendingList, serverList, likeUpdates ->
            mergePosts(pendingList, serverList, likeUpdates)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    } else {
        // "收藏" 和 "点赞" 不需要显示待发布
        combine(
            _serverPosts,
            _localLikeUpdates
        ) { serverList, likeUpdates ->
            mergePosts(emptyList(), serverList, likeUpdates)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }

    private val _isLoadingMore = MutableStateFlow(false)
    val isLoadingMore: StateFlow<Boolean> = _isLoadingMore

    private val _isLoadingFlow = MutableStateFlow(false)
    val isLoadingFlow: StateFlow<Boolean> = _isLoadingFlow

    // 新增：是否有更多数据
    private val _hasMore = MutableStateFlow(true)
    val hasMore: StateFlow<Boolean> = _hasMore

    private var lastId: Long? = null // API change: lastId is Long for my posts APIs
    private var isFirstLoad = true

    fun loadData(isRefresh: Boolean = false, size: Int = 10) {
        if (!isRefresh && _isLoadingMore.value) return

        viewModelScope.launch {
            if (isRefresh) {
                _isLoadingFlow.value = true
                lastId = null // Reset cursor
                _hasMore.value = true // 重置状态
                // _isError.value = false // BaseViewModel handles toast, but we need error state for UI
            } else {
                if (!_hasMore.value) return@launch // 如果没有更多，直接返回
                _isLoadingMore.value = true
            }

            try {
                val response = when (listType) {
                    TYPE_MY_POSTS -> RetrofitClient.postApiService.getMyPosts(lastId, size)
                    TYPE_LIKED -> RetrofitClient.postApiService.getMyLikedPosts(lastId, size)
                    TYPE_COLLECTED -> RetrofitClient.postApiService.getMyCollectedPosts(lastId, size)
                    else -> throw IllegalArgumentException("Unknown list type")
                }

                if (response.code == 200 && response.data != null) {
                    val result = response.data
                    val newItems = result.list

                    val processedItems = withContext(Dispatchers.Default) {
                        newItems.map { preCalculateItem(it) }
                    }

                    if (isFirstLoad) isFirstLoad = false

                    if (isRefresh) {
                        _serverPosts.value = processedItems
                    } else {
                        _serverPosts.value += processedItems
                    }

                    // Parse nextCursor
                    // 如果 nextCursor 为空，说明没有更多数据了
                    if (result.nextCursor == null) {
                        lastId = null
                        _hasMore.value = false // 标记无更多
                    } else {
                        lastId = result.nextCursor.toLongOrNull()
                        _hasMore.value = true
                    }
                } else {
                    if (isRefresh) {
                        _serverPosts.value = emptyList() // 失败清空或者保持
                        _hasMore.value = false
                    } else {
                        showToast("加载失败")
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                if (isRefresh) {
                   // Handle error
                } else {
                    showToast("网络连接异常")
                }
                
            } finally {
                if (isRefresh) _isLoadingFlow.value = false else _isLoadingMore.value = false
            }
        }
    }

    // Reuse merge logic from ContentViewModel (simplified copy)
    private fun mergePosts(
        pendingList: List<PendingPost>,
        serverList: List<PostInfo>,
        likeUpdates: Map<Long, Pair<Boolean, Int>>
    ): List<PostInfo> {
        val currentUser = UserManager.getUser()
        val currentAuthor = currentUser?.nickname ?: "我"
        val currentAvatar = currentUser?.avatarUrl

        val localPosts = pendingList.map { pending ->
            val finalId = if (pending.serverId != null && pending.serverId!! > 0) {
                pending.serverId!!
            } else {
                -(pending.localId.hashCode().toLong())
            }
            val (isLiked, likeCount) = likeUpdates[finalId] ?: Pair(false, 0)

             val postInfo = PostInfo(
                id = finalId,
                title = pending.title,
                author = currentAuthor,
                avatarUrl = currentAvatar,
                likeCount = likeCount,
                isLiked = isLiked,
                imageUrl = null,
                width = 1080,
                height = 1440,
                content = pending.content,
                status = if(pending.status == PendingPost.STATUS_SUCCESS) PostInfo.STATUS_NORMAL else PostInfo.STATUS_UPLOADING,
                localImageUri = pending.imageUris.firstOrNull(),
                failMessage = pending.errorMessage,
                localId = pending.localId
            )
            preCalculateItem(postInfo)
        }
        
        // Filter duplicates if needed (omitted for brevity, usually distinct IDs)
        val successServerIds = pendingList
            .filter { it.status == PendingPost.STATUS_SUCCESS && it.serverId != null }
            .mapNotNull { it.serverId }
            .toSet()

        val filteredServerList = serverList.filter { it.id !in successServerIds }.map { item ->
            if (likeUpdates.containsKey(item.id)) {
                val (isLiked, likeCount) = likeUpdates[item.id]!!
                val updatedItem = item.copy(isLiked = isLiked, likeCount = likeCount)
                // Re-calculate like layout
                 updatedItem.titleLayout = item.titleLayout
                 updatedItem.titleHeight = item.titleHeight
                 updatedItem.authorLayout = item.authorLayout
                 updatedItem.likeLayout = TextMeasureUtils.preCalculateLike(likeCount.toString())
                 updatedItem.totalHeight = item.totalHeight
                 updatedItem
            } else {
                item
            }
        }
        return localPosts + filteredServerList
    }

    private fun preCalculateItem(item: PostInfo): PostInfo {
        val (layout, textHeight) = TextMeasureUtils.preCalculateTitle(
            item.title, FeedUIConfig.itemWidth, FeedUIConfig.titleTextSize
        )
        item.titleLayout = layout
        item.titleHeight = textHeight
        
        val validWidth = if (item.width > 0) item.width else 1080
        val validHeight = if (item.height > 0) item.height else 1440
        val (_, coverHeight) = ImageSizeUtils.calculateCoverSize(validWidth, validHeight)

        val contentWidth = FeedUIConfig.itemWidth - (FeedUIConfig.padding * 2)
        val maxAuthorWidth = contentWidth - FeedUIConfig.avatarSize - FeedUIConfig.padding * 2 - (50 * FeedUIConfig.density).toInt()
        item.authorLayout = TextMeasureUtils.preCalculateAuthor(item.author, maxAuthorWidth)
        item.likeLayout = TextMeasureUtils.preCalculateLike(item.likeCount.toString())
        item.totalHeight = coverHeight + textHeight + FeedUIConfig.staticContentHeight
        return item
    }

    fun syncLikeFromDetail(postId: Long, isLiked: Boolean, likeCount: Int) {
         val currentMap = _localLikeUpdates.value.toMutableMap()
        if (currentMap[postId]?.first == isLiked && currentMap[postId]?.second == likeCount) return
        currentMap[postId] = Pair(isLiked, likeCount)
        _localLikeUpdates.value = currentMap
    }
}

// Factory to create ViewModel with argument
class ProfileViewModelFactory(private val listType: Int) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ProfilePostListViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ProfilePostListViewModel(listType) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
