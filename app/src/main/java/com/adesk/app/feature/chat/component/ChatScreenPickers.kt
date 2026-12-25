package com.adesk.app.feature.chat.component

import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.adesk.app.core.util.DeviceProfile
import com.adesk.app.feature.chat.ChatViewModel

internal data class ChatPickers(
    val pickBackground: () -> Unit,
    val pickDocument: () -> Unit
)

@Composable
internal fun rememberChatPickers(
    vm: ChatViewModel,
    context: Context,
    deviceProfile: DeviceProfile
): ChatPickers {
    val pickBackground = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val metrics = context.resources.displayMetrics
            val (width, height) = deviceProfile.backgroundDimensions(metrics.widthPixels, metrics.heightPixels)
            vm.applyBackground(uri, width, height)
        }
    }
    val pickDocument = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            vm.attachDocument(uri)
        }
    }
    return remember(pickBackground, pickDocument) {
        ChatPickers(
            pickBackground = { pickBackground.launch(arrayOf("image/*")) },
            pickDocument = {
                pickDocument.launch(
                    arrayOf(
                        "text/*",
                        "application/pdf",
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                        "image/*"
                    )
                )
            }
        )
    }
}
