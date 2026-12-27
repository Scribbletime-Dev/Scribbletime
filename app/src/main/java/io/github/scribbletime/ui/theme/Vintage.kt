package io.github.scribbletime.ui.theme

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.res.painterResource
import io.github.scribbletime.R
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.ImageBitmap

/** A tiling brush with the fine paper grain for the current light/dark mode. */
@Composable
fun rememberGrainBrush(): ShaderBrush {
    val image = ImageBitmap.imageResource(LocalVintage.current.grain)
    return remember(image) { ShaderBrush(ImageShader(image, TileMode.Repeated, TileMode.Repeated)) }
}

/** Beige paper with fine grain. */
@Composable
fun Modifier.paper(color: Color = LocalVintage.current.paper): Modifier {
    val grain = rememberGrainBrush()
    return this.drawBehind {
        drawRect(color)
        drawRect(grain)
    }
}

/**
 * Light linen bar (top bar, tab bar) with grain and a thin gold double line
 * on the side that faces the page.
 */
@Composable
fun Modifier.linenBar(lineAtBottom: Boolean): Modifier {
    val v = LocalVintage.current
    val grain = rememberGrainBrush()
    return this.drawBehind {
        drawRect(Brush.verticalGradient(listOf(v.barTop, v.barBottom)))
        drawRect(grain)
        val w = 1.dp.toPx()
        val gap = 2.dp.toPx()
        val y1 = if (lineAtBottom) size.height - w / 2 else w / 2
        val y2 = if (lineAtBottom) y1 - gap - w else y1 + gap + w
        drawLine(v.gold, Offset(0f, y1), Offset(size.width, y1), w)
        drawLine(v.gold, Offset(0f, y2), Offset(size.width, y2), w)
    }
}

/** Dashed separator under a passage, like a hand-ruled line. */
@Composable
fun Modifier.dashedBottom(): Modifier {
    val line = LocalVintage.current.line
    return this.drawBehind {
        val w = 1.dp.toPx()
        drawLine(
            line,
            Offset(0f, size.height - w / 2),
            Offset(size.width, size.height - w / 2),
            w,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx())),
        )
    }
}

/** Top app bar on linen, with the gold double line underneath. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VintageTopBar(
    title: @Composable () -> Unit,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    /** Main tabs: logo and "Scribbletime" on the left, the page title on the right. */
    showLogo: Boolean = false,
) {
    val v = LocalVintage.current
    TopAppBar(
        title = {
            if (showLogo) {
                Box(Modifier.fillMaxWidth().padding(end = 8.dp), contentAlignment = Alignment.CenterEnd) { title() }
            } else {
                title()
            }
        },
        navigationIcon = {
            if (showLogo) {
                Row(Modifier.padding(start = 12.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painterResource(R.drawable.logo_mark),
                        contentDescription = null,
                        // Raised a little: the rays make the drawing look low when centred.
                        modifier = Modifier.offset(y = (-4).dp).height(34.dp),
                    )
                    Text(
                        stringResource(R.string.app_name),
                        fontFamily = BrandFont,
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }
            } else {
                navigationIcon()
            }
        },
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent,
            scrolledContainerColor = Color.Transparent,
            titleContentColor = v.gold,
            navigationIconContentColor = v.gold,
            actionIconContentColor = v.gold,
        ),
        modifier = Modifier.linenBar(lineAtBottom = true),
    )
}
