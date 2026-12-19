package pro.drsdgdbye.trackinn.ui.theme

import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pro.drsdgdbye.trackinn.R

internal val PageInset = 16.dp
internal val CardGap = 8.dp

@Composable
internal fun Modifier.cardSurface() = clip(MaterialTheme.shapes.medium)
    .background(MaterialTheme.colorScheme.surfaceContainer)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SectionBar(title: String, onSettings: () -> Unit, action: @Composable () -> Unit) {
    TopAppBar(
        title = { Text(title, style = MaterialTheme.typography.headlineSmall) },
        actions = {
            action()
            IconButton(onClick = onSettings, modifier = Modifier.testTag("nav.settings")) {
                Icon(Icons.Outlined.Settings, stringResource(R.string.settings))
            }
        }
    )
}

internal fun Modifier.paletteBackground(palette: TrackinnPalette) = background(palette.gradient).drawBehind {
    val radius = minOf(30.dp.toPx(), size.height / 4)
    val center = Offset(size.width - radius - 20.dp.toPx(), size.height / 2)
    for (r in 0..6) drawCircle(Color.White.copy(alpha = .14f), radius * (1 + r * .4f), center, style = Stroke(1.dp.toPx()))
}

@Composable
internal fun SummaryCard(label: String, value: String, icon: ImageVector, detail: String? = null, progress: Float? = null) {
    Box(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large)
        .paletteBackground(LocalPalette.current)) {
        Row(Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(label, color = Color.White, style = MaterialTheme.typography.bodyMedium)
                Text(value, color = Color.White, fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold)
                if (progress != null) {
                    LinearProgressIndicator(
                        progress = { progress.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().padding(end = PageInset, top = CardGap, bottom = 4.dp).height(6.dp),
                        color = Color.White, trackColor = Color.White.copy(alpha = .25f),
                        gapSize = 0.dp, drawStopIndicator = {}
                    )
                }
                if (detail != null) Text(detail, color = Color.White, style = MaterialTheme.typography.bodyMedium)
            }
            Box(Modifier.size(60.dp).background(Color.White.copy(alpha = .14f), CircleShape), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = Color.White, modifier = Modifier.size(32.dp))
            }
        }
    }
}

@Composable
internal fun EditorBottomBar(label: String, tag: String, enabled: Boolean = true, add: Boolean = false,
                             failed: Boolean = false, onClick: () -> Unit) {
    Column(Modifier.navigationBarsPadding().padding(horizontal = PageInset, vertical = CardGap)) {
        if (failed) Text(stringResource(R.string.food_error), color = MaterialTheme.colorScheme.error)
        Button(onClick, Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag(tag), enabled = enabled, shape = MaterialTheme.shapes.medium) {
            if (add) {
                Icon(Icons.Outlined.Add, null)
                Spacer(Modifier.width(CardGap))
            }
            Text(label, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
internal fun EmptyHint(text: String) {
    Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth().cardSurface().padding(PageInset))
}
