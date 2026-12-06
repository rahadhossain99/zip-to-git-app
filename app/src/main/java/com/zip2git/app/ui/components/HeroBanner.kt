package com.zip2git.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.zip2git.app.ui.theme.AccentBlue
import com.zip2git.app.ui.theme.HeroBlueBottom
import com.zip2git.app.ui.theme.HeroBlueTop
import com.zip2git.app.viewmodel.Zip2GitUiState

@Composable
fun HeroBanner(state: Zip2GitUiState) {
    val steps = listOf("টোকেন", "রিপো", "জিপ", "README", "পুশ")
    val fraction = when (state.activeStep) {
        1 -> 0.14f
        2 -> 0.36f
        3 -> 0.58f
        4 -> 0.80f
        else -> 1f
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(HeroBlueTop, HeroBlueBottom)))
            .padding(horizontal = 16.dp, vertical = 16.dp)
    ) {
        // Subtle large star watermark on top-right (matching reference banner)
        Icon(
            imageVector = Icons.Outlined.StarBorder,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.16f),
            modifier = Modifier
                .size(148.dp)
                .align(Alignment.TopEnd)
                .offset(x = 20.dp, y = (-14).dp)
        )

        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(2.dp, Color.White.copy(alpha = 0.9f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (state.user != null && state.user.avatarUrl.isNotEmpty()) {
                        AsyncImage(
                            model = state.user.avatarUrl,
                            contentDescription = "Avatar",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(
                            text = "Z2G",
                            color = AccentBlue,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }

                Column {
                    Text(
                        text = state.user?.name ?: "GitHub সংযুক্ত করুন",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = if (state.user != null) {
                            "@${state.user.login} • ${state.repos.size}টি রিপোজিটরি"
                        } else {
                            "সেটিংসে একবার টোকেন দিলেই অটো লগইন হবে"
                        },
                        color = Color.White.copy(alpha = 0.92f),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Text(
                text = when {
                    state.lastPushResult != null -> "আপলোড সম্পন্ন!"
                    state.isPushing -> state.progressLabel
                    state.isConnected -> "আপলোডের জন্য প্রস্তুত"
                    else -> "Zip2Git Sync"
                },
                color = Color.White,
                style = MaterialTheme.typography.headlineSmall
            )

            Spacer(Modifier.height(14.dp))

            // 5-Step Progress Track
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(AccentBlue.copy(alpha = 0.25f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(Color.White)
                )
            }

            Spacer(Modifier.height(7.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                steps.forEachIndexed { idx, label ->
                    val done = idx + 1 <= state.activeStep
                    Text(
                        text = label,
                        modifier = Modifier.weight(1f),
                        textAlign = when (idx) {
                            0 -> TextAlign.Start
                            steps.lastIndex -> TextAlign.End
                            else -> TextAlign.Center
                        },
                        color = if (done) Color.White else Color.White.copy(alpha = 0.72f),
                        fontWeight = if (done) FontWeight.Bold else FontWeight.Normal,
                        fontSize = 11.5.sp
                    )
                }
            }
        }
    }
}
