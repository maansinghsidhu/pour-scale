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
import com.northfield.pourscale.ui.PourScaleAppRoot
import com.northfield.pourscale.ui.PourScaleViewModel
import com.northfield.pourscale.ui.components.ScalerStage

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

        handleIncomingIntent(intent)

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
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            Intent.ACTION_SEND -> {
                val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
                if (!sharedText.isNullOrBlank()) {
                    viewModel.handleIncomingShareText(sharedText)
                    return
                }
                val streamUri = readParcelableStream(intent)
                if (streamUri != null) {
                    val bitmap = decodeStreamBitmap(streamUri)
                    if (bitmap != null) {
                        viewModel.selectStage(ScalerStage.PROFILE)
                        viewModel.parseInquiry(menuPhoto = bitmap)
                    }
                }
            }
            "com.northfield.pourscale.ACTION_OPEN_QUOTE" -> {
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
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(contentResolver, uri))
        } else {
            @Suppress("DEPRECATION")
            MediaStore.Images.Media.getBitmap(contentResolver, uri)
        }
    }.getOrNull()
}
