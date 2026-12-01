package com.example.kotlin_kirby_hw2

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.StaggeredGridLayoutManager
import coil.load
import com.example.kotlin_kirby_hw2.R
import com.example.kotlin_kirby_hw2.Picture_Information
import com.example.kotlin_kirby_hw2.databinding.ItemFeedFooterBinding
import com.example.kotlin_kirby_hw2.databinding.ItemPictureBinding

// Элемент списка: либо картинка, либо плашка внизу.
sealed interface FeedItem {
    data class Picture(val info: Picture_Information, val number: Int) : FeedItem
    data class Footer(val kind: FooterKind) : FeedItem
}

class F_adapter(
    private val onPictureClick: (Int) -> Unit,
    private val onRetryClick: () -> Unit,
) : ListAdapter<FeedItem, RecyclerView.ViewHolder>(FeedItemDiff) {

    init {
        // После поворота экрана ждём, пока список заполнится, и только потом возвращаем прокрутку.
        stateRestorationPolicy = StateRestorationPolicy.PREVENT_WHEN_EMPTY
    }

    override fun getItemViewType(position: Int): Int = when (getItem(position)) {
        is FeedItem.Picture -> VIEW_TYPE_PICTURE
        is FeedItem.Footer -> VIEW_TYPE_FOOTER
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == VIEW_TYPE_PICTURE) {
            PictureHolder(ItemPictureBinding.inflate(inflater, parent, false))
        } else {
            FooterHolder(ItemFeedFooterBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = getItem(position)) {
            is FeedItem.Picture -> (holder as PictureHolder).bind(item)
            is FeedItem.Footer -> (holder as FooterHolder).bind(item)
        }
    }

    inner class PictureHolder(private val binding: ItemPictureBinding) :
        RecyclerView.ViewHolder(binding.root) {

        init {
            binding.root.setOnClickListener {
                val position = bindingAdapterPosition
                if (position == RecyclerView.NO_POSITION) return@setOnClickListener
                val item = getItem(position)
                if (item is FeedItem.Picture) onPictureClick(item.number)
            }
        }

        fun bind(item: FeedItem.Picture) {
            val imageView = binding.pictureImage

            // Высота карточки считается из пропорций картинки (как в Pinterest).
            val layoutParams = imageView.layoutParams as ConstraintLayout.LayoutParams
            layoutParams.dimensionRatio = "H,${item.info.width}:${item.info.height}"
            imageView.layoutParams = layoutParams

            val requestWidth = imageView.resources.getDimensionPixelSize(R.dimen.request_image_width)
            imageView.load(item.info.imageUrl(requestWidth)) {
                crossfade(true)
            }
        }
    }

    inner class FooterHolder(private val binding: ItemFeedFooterBinding) :
        RecyclerView.ViewHolder(binding.root) {

        init {
            // Плашка занимает всю ширину, а не одну колонку.
            val layoutParams = binding.root.layoutParams as StaggeredGridLayoutManager.LayoutParams
            layoutParams.isFullSpan = true
            binding.footerRetryButton.setOnClickListener { onRetryClick() }
        }

        fun bind(item: FeedItem.Footer) {
            binding.footerProgress.isVisible = item.kind == FooterKind.LOADING
            binding.footerError.isVisible = item.kind == FooterKind.FAILED
        }
    }

    private companion object {
        const val VIEW_TYPE_PICTURE = 0
        const val VIEW_TYPE_FOOTER = 1
    }
}

// Подсказывает адаптеру, что именно поменялось, чтобы не перерисовывать весь список.
private object FeedItemDiff : DiffUtil.ItemCallback<FeedItem>() {

    override fun areItemsTheSame(oldItem: FeedItem, newItem: FeedItem): Boolean = when {
        oldItem is FeedItem.Picture && newItem is FeedItem.Picture -> oldItem.info.id == newItem.info.id
        oldItem is FeedItem.Footer && newItem is FeedItem.Footer -> true
        else -> false
    }

    override fun areContentsTheSame(oldItem: FeedItem, newItem: FeedItem): Boolean =
        oldItem == newItem
}