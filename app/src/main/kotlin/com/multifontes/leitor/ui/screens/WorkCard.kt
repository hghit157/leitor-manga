package com.multifontes.leitor.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.multifontes.leitor.model.SourceId
import com.multifontes.leitor.model.Work
import com.multifontes.leitor.ui.theme.Surface
import com.multifontes.leitor.ui.theme.SurfaceVariant
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Data em pt-BR, formato dd/MM/yyyy. */
internal fun formatDateBr(millis: Long): String {
    if (millis <= 0L) return ""
    return SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR")).format(Date(millis))
}

/**
 * Card vertical de obra: capa 2:3 com gradiente e título abaixo.
 * Reaproveitado por Início, Busca, Biblioteca e Anime.
 * @param badgeText selo por cima da capa (1.3.2, ex. "Cap. 52" ou "352 caps");
 *  null = sem selo. @param onLongClick toque longo opcional (Biblioteca:
 *  atribuir categoria); null = só o toque normal.
 *  Selo da fonte (1.3.6): chip discreto com o nome da fonte no canto
 *  inferior da capa, igual em todas as telas que usam o cartão.
 */
@Composable
fun WorkCard(
    work: Work,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeText: String? = null,
    onLongClick: (() -> Unit)? = null
) {
    val clickModifier = if (onLongClick != null) {
        Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
    } else {
        Modifier.clickable(onClick = onClick)
    }
    Column(modifier = modifier.then(clickModifier)) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
        ) {
            Box {
                AsyncImage(
                    model = work.coverUrl,
                    contentDescription = "Capa de ${work.title}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .background(SurfaceVariant)
                )
                // Gradiente na base da capa para o título respirar sobre a imagem.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color(0xB30D0D17))
                            )
                        )
                )
                if (work.status.isNotBlank()) {
                    Text(
                        text = work.status,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xCC8B5CF6))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                // Selo de progresso/total por cima da capa (1.3.2): fica no
                // canto oposto ao selo de estado, para não tapar nenhum dos dois.
                if (!badgeText.isNullOrBlank()) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xCC0D0D17))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                // Selo da fonte (1.3.6): canto inferior da capa, sobre o gradiente.
                Text(
                    text = sourceDisplayName(work.source),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xCC0D0D17))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = work.title,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** Nome de exibição da fonte (ex.: MangaFlix, AnimeFire). O `else` cobre
 *  fontes removidas que ainda existam no enum — nunca referencia nenhuma. */
private fun sourceDisplayName(source: SourceId): String = when (source) {
    SourceId.MANGAFLIX -> "MangaFlix"
    SourceId.MANHASTRO -> "Manhastro"
    SourceId.VEGITOONS -> "Vegitoons"
    SourceId.IMPERIO_BRITANNIA -> "Império"
    SourceId.MANGAFIRE -> "MangaFire"
    SourceId.GOLDENMANGA -> "GoldenManga"
    SourceId.ANIMEFIRE -> "AnimeFire"
    else -> source.name
}

/** Título de secção com "ver mais" opcional. */
@Composable
fun SectionHeader(
    title: String,
    onSeeMore: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.weight(1f)
        )
        if (onSeeMore != null) {
            TextButton(onClick = onSeeMore) {
                Text("Ver mais")
                Icon(Icons.Filled.ChevronRight, contentDescription = null)
            }
        }
    }
}
