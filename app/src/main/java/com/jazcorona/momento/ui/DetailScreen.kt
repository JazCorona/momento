package com.jazcorona.momento.ui

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.jazcorona.momento.MomentoApp
import com.jazcorona.momento.R
import com.jazcorona.momento.data.Duration
import com.jazcorona.momento.data.Moment
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun DetailScreen(app: MomentoApp, id: Long, onClose: () -> Unit) {
    val repo = app.repository
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val now = rememberNow()

    var moment by remember { mutableStateOf<Moment?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    LaunchedEffect(id, reload) { moment = repo.get(id) ?: run { onClose(); null } }

    var showExtend by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var toast by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(toast) { if (toast != null) { delay(2600); toast = null } }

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
            contentDescription = stringResource(R.string.momento_photo_description, clock(m.createdAt)),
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

        // Encabezado: volver + día y hora de captura
        Box(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp)) {
            CircleIconButton(R.drawable.ic_back, stringResource(R.string.momento_back), onClick = onClose, modifier = Modifier.align(Alignment.CenterStart))
            Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(dayLabel(context, m.createdAt, now), color = MomentoColors.Porcelain, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text(clock(m.createdAt), color = MomentoColors.Mist, fontSize = 12.sp)
            }
        }

        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .background(Color(0xE6101012)).navigationBarsPadding().padding(top = 16.dp, bottom = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Toast(toast, Modifier.padding(bottom = 12.dp, start = 24.dp, end = 24.dp))

            val c = timeColor(m.expiresAt, now)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(R.drawable.ic_clock), null, tint = c, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(7.dp))
                Text(remainingLong(context, m.expiresAt, now), color = c, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(2.dp))
            Text(stringResource(R.string.momento_expires, expiryPhrase(context, m.expiresAt, now)), color = MomentoColors.Mist, fontSize = 13.sp)
            Spacer(Modifier.height(16.dp))

            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                CircleIconButton(
                    R.drawable.ic_action_share, stringResource(R.string.momento_share), size = 48.dp, background = MomentoColors.Graphite,
                    onClick = {
                        runCatching {
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "image/jpeg"
                                putExtra(Intent.EXTRA_STREAM, repo.shareUri(m))
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(send, null))
                            repo.events.log("share")
                        }.onFailure { toast = context.getString(R.string.momento_share_error) }
                    },
                )

                // Cápsula central: guardar | extender
                Row(
                    Modifier.height(48.dp).clip(RoundedCornerShape(50)).background(MomentoColors.Graphite),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PillAction(R.drawable.ic_action_save, stringResource(R.string.momento_save_description)) {
                        scope.launch {
                            toast = if (repo.saveToGallery(m.id)) {
                                repo.events.log("save_to_gallery")
                                context.getString(R.string.momento_saved)
                            } else {
                                context.getString(R.string.momento_save_error)
                            }
                        }
                    }
                    Box(Modifier.width(0.5.dp).height(22.dp).background(MomentoColors.Hairline))
                    PillAction(R.drawable.ic_action_extend, stringResource(R.string.momento_extend_description)) { showExtend = true }
                }

                CircleIconButton(
                    R.drawable.ic_action_delete, stringResource(R.string.momento_delete), size = 48.dp, background = MomentoColors.Graphite,
                    onClick = { confirmDelete = true },
                )
            }
        }

        ActionSheet(
            visible = showExtend,
            title = stringResource(R.string.momento_extend_title),
            options = Duration.entries.map { d ->
                SheetOption(stringResource(d.extendLabel)) {
                    showExtend = false
                    scope.launch {
                        if (repo.extend(m.id, m.expiresAt + d.millis)) {
                            repo.events.log("extend", d.name)
                            toast = context.getString(R.string.momento_extend_success, expiryPhrase(context, m.expiresAt + d.millis))
                            reload++
                        } else {
                            toast = context.getString(R.string.momento_extend_error)
                        }
                    }
                }
            },
            cancelLabel = stringResource(R.string.momento_cancel),
            onDismiss = { showExtend = false },
        )

        ActionSheet(
            visible = confirmDelete,
            title = stringResource(R.string.momento_delete_title),
            body = stringResource(R.string.momento_delete_body),
            options = listOf(
                SheetOption(stringResource(R.string.momento_delete_confirm), destructive = true) {
                    confirmDelete = false
                    scope.launch {
                        repo.delete(m.id)
                        repo.events.log("delete_manual")
                        onClose()
                    }
                },
            ),
            cancelLabel = stringResource(R.string.momento_cancel),
            onDismiss = { confirmDelete = false },
        )
    }
}

@Composable
private fun PillAction(icon: Int, description: String, onClick: () -> Unit) {
    Box(
        Modifier.height(48.dp).width(64.dp).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(icon), description, tint = MomentoColors.Porcelain, modifier = Modifier.size(22.dp))
    }
}
