package com.jazcorona.momento.ui

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.jazcorona.momento.MomentoApp
import com.jazcorona.momento.R
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MomentsScreen(app: MomentoApp, onOpen: (Long) -> Unit, onCamera: () -> Unit) {
    val repo = app.repository
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val now = rememberNow()
    val all by remember { repo.observeActive(System.currentTimeMillis()) }.collectAsState(initial = null)
    val moments = all?.filter { it.expiresAt > now }

    // Solo para la prueba de 7 días: mantener presionado el título exporta la bitácora local como CSV.
    fun exportEvents() = scope.launch {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Momento - eventos")
            putExtra(Intent.EXTRA_TEXT, repo.events.toCsv())
        }
        context.startActivity(Intent.createChooser(send, null))
    }

    Box(Modifier.fillMaxSize().background(MomentoColors.Carbon)) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 14.dp, bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f).combinedClickable(onClick = {}, onLongClick = { exportEvents() })) {
                    Text(stringResource(R.string.momento_gallery_title), color = MomentoColors.Porcelain, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                    val n = moments?.size ?: 0
                    Text(pluralStringResource(R.plurals.momento_gallery_count, n, n), color = MomentoColors.Mist, fontSize = 13.sp)
                }
                CircleIconButton(R.drawable.ic_close, stringResource(R.string.momento_close), onClick = onCamera, background = MomentoColors.Graphite)
            }

            when {
                moments == null -> Unit
                moments.isEmpty() -> EmptyState(Modifier.fillMaxWidth().weight(1f))
                else -> LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 110.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(moments, key = { it.id }) { m ->
                        Box(
                            Modifier.aspectRatio(0.8f).clip(RoundedCornerShape(14.dp)).background(MomentoColors.Graphite)
                                .clickable { onOpen(m.id) },
                        ) {
                            AsyncImage(
                                model = repo.fileOf(m),
                                contentDescription = stringResource(R.string.momento_photo_description, clock(m.createdAt)),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                            // Degradado sutil para que el tiempo se lea sobre cualquier foto.
                            Box(
                                Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(56.dp)
                                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0x99000000)))),
                            )
                            val c = timeColor(m.expiresAt, now)
                            Row(
                                Modifier.align(Alignment.BottomStart).padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(painterResource(R.drawable.ic_clock), null, tint = c, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(remainingShort(context, m.expiresAt, now), color = c, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        GlassPill(
            stringResource(R.string.momento_empty_action),
            icon = R.drawable.ic_camera,
            background = MomentoColors.Graphite,
            onClick = onCamera,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 20.dp),
        )
    }
}

@Composable
private fun EmptyState(modifier: Modifier) {
    Column(modifier.padding(40.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(painterResource(R.drawable.ic_clock), null, tint = MomentoColors.Mist, modifier = Modifier.size(28.dp))
        Spacer(Modifier.height(14.dp))
        Text(stringResource(R.string.momento_empty_title), color = MomentoColors.Porcelain, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        Text(stringResource(R.string.momento_empty_body), color = MomentoColors.Mist, fontSize = 14.sp)
    }
}
