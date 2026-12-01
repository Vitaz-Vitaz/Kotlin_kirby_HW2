package com.example.kotlin_kirby_hw2

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.kotlin_kirby_hw2.Picture_Information
import com.example.kotlin_kirby_hw2.Picture_rep
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// Живёт, пока жив экран, и переживает поворот: загруженные картинки не пропадают.
class FeedViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = Picture_rep(application)

    private val loadedPictures = mutableListOf<Picture_Information>()
    private var nextPage = 1
    private var isLastPage = false
    private var isRequestRunning = false
    private var lastRequestFailed = false

    private val _state = MutableStateFlow<FeedState>(FeedState.Loading)
    val state: StateFlow<FeedState> = _state.asStateFlow()

    init {
        requestNextPage()
    }

    // Пользователь долистал до конца. После ошибки сами не повторяем.
    fun onScrolledToEnd() {
        if (!lastRequestFailed) requestNextPage()
    }

    // Пользователь нажал «Повторить».
    fun onRetryClicked() {
        requestNextPage()
    }

    private fun requestNextPage() {
        if (isRequestRunning || isLastPage) return

        isRequestRunning = true
        lastRequestFailed = false
        publishState()

        viewModelScope.launch {
            try {
                val received = repository.loadPage(nextPage, PAGE_SIZE)
                if (received.isEmpty() && loadedPictures.isEmpty()) {
                    // Сервер ответил, но ничего не прислал - для пользователя это тоже ошибка.
                    lastRequestFailed = true
                } else {
                    loadedPictures.addAll(received)
                    nextPage++
                    isLastPage = received.size < PAGE_SIZE
                    repository.saveCache(loadedPictures.toList())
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

    // Интернета нет, а на экране пусто: берём то, что сохранили раньше.
    private fun useCacheIfListIsEmpty() {
        if (loadedPictures.isNotEmpty()) return
        val cached = repository.readCache()
        if (cached.isNotEmpty()) {
            loadedPictures.addAll(cached)
            nextPage = cached.size / PAGE_SIZE + 1
            lastRequestFailed = false
        }
    }

    private fun publishState() {
        _state.value = when {
            loadedPictures.isEmpty() && lastRequestFailed -> FeedState.Failed
            loadedPictures.isEmpty() -> FeedState.Loading
            else -> FeedState.Content(loadedPictures.toList(), currentFooter())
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