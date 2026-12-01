package com.example.kotlin_kirby_hw2

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.SimpleItemAnimator
import androidx.recyclerview.widget.StaggeredGridLayoutManager
import com.example.kotlin_kirby_hw2.databinding.FragmentFeedBinding
import kotlinx.coroutines.launch

class Feed_f : Fragment(R.layout.fragment_feed) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = FragmentFeedBinding.bind(view)
        val viewModel = ViewModelProvider(this)[FeedViewModel::class.java]

        var scrollToLastPicture = false

        val adapter = F_adapter(
            onPictureClick = { number -> showPictureNumber(number) },
            onRetryClick = { viewModel.onRetryClicked() },
            onPictureLongClick = { pictureId -> viewModel.onPictureLongClicked(pictureId) },
        )
        val gridManager = StaggeredGridLayoutManager(
            resources.getInteger(R.integer.feed_column_count),
            RecyclerView.VERTICAL,
        )
        binding.pictureList.layoutManager = gridManager
        binding.pictureList.adapter = adapter
        (binding.pictureList.itemAnimator as? SimpleItemAnimator)?.supportsChangeAnimations = false

        binding.errorRetryButton.setOnClickListener { viewModel.onRetryClicked() }
        binding.restoreButton.setOnClickListener {
            scrollToLastPicture = true
            viewModel.onRestoreClicked()
        }

        binding.pictureList.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                if (dy <= 0) return
                val lastVisible = gridManager.findLastVisibleItemPositions(null).maxOrNull() ?: return
                if (adapter.itemCount > 0 && lastVisible >= adapter.itemCount - PRELOAD_DISTANCE) {
                    viewModel.onScrolledToEnd()
                }
            }
        })

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { state ->
                    binding.centerProgress.isVisible = state is FeedState.Loading
                    binding.errorStub.isVisible = state is FeedState.Failed
                    binding.pictureList.isVisible = state is FeedState.Content
                    binding.restoreButton.isVisible = state is FeedState.Content
                    if (state is FeedState.Content) {
                        binding.restoreButton.isEnabled = state.canRestore
                        adapter.submitList(buildItems(state)) {
                            if (scrollToLastPicture) {
                                scrollToLastPicture = false
                                val lastPictureIndex = state.pictures.size - 1
                                if (lastPictureIndex >= 0) {
                                    binding.pictureList.scrollToPosition(lastPictureIndex)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun buildItems(content: FeedState.Content): List<FeedItem> {
        val items: List<FeedItem> = content.pictures.map { FeedItem.Picture(it) }
        return if (content.footer == FooterKind.NONE) items else items + FeedItem.Footer(content.footer)
    }

    private fun showPictureNumber(number: Int) {
        val message = getString(R.string.picture_number_toast, number)
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
    }

    private companion object {
        const val PRELOAD_DISTANCE = 4
    }
}