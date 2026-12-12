package com.jazcorona.momento.ui

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.jazcorona.momento.MomentoApp
import com.jazcorona.momento.R
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.jazcorona.momento.data.Duration
import com.jazcorona.momento.data.Moment
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(app: MomentoApp, id: Long, onClose: () -> Unit) {
    val repo = app.repository
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val now = rememberNow()

    var moment by remember { mutableStateOf<Moment?>(null) }
    var reload by remember { mutableStateOf(0) }
    LaunchedEffect(id, reload) { moment = repo.get(id) ?: run { onClose(); null } }

    var showExtend by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    var zoom by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }

    val m = moment ?: return
    if (m.expiresAt <= now) {
        LaunchedEffect(Unit) { onClose() }
        return
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AsyncImage(
            model = repo.fileOf(m),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTransformGestures { _, p, z, _ ->
                        zoom = (zoom * z).coerceIn(1f, 6f)
                        pan = if (zoom == 1f) Offset.Zero else pan + p
                    }
                }
                .graphicsLayer {
                    scaleX = zoom; scaleY = zoom
                    translationX = pan.x; translationY = pan.y
                },
        )

        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Pill(stringResource(R.string.momento_back), onClose)
            Spacer(Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    "${stringResource(R.string.momento_remaining_title)}: ${remainingShort(m.expiresAt, now)}",
                    color = urgencyColor(m.expiresAt, now),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    stringResource(R.string.momento_expires, expiryPhrase(context, m.expiresAt, now)),
                    color = MomentoColors.TextMuted,
                    fontSize = 12.sp,
                )
            }
        }

        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding()) {
            message?.let {
                Text(
                    it,
                    color = MomentoColors.Text,
                    fontSize = 13.sp,
                    modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 8.dp),
                )
            }
            Row(
                Modifier.fillMaxWidth().background(Color.Black.copy(alpha = 0.6f)).padding(vertical = 10.dp, horizontal = 4.dp),
            ) {
                Action(R.string.momento_share, R.drawable.ic_action_share) {
                    val uri = repo.shareUri(m)
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "image/jpeg"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    repo.events.log("share")
                    context.startActivity(Intent.createChooser(send, null))
                }
                Action(R.string.momento_save, R.drawable.ic_action_save) {
                    scope.launch {
                        message = if (repo.saveToGallery(m.id)) {
                            repo.events.log("save_to_gallery")
                            context.getString(R.string.momento_saved)
                        } else {
                            context.getString(R.string.momento_save_error)
                        }
                    }
                }
                Action(R.string.momento_extend, R.drawable.ic_action_extend) { showExtend = true }
                Action(R.string.momento_delete, R.drawable.ic_action_delete, MomentoColors.Red) { confirmDelete = true }
            }
        }
    }

    if (showExtend) {
        ModalBottomSheet(onDismissRequest = { showExtend = false }, containerColor = MomentoColors.Surface) {
            Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 32.dp)) {
                Text(stringResource(R.string.momento_extend_title), color = MomentoColors.Text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(12.dp))
                Duration.entries.forEach { d ->
                    val newExpiry = m.expiresAt + d.millis
                    Row(
                        Modifier.fillMaxWidth().clickable {
                            scope.launch {
                                if (repo.extend(m.id, newExpiry)) {
                                    repo.events.log("extend", d.name)
                                    reload++
                                }
                                showExtend = false
                            }
                        }.padding(vertical = 14.dp),
                    ) {
                        Text(stringResource(d.extendLabel), color = MomentoColors.Text, fontSize = 16.sp)
                        Spacer(Modifier.weight(1f))
                        Text(
                            SimpleDateFormat("EEE d, HH:mm", Locale("es", "MX")).format(Date(newExpiry)),
                            color = MomentoColors.TextMuted,
                            fontSize = 14.sp,
                        )
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.momento_delete_title)) },
            text = { Text(stringResource(R.string.momento_delete_body)) },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        repo.delete(m.id)
                        repo.events.log("delete_manual")
                        confirmDelete = false
                        onClose()
                    }
                }) { Text(stringResource(R.string.momento_delete_confirm), color = MomentoColors.Red) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.momento_cancel)) } },
            containerColor = MomentoColors.Surface,
        )
    }
}

/** Cuatro acciones de igual ancho, ícono sobre etiqueta corta: nunca se parten en pantallas angostas. */
@Composable
private fun RowScope.Action(label: Int, icon: Int, color: Color = MomentoColors.Text, onClick: () -> Unit) {
    Column(
        Modifier.weight(1f).clickable(onClick = onClick).padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(label),
            color = color,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}
