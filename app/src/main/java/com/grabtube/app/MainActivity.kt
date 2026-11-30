package com.grabtube.app

import android.Manifest
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.grabtube.app.core.FetchState
import com.grabtube.app.core.MainViewModel
import com.grabtube.app.core.MediaFormat
import com.grabtube.app.databinding.ActivityMainBinding
import com.grabtube.app.download.DownloadService
import com.grabtube.app.ui.FormatAdapter
import kotlinx.coroutines.launch
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val vm: MainViewModel by viewModels()
    private lateinit var adapter: FormatAdapter

    private var currentUrl: String = ""
    private var currentTitle: String = "video"

    private val notifPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        adapter = FormatAdapter(onPlay = ::play, onDownload = ::download)
        binding.rvFormats.layoutManager = LinearLayoutManager(this)
        binding.rvFormats.adapter = adapter

        binding.btnFetch.setOnClickListener {
            currentUrl = binding.etUrl.text.toString().trim()
            if (currentUrl.isBlank ()) {
                Toast.makeText(this, "Paste a link first", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            vm.fetch(currentUrl)
        }
        binding.btnPaste.setOnClickListener { pasteFromClipboard() }

        handleShareIntent(intent)
        requestNotifPermissionIfNeeded()

        if (!EGrabTubeApp.ready) {
            binding.tvStatus.text = getString(R.string.engine_preparing)
            binding.tvStatus.visibility = View.VISIBLE
        }

        lifecycleScope.launch {
            vm.state.collect { render(it) }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleShareIntent(intent)
    }

    private fun render(state: FetchState) = when (state) {
        is FetchState.Idle -> {
            binding.pbLoading.visibility = View.GONE
            binding.btnFetch.isEnabled = true
            binding.tvStatus.text = getString(r.string.idle_hint)
            binding.tvStatus.visibility = View.VISIBLE
            binding.cardPreview.visibility = View.GONE
            binding.tvFormatsHeader.visibility = View.GONE
            adapter.submit(emptyList())
        }
        is FetchState.Loading -> {
            binding.pbLoading.visibility = View.VISIBLE
            binding.btnFetch.isEnabled = false
            binding.tvStatus.text = getString(r.string.fetching)
            binding.tvStatus.visibility = View.VISIBLE
            binding.cardPreview.visibility = View.GONE
            binding.tvFormatsHeader.visibility = View.GONE
            adapter.submit(emptyList())
        }
        is FetchState.Success -> {
            val clip = result.clip
            currentTitle = clip.title
            binding.pbLoading.visibility = View.GONE
            binding.btnFetch.isEnabled = true
            binding.tvStatus.visibility = View.GONE
            binding.cardPreview.visibility = View.VISIBLE
            binding.tvTitle.text = clip.title
            binding.tvDuration.text = formatDuration(clip.durationSec)
            // Low memory cache for 1GB devices
            Glide.with(this)
                .load(clip.thumbnail)
                .diskCacheStrategy(DiskCacheStrategy.NONE)
                .skipMemoryCache(true)
                .centerCrop()
                .into(binding.ivThumb)
            binding.tvFormatsHeader.visibility = View.VISIBLE
            adapter.submit(clip.videoFormats + clip.audioFormats)
        }
        is FetchState.Error -> {
            binding.pbLoading.visibility = View.GONE
            binding.btnFetch.isEnabled = true
            binding.tvStatus.visibility = View.GONE
            binding.tvStatus.text = "Error: ${state.message}"
            binding.cardPreview.visibility = View.GONE
            binding.tvFormatsHeader.visibility = View.GONE
            adapter.submit(emptyList())
        }
    }

    private fun play(f: MediaFormat) {
        if (f.directUrl.isBlank()) {
            Toast.makeText(this, "No stream URL", Toast.LENGTH_SHORT).show()
            return
        }
        startActivity(
            Intent(this, PlayerActivity::class.java).apply {
                putExtra(PlayerActivity.EXTRA_URL, f.directUrl)
                putExtra(PlayerActivity.EXTRA_TITLE, currentTitle)
            }
        )
    }

    private fun download(f: MediaFormat) {
        if (currentUrl.isBlank()) return
        if (!GrabTubeApp.ready) {
            Toast.makeText(this, "Engine still preparing… wait", Toast.LENGTH_SHORT).show()
            return
        }
        // Warn on non-progressive on very low RAM (best effort)
        if (!f.progressive && f.height > 0) {
            Toast.makeText(this, "This quality needs merge – slower on low RAM", Toast.LENGTH_SHORT).show()
        }
        DownloadService.start(this, currentUrl, f.height, currentTitle)
        Toast.makeText(this, "Downloading ${f.label}…", Toast.LENGTH_SHORT).show()
    }

    private fun pasteFromClipboard() {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val text = cm.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString()
        if (!text.isNullOrBlank()) {
            binding.etUrl.setText(text.trim())
            Toast.makeText(this, "Pasted", Toast.LENGTH_SHORT).show()
        }
    }

    private fun handleShareIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            intent.getStringExtra(Intent.EXTRA_TEXT)?.let {
                binding.etUrl.setText(extractUrl(it))
            }
        }
    }

    private fun extractUrl(text: String): String =
        Regex("https?://\\S+").find(text)?.value ?: text

    private fun formatDuration(sec: Long): String {
        if (sec <= 0) return ""
        val m = sec / 60
        val s = sec % 60
        return String.format(Locale.US, "%d:%02d", m, s)
    }

    private fun requestNotifPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= 33) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}
