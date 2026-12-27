package com.rishavg.documentstudio

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Dialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun PdfPreviewDialog(uri: Uri, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var pageCount by remember(uri) { mutableStateOf(0) }
    var pageIndex by remember(uri) { mutableStateOf(0) }
    var bitmap by remember(uri) { mutableStateOf<Bitmap?>(null) }
    var error by remember(uri) { mutableStateOf<String?>(null) }

    LaunchedEffect(uri) {
        try {
            pageCount = withContext(Dispatchers.IO) { PdfTools.getPageCount(context, uri) }
        } catch (e: Exception) {
            error = e.localizedMessage ?: "This PDF could not be opened."
        }
    }

    LaunchedEffect(uri, pageIndex, pageCount) {
        if (pageCount > 0) {
            try {
                val next = withContext(Dispatchers.IO) {
                    PdfTools.renderPage(context, uri, pageIndex)
                }
                bitmap?.recycle()
                bitmap = next
                error = null
            } catch (e: Exception) {
                error = e.localizedMessage ?: "This page could not be rendered."
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("PDF preview", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                    OutlinedButton(onClick = onDismiss) { Text("Close") }
                }
                if (error != null) {
                    Text(error ?: "Unable to open PDF.")
                } else if (bitmap != null) {
                    Image(
                        bitmap = bitmap!!.asImageBitmap(),
                        contentDescription = "PDF page ${pageIndex + 1}",
                        modifier = Modifier.fillMaxWidth().weight(1f, fill = false).height(480.dp),
                        contentScale = ContentScale.Fit
                    )
                    Text("Page ${pageIndex + 1} of $pageCount")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        OutlinedButton(
                            onClick = { pageIndex = (pageIndex - 1).coerceAtLeast(0) },
                            enabled = pageIndex > 0
                        ) { Text("Previous") }
                        Button(
                            onClick = { pageIndex = (pageIndex + 1).coerceAtMost(pageCount - 1) },
                            enabled = pageIndex < pageCount - 1
                        ) { Text("Next") }
                    }
                } else {
                    Text("Opening PDF…")
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}
