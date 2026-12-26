package io.github.shiaho777.logsleuth.sample

import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.shiaho777.logsleuth.sdk.Sleuth
import kotlin.concurrent.thread
import ui.feice.mochi.basic.MochiButton
import ui.feice.mochi.basic.MochiButtonDefaults
import ui.feice.mochi.basic.MochiButtonStyle
import ui.feice.mochi.basic.MochiSurface
import ui.feice.mochi.basic.MochiToastHost
import ui.feice.mochi.basic.Text
import ui.feice.mochi.basic.rememberMochiToastState
import ui.feice.mochi.effect.overscroll.MochiScrollDefaults
import ui.feice.mochi.effect.overscroll.ProvideMochiOverscroll
import ui.feice.mochi.material3.MochiMaterialTheme
import ui.feice.mochi.theme.MochiMaterials

class MainActivity : ComponentActivity() {

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.i("SampleApp", "MainActivity created")
        enableEdgeToEdge()
        setContent {
            val dark = isSystemInDarkTheme()
            val colors = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (dark) dynamicDarkColorScheme(this) else dynamicLightColorScheme(this)
            } else {
                if (dark) darkColorScheme() else lightColorScheme()
            }
            MaterialExpressiveTheme(colorScheme = colors) {
                MochiMaterialTheme(dark = dark, useMochiControls = true, materials = MochiMaterials(bar = null, scrollEdge = null)) {
                    ProvideMochiOverscroll {
                        SampleScreen(
                            onWriteLogs = {
                                repeat(50) { i ->
                                    Log.i("SampleApp", "test log line #$i (token=secret-$i should be redacted)")
                                }
                                Sleuth.log("SampleApp", "breadcrumb: wrote 50 test lines")
                            },
                            onCrash = {
                                thread {
                                    throw RuntimeException("Sample crash from background thread")
                                }
                            },
                            onAnr = {
                                Thread.sleep(8_000)
                            },
                            onShare = { Sleuth.shareLogs(this) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SampleScreen(
    onWriteLogs: () -> Unit,
    onCrash: () -> Unit,
    onAnr: () -> Unit,
    onShare: () -> Unit,
) {
    val toast = rememberMochiToastState()
    val written = stringResource(R.string.logs_written)
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    MochiSurface(Modifier.fillMaxSize(), shape = RectangleShape, color = colors.surfaceContainer) {
        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.Center) {
            val wide = maxWidth >= 660.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)
            val gap = if (maxWidth < 360.dp) 12.dp else 16.dp
            FlowRow(
                modifier = Modifier.widthIn(max = if (wide) 920.dp else 540.dp).fillMaxWidth()
                    .verticalScroll(rememberScrollState(), flingBehavior = MochiScrollDefaults.flingBehavior())
                    .padding(if (maxWidth < 360.dp) 16.dp else 24.dp),
                maxItemsInEachRow = if (wide) 2 else 1,
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalArrangement = Arrangement.spacedBy(gap),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(gap)) {
                    Text(stringResource(R.string.sample_title), style = type.headlineMedium)
                    Text(stringResource(R.string.sample_intro), style = type.bodyLarge, color = colors.onSurfaceVariant)
                    MochiButton(
                        onClick = {
                            onWriteLogs()
                            toast.show(written)
                        },
                        style = MochiButtonStyle.Filled,
                        modifier = Modifier.fillMaxWidth(),
                        minHeight = 48.dp,
                    ) { Text(stringResource(R.string.write_logs)) }
                    MochiButton(onClick = onShare, style = MochiButtonStyle.Tonal, modifier = Modifier.fillMaxWidth(), minHeight = 48.dp) {
                        Text(stringResource(R.string.share_logs))
                    }
                }
                MochiSurface(modifier = Modifier.weight(1f), shape = MaterialTheme.shapes.extraLarge, color = colors.surface) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(stringResource(R.string.failure_title), style = type.titleMedium)
                        Text(stringResource(R.string.failure_hint), style = type.bodyMedium, color = colors.onSurfaceVariant)
                        FailureButton(stringResource(R.string.crash), onCrash)
                        FailureButton(stringResource(R.string.freeze), onAnr)
                    }
                }
            }
        }
        MochiToastHost(state = toast)
    }
}

@Composable
private fun FailureButton(label: String, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    MochiButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        style = MochiButtonStyle.Tonal,
        colors = MochiButtonDefaults.colors(MochiButtonStyle.Tonal).copy(
            container = colors.errorContainer,
            content = colors.onErrorContainer,
        ),
        minHeight = 48.dp,
    ) { Text(label) }
}
