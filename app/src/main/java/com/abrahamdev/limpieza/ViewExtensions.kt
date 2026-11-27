package com.abrahamdev.limpieza

import android.view.View


fun View.animateClick(
    duration: Long = 80,
    scaleTo: Float = 0.96f,
    action: () -> Unit
) {
    if (!this.isEnabled) return
    this.isEnabled = false

    this.animate()
        .scaleX(scaleTo)
        .scaleY(scaleTo)
        .setDuration(duration)
        .withEndAction {
            this.animate()
                .scaleX(1.0f)
                .scaleY(1.0f)
                .setDuration(duration)
                .withEndAction {
                    action()
                    this.isEnabled = true
                }
                .start()
        }
        .start()
}