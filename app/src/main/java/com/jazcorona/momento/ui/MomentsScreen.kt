package com.jazcorona.momento.ui

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.jazcorona.momento.MomentoApp
import com.jazcorona.momento.R
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.launch

@Composable
fun MomentsScreen(app: MomentoApp, onOpen: (Long) -> Unit, onCamera: () -> Unit) {
    val repo = app.repository
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val now = rememberNow()
    val all by remember { repo.observeActive(System.currentTimeMillis()) }.collectAsState(initial = null)
    val moments = all?.filter { it.expiresAt > now }

    Column(Modifier.fillMaxSize().background(MomentoColors.Ink).statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.momento_gallery_title), color = MomentoColors.Text, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            // Solo para la prueba de 7 días: exporta los eventos locales como CSV.
            Text(
                "Exportar datos",
                color = MomentoColors.TextMuted,
                fontSize = 13.sp,
                modifier = Modifier.clickable {
                    scope.launch {
                        val csv = repo.events.toCsv()
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "Momento - eventos")
                            putExtra(Intent.EXTRA_TEXT, csv)
                        }
                        context.startActivity(Intent.createChooser(send, "Exportar eventos"))
                    }
                }.padding(8.dp),
            )
        }

        Box(Modifier.weight(1f)) {
            when {
                moments == null -> Unit
                moments.isEmpty() -> EmptyState(Modifier.align(Alignment.Center))
                else -> LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    items(moments, key = { it.id }) { m ->
                        Box(Modifier.aspectRatio(1f).clickable { onOpen(m.id) }) {
                            AsyncImage(
                                model = repo.fileOf(m),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Text(
                                remainingShort(m.expiresAt, now),
                                color = urgencyColor(m.expiresAt, now),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(6.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.Black.copy(alpha = 0.55f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }
        }

        Box(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                stringResource(R.string.momento_empty_action),
                color = MomentoColors.Pine,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(MomentoColors.Lime)
                    .clickable(onClick = onCamera)
                    .padding(horizontal = 28.dp, vertical = 12.dp),
            )
        }
    }
}

@Composable
private fun EmptyState(modifier: Modifier) {
    Column(modifier.padding(40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(R.string.momento_empty_title), color = MomentoColors.Text, fontSize = 16.sp)
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.momento_empty_body),
            color = MomentoColors.TextMuted,
            fontSize = 14.sp,
        )
    }
}
