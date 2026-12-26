package com.evstigneev.intervaltimer

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.evstigneev.intervaltimer.databinding.ActivityAuthorsBinding

class AuthorsActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val binding = ActivityAuthorsBinding.inflate(layoutInflater)
        showContent(binding.root)
        binding.backToSettings.setOnClickListener { finish() }
    }
}
