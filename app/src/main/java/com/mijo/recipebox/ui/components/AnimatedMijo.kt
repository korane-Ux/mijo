package com.mijo.recipebox.ui.components

import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.Log
import android.widget.ImageView
import androidx.annotation.RawRes
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.viewinterop.AndroidView
import com.mijo.recipebox.R

@RawRes
private fun animationFor(mood: MijoMood): Int = when (mood) {
    MijoMood.HELLO, MijoMood.HERO -> R.raw.mijo_anim_hello
    MijoMood.LISTENING -> R.raw.mijo_anim_listening
    MijoMood.THINKING -> R.raw.mijo_anim_thinking
    MijoMood.HAPPY -> R.raw.mijo_anim_happy
}

/**
 * Mijo animated (transparent animated WebP made from the team's videos).
 * Android 9+ plays it with AnimatedImageDrawable; older phones get the still picture.
 */
@Composable
fun AnimatedMijo(mood: MijoMood, modifier: Modifier = Modifier, contentDescription: String? = "Mijo") {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && !LocalInspectionMode.current) {
        val res = animationFor(mood)
        AndroidView(
            factory = { context ->
                ImageView(context).apply {
                    scaleType = ImageView.ScaleType.FIT_CENTER
                    this.contentDescription = contentDescription
                }
            },
            update = { view ->
                if (view.tag != res) {
                    view.tag = res
                    view.setImageDrawable(decodeAnimated(view, res))
                }
            },
            modifier = modifier
        )
    } else {
        Mijo(mood, modifier, contentDescription = contentDescription)
    }
}

@RequiresApi(Build.VERSION_CODES.P)
private fun decodeAnimated(view: ImageView, @RawRes res: Int): Drawable? = try {
    val drawable = ImageDecoder.decodeDrawable(ImageDecoder.createSource(view.resources, res))
    if (drawable is AnimatedImageDrawable) {
        drawable.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
        drawable.start()
    }
    drawable
} catch (e: Exception) {
    Log.w("AnimatedMijo", "Could not decode animation", e)
    null
}
