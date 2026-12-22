package com.example.ophelia_phamrsolone.ui

import android.graphics.drawable.ColorDrawable
import android.widget.ImageView
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView
import com.bumptech.glide.Glide

@Composable
internal fun FoodPhoto(url: String?, name: String, modifier: Modifier) {
    if (url.isNullOrBlank()) return
    val placeholder = MaterialTheme.colorScheme.surfaceVariant.toArgb()
    AndroidView(modifier = modifier, factory = { context ->
        ImageView(context).apply { scaleType = ImageView.ScaleType.CENTER_CROP }
    }, onRelease = { Glide.with(it).clear(it) }, update = { view ->
        view.contentDescription = name
        Glide.with(view).load(url)
            .placeholder(ColorDrawable(placeholder))
            .error(ColorDrawable(placeholder))
            .centerCrop()
            .into(view)
    })
}
