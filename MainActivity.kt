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
import androidx.appcompat.app.AppCompatActivity
import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.ReturnCode
import java.io.File
import java.io.FileOutputStream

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

    private fun optimizeVideoForWhatsApp(uri: Uri, btnSelect: Button, btnProcess: Button) {
        tvStatus.text = "Sedang memproses video... Sila tunggu."

        Thread {
            try {
                val inputFile = File(cacheDir, "input_video.mp4")
                val outputFile = File(cacheDir, "wa_status_hd_${System.currentTimeMillis()}.mp4")

                contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(inputFile).use { output ->
                        input.copyTo(output)
                    }
                }

                // Tetapan optimum WhatsApp Status: 720p, 30fps, H.264, CRF 23, + sedikit sharpen
                val command = "-y -i "${inputFile.absolutePath}" " +
                        "-vf "scale=-2:720,fps=30,unsharp=5:5:0.5:5:5:0.0" " +
                        "-c:v libx264 -preset fast -crf 23 -maxrate 2500k -bufsize 5000k " +
                        "-pix_fmt yuv420p -c:a aac -b:a 128k -movflags +faststart " +
                        ""${outputFile.absolutePath}""

                FFmpegKit.executeAsync(command) { session ->
                    val returnCode = session.returnCode
                    runOnUiThread {
                        btnSelect.isEnabled = true
                        btnProcess.isEnabled = true
                        if (ReturnCode.isSuccess(returnCode)) {
                            saveToGallery(outputFile)
                            tvStatus.text = "Selesai! Video disimpan ke Galeri (Movies/StatusHD)."
                        } else {
                            tvStatus.text = "Ralat semasa memproses video."
                        }
                        inputFile.delete()
                        outputFile.delete()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    btnSelect.isEnabled = true
                    btnProcess.isEnabled = true
                    tvStatus.text = "Ralat: ${e.message}"
                }
            }
        }.start()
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
