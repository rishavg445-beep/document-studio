package com.rishavg.documentstudio

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.TextSnippet
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.devanagari.DevanagariTextRecognizerOptions
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.FileOutputStream

private val Ink = Color(0xFF090A0D)
private val Glass = Color(0xFF17191F)
private val Muted = Color(0xFF9A9DA7)
private val Accent = Color(0xFFEDEEF2)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { DocumentStudioApp() }
    }
}

@Composable
private fun DocumentStudioApp() {
    val context = LocalContext.current
    val activity = context as ComponentActivity
    var selectedImages by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var status by remember { mutableStateOf("Your documents stay on this device.") }
    var ocrText by remember { mutableStateOf("") }
    var isWorking by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            selectedImages = uris
            ocrText = ""
            status = "${uris.size} image(s) ready to process."
        }
    }

    val pdfSaver = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { destination ->
        if (destination != null) {
            val images = selectedImages
            isWorking = true
            status = "Creating your PDF…"
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching { writeImagesAsPdf(activity, images, destination) }
                }
                isWorking = false
                status = result.fold(
                    onSuccess = { "PDF saved successfully to your chosen location." },
                    onFailure = { "Could not create PDF: ${it.localizedMessage ?: "unknown error"}" }
                )
            }
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Ink, surface = Glass, primary = Accent,
        onPrimary = Ink, onBackground = Accent, onSurface = Accent
    )) {
        Surface(modifier = Modifier.fillMaxSize(), color = Ink) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF20232B), Ink, Color(0xFF101116))
                        )
                    )
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        Spacer(Modifier.height(24.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier.size(44.dp)
                                    .background(Color.White.copy(alpha = 0.10f), RoundedCornerShape(15.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.Description, null, tint = Color.White)
                            }
                            Column(Modifier.padding(start = 12.dp)) {
                                Text("DOCUMENT STUDIO", fontSize = 11.sp, letterSpacing = 2.sp, color = Muted)
                                Text("Everything in one place.", fontSize = 21.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Spacer(Modifier.height(26.dp))
                        Text("Good documents.\nMade simple.", fontSize = 32.sp, lineHeight = 37.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(8.dp))
                        Text("Scan, convert and understand documents — privately on your phone.", color = Muted, fontSize = 14.sp)
                    }

                    item {
                        Card(
                            shape = RoundedCornerShape(26.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.075f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.AddPhotoAlternate, null, tint = Accent)
                                    Text("  IMAGE TO PDF", fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp, fontSize = 12.sp)
                                }
                                Text("Turn photos into a clean PDF.", fontSize = 19.sp, fontWeight = FontWeight.Medium)
                                Text("Choose one or several pages from your gallery. Your originals remain untouched.", color = Muted, fontSize = 13.sp)
                                Button(
                                    onClick = { imagePicker.launch(arrayOf("image/*")) },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Ink)
                                ) {
                                    Icon(Icons.Outlined.FolderOpen, null)
                                    Text("  Choose images")
                                }
                                if (selectedImages.isNotEmpty()) {
                                    Text("${selectedImages.size} image(s) selected", color = Accent, fontSize = 13.sp)
                                    OutlinedButton(
                                        onClick = { pdfSaver.launch("Document-Studio.pdf") },
                                        modifier = Modifier.fillMaxWidth(),
                                        enabled = !isWorking
                                    ) {
                                        Icon(Icons.Outlined.PictureAsPdf, null)
                                        Text("  Create PDF")
                                    }
                                }
                            }
                        }
                    }

                    item {
                        PdfWorkbenchCard()
                    }

                    item {
                        Card(
                            shape = RoundedCornerShape(26.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.055f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.AutoAwesome, null, tint = Accent)
                                    Text("  SMART OCR", fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp, fontSize = 12.sp)
                                }
                                Text("Extract text from a photo.", fontSize = 19.sp, fontWeight = FontWeight.Medium)
                                Text("On-device recognition for English and Hindi (Devanagari).", color = Muted, fontSize = 13.sp)
                                OutlinedButton(
                                    onClick = {
                                        val uri = selectedImages.firstOrNull()
                                        if (uri == null) {
                                            status = "Choose an image first to run OCR."
                                        } else {
                                            isWorking = true
                                            status = "Reading English and Hindi text…"
                                            ocrText = ""
                                            try {
                                                val input = InputImage.fromFilePath(context, uri)
                                                val latin = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                                                val devanagari = TextRecognition.getClient(DevanagariTextRecognizerOptions.Builder().build())
                                                var latinText: String? = null
                                                var hindiText: String? = null
                                                var latinError: String? = null
                                                var hindiError: String? = null

                                                fun finishOcrIfReady() {
                                                    if (latinText != null && hindiText != null) {
                                                        val parts = listOfNotNull(
                                                            latinText?.takeIf { it.isNotBlank() }?.let { "ENGLISH / LATIN\\n$it" },
                                                            hindiText?.takeIf { it.isNotBlank() }?.let { "HINDI / DEVANAGARI\\n$it" }
                                                        )
                                                        ocrText = if (parts.isEmpty()) {
                                                            "No readable text was detected. Try a sharper, well-lit photo with the document filling the frame."
                                                        } else parts.joinToString("\\n\\n")
                                                        status = listOfNotNull(latinError, hindiError).joinToString(" · ")
                                                            .ifBlank { "OCR finished on your device." }
                                                        isWorking = false
                                                        latin.close()
                                                        devanagari.close()
                                                    }
                                                }

                                                latin.process(input)
                                                    .addOnSuccessListener { result ->
                                                        latinText = result.text
                                                        finishOcrIfReady()
                                                    }
                                                    .addOnFailureListener { error ->
                                                        latinError = "English OCR failed: ${error.localizedMessage ?: "unknown error"}"
                                                        latinText = ""
                                                        finishOcrIfReady()
                                                    }

                                                devanagari.process(input)
                                                    .addOnSuccessListener { result ->
                                                        hindiText = result.text
                                                        finishOcrIfReady()
                                                    }
                                                    .addOnFailureListener { error ->
                                                        hindiError = "Hindi OCR failed: ${error.localizedMessage ?: "unknown error"}"
                                                        hindiText = ""
                                                        finishOcrIfReady()
                                                    }
                                            } catch (e: Exception) {
                                                isWorking = false
                                                status = "Could not open image for OCR."
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    enabled = selectedImages.isNotEmpty() && !isWorking
                                ) {
                                    Icon(Icons.Outlined.TextSnippet, null)
                                    Text("  Recognize text")
                                }
                                if (ocrText.isNotBlank()) {
                                    Text(ocrText, color = Accent, fontSize = 13.sp, lineHeight = 19.sp)
                                }
                            }
                        }
                    }

                    item {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.045f))
                        ) {
                            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (isWorking) CircularProgressIndicator(Modifier.size(20.dp), color = Accent, strokeWidth = 2.dp)
                                else Icon(Icons.Outlined.Description, null, tint = Muted)
                                Text("  $status", color = Muted, fontSize = 12.sp)
                            }
                        }
                    }
                    item {
                        Text("PRIVATE BY DESIGN  ·  OFFLINE FIRST", color = Muted, fontSize = 10.sp, letterSpacing = 1.5.sp)
                        Spacer(Modifier.height(24.dp))
                    }
                }
            }
        }
    }
}

private fun writeImagesAsPdf(
    activity: ComponentActivity,
    images: List<Uri>,
    destination: Uri
) {
    if (images.isEmpty()) throw IOException("No images selected")
    val pdf = PdfDocument()
    try {
        images.forEachIndexed { index, uri ->
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            activity.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            } ?: throw IOException("Cannot open image")
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw IOException("Unsupported image")

            val pageWidth = 595
            val pageHeight = 842
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= pageWidth * 2 &&
                bounds.outHeight / (sample * 2) >= pageHeight * 2) sample *= 2
            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            val bitmap = activity.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, options)
            } ?: throw IOException("Cannot decode image")

            try {
                val page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, index + 1).create())
                val scale = minOf(pageWidth.toFloat() / bitmap.width, pageHeight.toFloat() / bitmap.height)
                val drawWidth = bitmap.width * scale
                val drawHeight = bitmap.height * scale
                val left = (pageWidth - drawWidth) / 2f
                val top = (pageHeight - drawHeight) / 2f
                val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                page.canvas.drawColor(AndroidColor.WHITE)
                page.canvas.drawBitmap(bitmap, null, android.graphics.RectF(left, top, left + drawWidth, top + drawHeight), paint)
                pdf.finishPage(page)
            } finally {
                bitmap.recycle()
            }
        }
        // First write and validate the complete PDF in app-private storage.
        // Some Android document providers report a created document before its
        // output stream has actually committed data. Staging avoids exposing a
        // zero-byte destination if PDF generation fails partway through.
        val tempPdf = java.io.File.createTempFile(
            "document-studio-",
            ".pdf",
            activity.cacheDir
        )
        try {
            FileOutputStream(tempPdf).use { output ->
                pdf.writeTo(output)
                output.flush()
                output.fd.sync()
            }
            if (!tempPdf.isFile || tempPdf.length() <= 0L) {
                throw IOException("PDF generation produced an empty file")
            }

            val destinationStream = activity.contentResolver.openOutputStream(destination, "wt")
                ?: throw IOException("Cannot open the selected destination")
            destinationStream.use { output ->
                tempPdf.inputStream().use { input ->
                    val copied = input.copyTo(output)
                    if (copied <= 0L) throw IOException("No PDF bytes were copied to the selected file")
                }
                output.flush()
            }
            val expectedLength = tempPdf.length()
            val savedLength = activity.contentResolver.openAssetFileDescriptor(destination, "r")?.use { it.length } ?: -1L
            if (expectedLength <= 0L || (savedLength >= 0L && savedLength != expectedLength)) {
                throw IOException("PDF save verification failed. Expected $expectedLength bytes but destination reports $savedLength bytes. Try saving to Downloads or internal storage.")
            }
        } finally {
            tempPdf.delete()
        }
    } finally {
        pdf.close()
    }
}
