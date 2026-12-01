package com.example.kotlin_kirby_hw2

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class FeedViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = Picture_rep(application)

    private val loadedPictures = mutableListOf<Picture_Information>()
    private val removedPictures = ArrayDeque<Picture_Information>()

    private var nextPage = 1
    private var isLastPage = false
    private var isRequestRunning = false
    private var lastRequestFailed = false

    private val _state = MutableStateFlow<FeedState>(FeedState.Loading)
    val state: StateFlow<FeedState> = _state.asStateFlow()

    init {
        requestNextPage()
    }

    fun onScrolledToEnd() {
        if (!lastRequestFailed) requestNextPage()
    }

    fun onRetryClicked() {
        requestNextPage()
    }

    fun onPictureLongClicked(pictureId: String) {
        val index = loadedPictures.indexOfFirst { it.id == pictureId }
        if (index == -1) return
        removedPictures.addLast(loadedPictures.removeAt(index))
        publishState()
    }

    fun onRestoreClicked() {
        val restored = removedPictures.removeLastOrNull() ?: return
        loadedPictures.add(restored)
        publishState()
    }

    private fun requestNextPage() {
        if (isRequestRunning || isLastPage) return

        isRequestRunning = true
        lastRequestFailed = false
        publishState()

        viewModelScope.launch {
            try {
                val received = repository.loadPage(nextPage, PAGE_SIZE)
                if (received.isEmpty() && !hasData()) {
                    lastRequestFailed = true
                } else {
                    loadedPictures.addAll(received)
                    nextPage++
                    isLastPage = received.size < PAGE_SIZE
                    repository.saveCache(loadedPictures + removedPictures)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastRequestFailed = true
                useCacheIfListIsEmpty()
            } finally {
                isRequestRunning = false
                publishState()
            }
        }
    }

    private fun useCacheIfListIsEmpty() {
        if (hasData()) return
        val cached = repository.readCache()
        if (cached.isNotEmpty()) {
            loadedPictures.addAll(cached)
            nextPage = cached.size / PAGE_SIZE + 1
            lastRequestFailed = false
        }
    }

    private fun hasData(): Boolean = loadedPictures.isNotEmpty() || removedPictures.isNotEmpty()

    private fun publishState() {
        _state.value = when {
            !hasData() && lastRequestFailed -> FeedState.Failed
            !hasData() -> FeedState.Loading
            else -> FeedState.Content(
                pictures = loadedPictures.toList(),
                footer = currentFooter(),
                canRestore = removedPictures.isNotEmpty(),
            )
        }
    }

    private fun currentFooter(): FooterKind = when {
        isRequestRunning -> FooterKind.LOADING
        lastRequestFailed -> FooterKind.FAILED
        else -> FooterKind.NONE
    }

    private companion object {
        const val PAGE_SIZE = 20
    }
}