package com.example.statushd

import android.content.ContentValues
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.widget.Button
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.appcompat.app.AppCompatActivity
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import java.io.File

class MainActivity : AppCompatActivity() {

    private lateinit var tvStatus: TextView
    private var selectedVideoUri: Uri? = null

    private val pickVideoLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            if (uri != null) {
                selectedVideoUri = uri
                tvStatus.text = "Video dipilih. Tekan '2. Proses Untuk Status WhatsApp HD'."
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val btnSelect = findViewById<Button>(R.id.btnSelect)
        val btnProcess = findViewById<Button>(R.id.btnProcess)
        tvStatus = findViewById(R.id.tvStatus)

        btnSelect.setOnClickListener {
            pickVideoLauncher.launch("video/*")
        }

        btnProcess.setOnClickListener {
            val uri = selectedVideoUri
            if (uri == null) {
                tvStatus.text = "Sila pilih video terlebih dahulu."
                return@setOnClickListener
            }
            btnSelect.isEnabled = false
            btnProcess.isEnabled = false
            optimizeVideoForWhatsApp(uri, btnSelect, btnProcess)
        }
    }

    @OptIn(UnstableApi::class)
    private fun optimizeVideoForWhatsApp(uri: Uri, btnSelect: Button, btnProcess: Button) {
        tvStatus.text = "Sedang memproses video... Sila tunggu."

        val outputFile = File(cacheDir, "wa_status_hd_${System.currentTimeMillis()}.mp4")

        val mediaItem = MediaItem.fromUri(uri)
        val presentation = Presentation.createForHeight(720)
        val editedMediaItem = EditedMediaItem.Builder(mediaItem)
            .setEffects(Effects(emptyList(), listOf(presentation)))
            .build()

        val transformer = Transformer.Builder(this)
            .setVideoMimeType(MimeTypes.VIDEO_H264)
            .setAudioMimeType(MimeTypes.AUDIO_AAC)
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                    saveToGallery(outputFile)
                    outputFile.delete()
                    btnSelect.isEnabled = true
                    btnProcess.isEnabled = true
                    tvStatus.text = "Selesai! Video disimpan ke Galeri (Movies/StatusHD)."
                }

                override fun onError(
                    composition: Composition,
                    exportResult: ExportResult,
                    exportException: ExportException
                ) {
                    outputFile.delete()
                    btnSelect.isEnabled = true
                    btnProcess.isEnabled = true
                    tvStatus.text = "Ralat semasa memproses: ${exportException.message}"
                }
            })
            .build()

        transformer.start(editedMediaItem, outputFile.absolutePath)
    }

    private fun saveToGallery(file: File) {
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, file.name)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/StatusHD")
            }
        }

        val collection = MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val itemUri = contentResolver.insert(collection, values) ?: return

        contentResolver.openOutputStream(itemUri)?.use { out ->
            file.inputStream().use { input ->
                input.copyTo(out)
            }
        }
    }
}
