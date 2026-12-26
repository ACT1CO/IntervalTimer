package com.evstigneev.intervaltimer

import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

// Оставляем место для системных панелей и экранной клавиатуры на всех экранах.
fun AppCompatActivity.showContent(root: View) {
    enableEdgeToEdge()
    root.background = SkyBackground(isNight, resources.displayMetrics.density)
    setContentView(root)
    ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
        val bars = insets.getInsets(
            WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime() or
                WindowInsetsCompat.Type.displayCutout()
        )
        view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
        insets
    }
}
