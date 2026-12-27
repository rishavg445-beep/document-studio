package com.rishavg.documentstudio

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PdfWorkbenchCard() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedPdfs by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var previewUri by remember { mutableStateOf<Uri?>(null) }
    var working by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Open a PDF or combine documents. Processing stays on this device.") }

    val openPdf = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) previewUri = uri }

    val choosePdfs = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            selectedPdfs = uris
            status = "${uris.size} PDF file(s) selected."
        }
    }

    val saveMergedPdf = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { destination ->
        if (destination != null) {
            val sources = selectedPdfs
            working = true
            status = "Merging PDFs locally…"
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching { PdfTools.mergePdfs(context, sources, destination) }
                }
                working = false
                status = result.fold(
                    onSuccess = { bytes ->
                        selectedPdfs = emptyList()
                        "Merged PDF saved successfully (${(bytes / 1024).coerceAtLeast(1)} KB)."
                    },
                    onFailure = { error ->
                        "Could not merge PDFs: ${error.localizedMessage ?: "unknown error"}"
                    }
                )
            }
        }
    }

    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.065f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Text("PDF WORKBENCH", fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp, fontSize = 12.sp)
            Text("Read and combine PDF documents.", fontSize = 19.sp, fontWeight = FontWeight.Medium)
            Text(
                "Preview PDFs page by page, or merge several files into one. Files are processed locally.",
                color = Color(0xFF9A9DA7),
                fontSize = 13.sp
            )
            OutlinedButton(
                onClick = { openPdf.launch(arrayOf("application/pdf")) },
                modifier = Modifier.fillMaxWidth(),
                enabled = !working
            ) {
                Text("Open and preview a PDF")
            }
            OutlinedButton(
                onClick = { choosePdfs.launch(arrayOf("application/pdf")) },
                modifier = Modifier.fillMaxWidth(),
                enabled = !working
            ) {
                Text("Choose PDFs to merge")
            }
            if (selectedPdfs.isNotEmpty()) {
                Text("${selectedPdfs.size} PDF file(s) selected", color = Color.White, fontSize = 13.sp)
                Button(
                    onClick = { saveMergedPdf.launch("Merged-Document.pdf") },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !working && selectedPdfs.size >= 2
                ) {
                    Text(if (working) "Merging…" else "Merge and save PDFs")
                }
            }
            if (working) CircularProgressIndicator()
            Text(status, color = Color(0xFF9A9DA7), fontSize = 12.sp)
        }
    }

    previewUri?.let { uri ->
        PdfPreviewDialog(uri = uri, onDismiss = { previewUri = null })
    }
}
