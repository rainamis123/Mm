package com.example.ui.tools

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import com.example.util.MediaStoreHelper

@Composable
fun ScreenshotPreviewTool(
    uriString: String,
    onDeleted: () -> Unit
) {
    val context = LocalContext.current
    var status by remember { mutableStateOf("Saved to Pictures/FloatingToolbox") }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Image(
            painter = rememberAsyncImagePainter(model = Uri.parse(uriString)),
            contentDescription = "Captured screenshot preview",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 160.dp, max = 300.dp)
                .clip(RoundedCornerShape(16.dp))
        )
        Text(status, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Button(
                onClick = { MediaStoreHelper.shareImageUri(context, uriString) },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) {
                Icon(Icons.Rounded.Share, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Share")
            }
            OutlinedButton(
                onClick = {
                    MediaStoreHelper.copyImageUri(context, uriString)
                    status = "Copied image URI to clipboard"
                },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) {
                Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Copy")
            }
            IconButton(
                onClick = {
                    MediaStoreHelper.deleteMediaUri(context, uriString)
                    onDeleted()
                }
            ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete screenshot", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}
