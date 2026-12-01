package com.example.kotlin_kirby_hw2

import com.example.kotlin_kirby_hw2.Picture_Information

enum class FooterKind { NONE, LOADING, FAILED }

sealed interface FeedState {
    object Loading : FeedState
    object Failed : FeedState
    data class Content(
        val pictures: List<Picture_Information>,
        val footer: FooterKind,
        val canRestore: Boolean,
    ) : FeedState
}