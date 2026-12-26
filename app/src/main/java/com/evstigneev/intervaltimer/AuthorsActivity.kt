package com.evstigneev.intervaltimer

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.evstigneev.intervaltimer.databinding.ActivityAuthorsBinding

class AuthorsActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val binding = ActivityAuthorsBinding.inflate(layoutInflater)
        showContent(binding.root)
        binding.authorOne.contentDescription = getString(R.string.open_telegram, binding.authorOne.text)
        binding.authorTwo.contentDescription = getString(R.string.open_telegram, binding.authorTwo.text)
        binding.authorOne.setOnClickListener { openProfile("Nounnnnnnn") }
        binding.authorTwo.setOnClickListener { openProfile("yX_KyPBA") }
        binding.backToSettings.setOnClickListener { finish() }
    }

    private fun openProfile(username: String) {
        if (openLink("tg://resolve?domain=$username&profile")) return

        val url = "https://t.me/$username"
        AlertDialog.Builder(this)
            .setTitle(R.string.telegram_unavailable)
            .setMessage(url)
            .setPositiveButton(R.string.open_browser) { _, _ ->
                if (!openLink(url)) copyLink(url)
            }
            .setNegativeButton(R.string.copy_link) { _, _ -> copyLink(url) }
            .show()
    }

    private fun openLink(url: String): Boolean = try {
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        true
    } catch (_: ActivityNotFoundException) {
        false
    }

    private fun copyLink(url: String) {
        val clipboard = getSystemService(ClipboardManager::class.java)
        clipboard.setPrimaryClip(ClipData.newPlainText("Telegram", url))
        if (Build.VERSION.SDK_INT < 33) {
            Toast.makeText(this, R.string.link_copied, Toast.LENGTH_SHORT).show()
        }
    }
}
