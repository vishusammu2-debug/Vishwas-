package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.view.KeyEvent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.MarketCoin
import com.example.data.UiState
import com.example.data.WatchlistItemDoc
import com.example.market.EducationalIndicators
import com.example.ui.components.NuetronGlassCard
import com.example.ui.components.NuetronOutlinedButton
import com.example.ui.components.NuetronPrimaryButton
import com.example.ui.components.SectionTitle
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IcyCyan
import com.example.ui.theme.MetallicSilver
import com.example.ui.theme.SilverMuted
import com.example.viewmodel.NuetronViewModel
import java.util.Locale

@Composable
fun MediaSection() {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        NuetronGlassCard {
            SectionTitle(
                title = "YouTube & Media Discovery",
                subtitle = "Officially supported Android search & media playback controls"
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search YouTube videos or topics...", color = SilverMuted) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = IcyCyan,
                    unfocusedBorderColor = GlassBorder,
                    focusedTextColor = MetallicSilver,
                    unfocusedTextColor = MetallicSilver
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("youtube_search_input")
            )
            Spacer(modifier = Modifier.height(10.dp))
            NuetronPrimaryButton(
                text = "Search on YouTube",
                onClick = {
                    val q = query.trim().ifBlank { "AI technology news" }
                    val intent = Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse("https://www.youtube.com/results?search_query=${Uri.encode(q)}")
                    )
                    context.startActivity(intent)
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "youtube_search_btn"
            )
        }

        NuetronGlassCard {
            Text(
                text = "Active Device Media Controls",
                style = MaterialTheme.typography.titleMedium,
                color = MetallicSilver
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Dispatches standard Android AudioManager media key events to your active music or video player.",
                style = MaterialTheme.typography.bodyMedium,
                color = SilverMuted
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                IconButton(onClick = { sendMediaKey(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS) }) {
                    Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous track", tint = MetallicSilver)
                }
                IconButton(onClick = { sendMediaKey(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) }) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = "Play or Pause", tint = IcyCyan)
                }
                IconButton(onClick = { sendMediaKey(context, KeyEvent.KEYCODE_MEDIA_NEXT) }) {
                    Icon(Icons.Filled.SkipNext, contentDescription = "Next track", tint = MetallicSilver)
                }
            }
        }
    }
}

private fun sendMediaKey(context: Context, keyCode: Int) {
    val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
    am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
}

@Composable
fun TradingEducationSection(
    marketState: UiState<List<MarketCoin>>,
    watchlistState: UiState<List<WatchlistItemDoc>>,
    viewModel: NuetronViewModel
) {
    LaunchedEffect(Unit) {
        if (marketState is UiState.Loading) {
            viewModel.refreshMarkets()
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        NuetronGlassCard(borderColor = AmberWarning.copy(alpha = 0.6f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionTitle(
                    title = "Trading & Market Education",
                    subtitle = "Timestamped public INR prices • Paper trading only"
                )
                IconButton(
                    onClick = { viewModel.refreshMarkets() },
                    modifier = Modifier.testTag("refresh_markets_btn")
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh prices", tint = IcyCyan)
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Risk Disclosure: Educational market data and paper trading only. NUETRON never executes real financial trades or guarantees returns.",
                style = MaterialTheme.typography.bodyMedium,
                color = AmberWarning
            )
        }

        when (marketState) {
            is UiState.Loading -> {
                NuetronGlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(color = IcyCyan)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Fetching live timestamped INR market prices...", color = MetallicSilver)
                    }
                }
            }
            is UiState.Error -> {
                NuetronGlassCard(borderColor = CrimsonError) {
                    Text(text = marketState.message, color = CrimsonError)
                    Spacer(modifier = Modifier.height(8.dp))
                    NuetronOutlinedButton(text = "Retry", onClick = { viewModel.refreshMarkets() })
                }
            }
            is UiState.Success -> {
                marketState.data.forEach { coin ->
                    val sma7 = EducationalIndicators.computeSma(coin.sparkline, 7)
                    val rsi14 = EducationalIndicators.computeRsi(coin.sparkline, 14)
                    val positive = coin.priceChange24hPct >= 0.0

                    NuetronGlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "${coin.name} (${coin.symbol})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MetallicSilver
                                )
                                Text(
                                    text = "Updated: ${coin.lastUpdatedIso.take(19)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SilverMuted
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = String.format(Locale.US, "₹%,.2f", coin.currentPriceInr),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MetallicSilver
                                )
                                Text(
                                    text = String.format(Locale.US, "%+.2f%% (24h)", coin.priceChange24hPct),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (positive) EmeraldSuccess else CrimsonError
                                )
                            }
                        }

                        if (coin.sparkline.size >= 2) {
                            Spacer(modifier = Modifier.height(10.dp))
                            SparklineChart(
                                points = coin.sparkline,
                                lineColor = if (positive) EmeraldSuccess else CrimsonError,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = buildString {
                                append("24h Low/High: ₹${String.format(Locale.US, "%,.0f", coin.low24hInr)} - ₹${String.format(Locale.US, "%,.0f", coin.high24hInr)}\n")
                                append("Indicators: ")
                                append(if (sma7 != null) String.format(Locale.US, "SMA(7) ₹%,.0f", sma7) else "SMA(7) --")
                                append("  •  ")
                                append(if (rsi14 != null) String.format(Locale.US, "RSI(14) %.1f", rsi14) else "RSI(14) --")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = IcyCyan
                        )

                        Spacer(modifier = Modifier.height(10.dp))
                        NuetronOutlinedButton(
                            text = "Paper Trade +1 Unit (Sim)",
                            onClick = { viewModel.addPaperTrade(coin, 1.0) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Learning Materials Card
        NuetronGlassCard {
            Text("Financial & Indicator Learning Guide", style = MaterialTheme.typography.titleMedium, color = MetallicSilver)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "• SMA(7) (Simple Moving Average): Average of the last 7 chart points; helps identify short-term trend direction.\n" +
                    "• RSI(14) (Relative Strength Index): Momentum oscillator (0–100). Values above 70 may indicate overbought conditions; below 30 may indicate oversold.\n" +
                    "• Risk Management: Never risk capital you cannot afford to lose. Paper trading simulates entries without real money.",
                style = MaterialTheme.typography.bodyMedium,
                color = SilverMuted
            )
        }

        // Paper Trading Watchlist
        NuetronGlassCard {
            Text("Saved Paper Positions & Watchlist", style = MaterialTheme.typography.titleMedium, color = MetallicSilver)
            Spacer(modifier = Modifier.height(8.dp))
            when (watchlistState) {
                is UiState.Success -> {
                    if (watchlistState.data.isEmpty()) {
                        Text("No paper positions recorded yet.", color = SilverMuted, style = MaterialTheme.typography.bodyMedium)
                    } else {
                        watchlistState.data.forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("${item.symbol} (${item.quantity} sim)", color = MetallicSilver, style = MaterialTheme.typography.titleMedium)
                                    Text(String.format(Locale.US, "Entry: ₹%,.2f", item.entryPriceInr), color = SilverMuted, style = MaterialTheme.typography.labelSmall)
                                }
                                IconButton(onClick = { viewModel.removeWatchlistItem(item.id) }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove watchlist item", tint = SilverMuted)
                                }
                            }
                        }
                    }
                }
                is UiState.Error -> Text(watchlistState.message, color = CrimsonError)
                UiState.Loading -> Text("Loading watchlist...", color = SilverMuted)
            }
        }
    }
}

@Composable
private fun SparklineChart(
    points: List<Double>,
    lineColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val min = points.minOrNull() ?: 0.0
        val max = points.maxOrNull() ?: 1.0
        val span = (max - min).takeIf { it > 0.0 } ?: 1.0
        val path = Path()
        points.forEachIndexed { idx, value ->
            val x = (idx.toFloat() / (points.size - 1).coerceAtLeast(1)) * size.width
            val y = size.height - (((value - min) / span).toFloat() * size.height)
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )
        drawLine(
            color = GlassBorder,
            start = Offset(0f, size.height),
            end = Offset(size.width, size.height),
            strokeWidth = 1.dp.toPx()
        )
    }
}
