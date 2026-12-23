package com.amjad.ai.feature.image_studio

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amjad.ai.core.common.AppLanguage
import com.amjad.ai.core.database.ImageAssetDao
import com.amjad.ai.core.database.ImageAssetEntity
import com.amjad.ai.core.design.AmjadColors
import com.amjad.ai.core.design.GlassCard
import com.amjad.ai.core.design.LiquidGlassBackground
import com.amjad.ai.core.media.ImageProcessor
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class ImageStudioViewModel @Inject constructor(
    private val processor: ImageProcessor,
    private val assetDao: ImageAssetDao
) : ViewModel() {
    private val _currentBitmap = MutableStateFlow<Bitmap?>(null)
    val currentBitmap: StateFlow<Bitmap?> = _currentBitmap.asStateFlow()

    private val _status = MutableStateFlow("")
    val status: StateFlow<String> = _status.asStateFlow()

    fun importImage(uri: Uri) {
        viewModelScope.launch {
            val bmp = processor.loadBitmap(uri)
            _currentBitmap.value = bmp
            _status.value = if (bmp != null) "Loaded ${bmp.width}x${bmp.height}" else "Failed to load image."
        }
    }

    fun cropSquare() {
        val bmp = _currentBitmap.value ?: return
        viewModelScope.launch {
            _currentBitmap.value = processor.cropCenterSquare(bmp)
            _status.value = "Cropped to 1:1 square."
        }
    }

    fun removeBackground() {
        val bmp = _currentBitmap.value ?: return
        viewModelScope.launch {
            _currentBitmap.value = processor.removeSolidBackground(bmp)
            _status.value = "Applied local solid-background transparency removal."
        }
    }

    fun exportPng() {
        val bmp = _currentBitmap.value ?: return
        viewModelScope.launch {
            val name = "amjad_asset_${System.currentTimeMillis()}.png"
            val uri = processor.exportPngToAmjadFolder(bmp, name)
            if (uri != null) {
                assetDao.upsert(
                    ImageAssetEntity(
                        id = UUID.randomUUID().toString(),
                        displayName = name,
                        fileUri = uri.toString(),
                        width = bmp.width,
                        height = bmp.height,
                        hasTransparency = true,
                        projectName = "AMJAD_AI",
                        createdAtMillis = System.currentTimeMillis()
                    )
                )
                _status.value = "Exported PNG to Pictures/AMJAD_AI/$name"
            } else {
                _status.value = "Export failed. Check storage permissions."
            }
        }
    }
}

@Composable
fun ImageStudioScreen(language: AppLanguage, viewModel: ImageStudioViewModel = hiltViewModel()) {
    val isAr = language == AppLanguage.ARABIC
    val bitmap by viewModel.currentBitmap.collectAsState()
    val status by viewModel.status.collectAsState()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { viewModel.importImage(it) }
    }

    LiquidGlassBackground {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(text = if (isAr) "استوديو الصور" else "AMJAD Image Studio", style = MaterialTheme.typography.headlineMedium)
            Button(onClick = { picker.launch("image/*") }) {
                Text(if (isAr) "استيراد صورة" else "Import Image")
            }
            bitmap?.let { bmp ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth().height(260.dp)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { viewModel.cropSquare() }) { Text(if (isAr) "قص مربع" else "Crop 1:1") }
                    Button(onClick = { viewModel.removeBackground() }) { Text(if (isAr) "إزالة الخلفية" else "Remove BG") }
                    Button(onClick = { viewModel.exportPng() }) { Text(if (isAr) "تصدير PNG" else "Export PNG") }
                }
            }
            if (status.isNotBlank()) {
                Text(status, color = AmjadColors.CyanAccent, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
