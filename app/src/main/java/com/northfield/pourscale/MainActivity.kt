package com.northfield.pourscale

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.lifecycleScope
import com.northfield.pourscale.ui.PourScaleAppRoot
import com.northfield.pourscale.ui.PourScaleViewModel
import com.northfield.pourscale.ui.components.ScalerStage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private val viewModel: PourScaleViewModel by viewModels {
        PourScaleViewModel.provideFactory(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        lifecycle.addObserver(
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    viewModel.handleBillingAction("resume")
                }
            },
        )

        if (savedInstanceState == null) {
            handleIncomingIntent(intent)
        }

        setContent {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .semantics { testTagsAsResourceId = true },
            ) {
                PourScaleAppRoot(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (savedInstanceState == null) {
            handleIncomingIntent(intent)
        }
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            Intent.ACTION_SEND -> {
                val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
                if (!sharedText.isNullOrBlank()) {
                    viewModel.handleIncomingShareText(sharedText)
                    intent.action = null
                    return
                }
                val streamUri = readParcelableStream(intent)
                if (streamUri != null) {
                    intent.action = null
                    viewModel.selectStage(ScalerStage.PROFILE)
                    lifecycleScope.launch {
                        val bitmap = withContext(Dispatchers.IO) { decodeStreamBitmap(streamUri) }
                        if (bitmap != null) {
                            viewModel.parseInquiry(menuPhoto = bitmap)
                        }
                    }
                }
            }
            "com.northfield.pourscale.ACTION_OPEN_QUOTE" -> {
                intent.action = null
                viewModel.selectStage(ScalerStage.QUOTE)
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun readParcelableStream(intent: Intent): Uri? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            intent.getParcelableExtra(Intent.EXTRA_STREAM)
        }

    private fun decodeStreamBitmap(uri: Uri): Bitmap? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                val maxDim = maxOf(info.size.width, info.size.height)
                if (maxDim > MAX_SHARED_IMAGE_DIM) {
                    decoder.setTargetSampleSize((maxDim + MAX_SHARED_IMAGE_DIM - 1) / MAX_SHARED_IMAGE_DIM)
                }
            }
        } else {
            @Suppress("DEPRECATION")
            MediaStore.Images.Media.getBitmap(contentResolver, uri)
        }
    }.getOrNull()

    private companion object {
        const val MAX_SHARED_IMAGE_DIM = 1280
    }
}
