package com.rednote.ui.main.mine

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.StaggeredGridLayoutManager
import com.rednote.data.model.post.PostInfo
import com.rednote.databinding.FragmentContentBinding
import com.rednote.ui.base.BaseFragment
import com.rednote.ui.detail.PostDetailActivity
import com.rednote.ui.main.home.FeedAdapter
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * 个人主页下的帖子列表 Fragment
 * 根据传入的 type 不同，分别展示：我的笔记、我的收藏、我点赞的
 */ // 修复了之前的编译错误，并增加了中文注释
class ProfilePostListFragment : BaseFragment<FragmentContentBinding, ProfilePostListViewModel>() {

    companion object {
        private const val ARG_TYPE = "type"

        // 静态工厂方法，传入列表类型
        fun newInstance(type: Int): ProfilePostListFragment {
            val fragment = ProfilePostListFragment()
            val bundle = Bundle()
            bundle.putInt(ARG_TYPE, type)
            fragment.arguments = bundle
            return fragment
        }
    }

    // 初始化 ViewModel，使用自定义 Factory 传入 type
    override val viewModel: ProfilePostListViewModel by viewModels {
        ProfileViewModelFactory(arguments?.getInt(ARG_TYPE) ?: ProfilePostListViewModel.TYPE_MY_POSTS)
    }

    private lateinit var feedAdapter: FeedAdapter

    // 详情页返回结果处理 (用于同步点赞状态)
    private val detailLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode != Activity.RESULT_OK) return@registerForActivityResult
        val data = result.data ?: return@registerForActivityResult
        
        val postId = data.getLongExtra("POST_ID", -1L)
        if (postId == -1L) return@registerForActivityResult
        
        val likeCount = data.getIntExtra("POST_LIKE_COUNT", -1)
        if (likeCount < 0) return@registerForActivityResult
        
        val isLiked = data.getBooleanExtra("POST_IS_LIKED", false)
        viewModel.syncLikeFromDetail(postId, isLiked, likeCount)
    }

    // 复用 IntArray 避免 GC
    private val lastPositions = IntArray(2)

    override fun getViewBinding(inflater: LayoutInflater, container: ViewGroup?): FragmentContentBinding {
        return FragmentContentBinding.inflate(inflater, container, false)
    }

    override fun initViews() {
        // 1. 初始化 RecyclerView 布局管理器 (瀑布流)
        val layoutManager = StaggeredGridLayoutManager(2, RecyclerView.VERTICAL).apply {
            gapStrategy = StaggeredGridLayoutManager.GAP_HANDLING_NONE
            isItemPrefetchEnabled = false
        }

        binding.rvFeed.apply {
            this.layoutManager = layoutManager
            setHasFixedSize(true)
            setItemViewCacheSize(12)
            recycledViewPool.setMaxRecycledViews(0, 20)
            itemAnimator = null
        }

        // 2. 初始化 Adapter
        feedAdapter = FeedAdapter()
        
        // 点击跳转详情页
        feedAdapter.onItemClick = { postId, _ ->
            val item = feedAdapter.currentList.find { it.id == postId }
            if (item != null) {
                val intent = Intent(requireContext(), PostDetailActivity::class.java)
                intent.putExtra("POST_ID", postId)
                
                // 传递预加载数据
                intent.putExtra("POST_TITLE", item.title)
                intent.putExtra("POST_IMAGE", item.localImageUri ?: item.imageUrl)
                if (item.content != null) intent.putExtra("POST_CONTENT", item.content)
                intent.putExtra("POST_WIDTH", item.width)
                intent.putExtra("POST_HEIGHT", item.height)
                intent.putExtra("POST_AUTHOR", item.author)
                intent.putExtra("POST_AVATAR", item.avatarUrl)
                intent.putExtra("POST_LIKES", item.likeCount)
                intent.putExtra("POST_IS_LIKED", item.isLiked)

                // 判断是否为本地生成的帖子 (ID 为负数或状态非 NORMAL)
                val isLocal = item.id < 0 || item.status != PostInfo.STATUS_NORMAL
                intent.putExtra("IS_LOCAL_POST", isLocal)
                
                detailLauncher.launch(intent)
            }
        }
        
        // 列表中的点赞事件暂未在此实现，如需支持可在 ViewModel 中增加 toggleLike 方法并在此回调
        // feedAdapter.onLikeClick = { ... } 

        binding.rvFeed.adapter = feedAdapter

        // 3. 滚动监听 (实现加载更多)
        binding.rvFeed.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                super.onScrollStateChanged(recyclerView, newState)
                // 滑动停止时检查加载更多
                if (newState == RecyclerView.SCROLL_STATE_IDLE) {
                    checkLoadMore(recyclerView)
                }
            }

            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                // 正在加载或向下滑动时不处理
                if (dy <= 0 || viewModel.isLoadingMore.value) return
                checkLoadMore(recyclerView)
            }

            private fun checkLoadMore(recyclerView: RecyclerView) {
                val lm = recyclerView.layoutManager as StaggeredGridLayoutManager
                if (lm.itemCount < 4) return
                
                lm.findLastVisibleItemPositions(lastPositions)
                val lastPos = lastPositions.maxOrNull() ?: 0

                // 剩余 4 个 Item 时触发预加载
                if (lastPos >= lm.itemCount - 4) {
                    binding.rvFeed.post {
                         viewModel.loadData(isRefresh = false, size = 10)
                    }
                }
            }
        })

        // 4. 下拉刷新
        binding.swipeRefresh.setOnRefreshListener {
            viewModel.loadData(isRefresh = true, size = 10)
        }
        binding.swipeRefresh.setColorSchemeResources(android.R.color.holo_red_light)

        // 5. 错误点击重试
        binding.llErrorView.setOnClickListener {
            viewModel.loadData(isRefresh = true, size = 10)
        }
    }

    override fun initObservers() {
        // 监听列表数据变化
        lifecycleScope.launch {
            viewModel.feedList.collectLatest { list ->
                // FeedAdapter.submitList 需要两个参数：列表和是否正在加载(用于 Footer)
                val isLoadingMore = viewModel.isLoadingMore.value
                val hasMore = viewModel.hasMore.value
                feedAdapter.submitList(list, isLoadingMore, hasMore)
                
                // 处理空状态显示 (列表为空 且 没有在全局刷新)
                if (list.isEmpty() && !viewModel.isLoadingFlow.value) {
                     binding.llEmptyView.visibility = View.VISIBLE
                } else {
                     binding.llEmptyView.visibility = View.GONE
                }
            }
        }
        
        // 监听下拉刷新状态
        lifecycleScope.launch {
            viewModel.isLoadingFlow.collectLatest { isLoading ->
                binding.swipeRefresh.isRefreshing = isLoading
            }
        }

        // 监听加载更多状态 (更新 Footer)
        lifecycleScope.launch {
            viewModel.isLoadingMore.collectLatest { isLoadingMore ->
                  // 重新提交列表以更新 Footer 状态
                  feedAdapter.submitList(viewModel.feedList.value, isLoadingMore, viewModel.hasMore.value)
            }
        }
    }

    override fun initData() {
        // 首次进入加载数据
        viewModel.loadData(isRefresh = true, size = 10)
    }
}
