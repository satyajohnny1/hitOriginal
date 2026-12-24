package com.hitandfut.producer.hub

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max

/** Cinema palette shared with the wireframes (gold accent on deep navy). */
object HC {
    val Ink = Color(0xFF0B0F14); val Panel = Color(0xFF151B23); val Panel2 = Color(0xFF1D2530); val Line = Color(0xFF2C3644)
    val Txt = Color(0xFFE9EEF5); val Mut = Color(0xFF93A1B3); val Gold = Color(0xFFF6B93B); val Teal = Color(0xFF2DD4BF); val Red = Color(0xFFEF5350)
    val Green = Color(0xFF4ADE80); val Blue = Color(0xFF60A5FA); val Violet = Color(0xFFA78BFA); val Orange = Color(0xFFFB923C)
    val series = listOf(Gold, Teal, Violet, Blue, Red, Green, Orange)
}

@Composable fun HubTheme(content: @Composable () -> Unit) = MaterialTheme(
    colorScheme = darkColorScheme(primary = HC.Gold, onPrimary = Color(0xFF1B1200), background = HC.Ink, surface = HC.Panel, onSurface = HC.Txt, onBackground = HC.Txt, secondary = HC.Teal), content = content)

@Composable fun T(text: String, size: Int = 11, color: Color = HC.Txt, bold: Boolean = false, modifier: Modifier = Modifier, align: TextAlign? = null, maxLines: Int = Int.MAX_VALUE) =
    Text(text, modifier, color = color, fontSize = size.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, textAlign = align, maxLines = maxLines, overflow = TextOverflow.Ellipsis, lineHeight = (size + 4).sp)

@Composable fun Panel(modifier: Modifier = Modifier, title: String? = null, content: @Composable ColumnScope.() -> Unit) =
    Surface(modifier, shape = RoundedCornerShape(12.dp), color = HC.Panel, border = BorderStroke(1.dp, HC.Line)) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) { if (title != null) T(title.uppercase(), 9, HC.Mut, true); content() }
    }

@Composable fun Kpi(label: String, value: String, color: Color = HC.Txt, modifier: Modifier = Modifier, sub: String? = null) =
    Panel(modifier) { T(label, 9, HC.Mut); T(value, 20, color, true, maxLines = 1); if (sub != null) T(sub, 9, HC.Mut) }

@Composable fun Chip(text: String, selected: Boolean = false, onClick: () -> Unit = {}) =
    Box(Modifier.clip(RoundedCornerShape(50)).background(if (selected) HC.Gold else HC.Panel2).border(1.dp, if (selected) HC.Gold else HC.Line, RoundedCornerShape(50)).clickable(onClick = onClick).padding(horizontal = 9.dp, vertical = 4.dp)) {
        T(text, 10, if (selected) Color(0xFF1B1200) else HC.Txt, selected)
    }

@Composable fun Seg(options: List<String>, selected: Int, onSelect: (Int) -> Unit) = Row(Modifier.clip(RoundedCornerShape(8.dp)).border(1.dp, HC.Line, RoundedCornerShape(8.dp))) {
    options.forEachIndexed { i, o -> Box(Modifier.background(if (i == selected) Color(0xFF27405A) else Color.Transparent).clickable { onSelect(i) }.padding(horizontal = 9.dp, vertical = 5.dp)) { T(o, 10, if (i == selected) Color.White else HC.Mut, i == selected) } }
}

@Composable fun Btn(text: String, primary: Boolean = true, enabled: Boolean = true, onClick: () -> Unit) =
    Box(Modifier.clip(RoundedCornerShape(8.dp)).background(if (!enabled) HC.Panel2 else if (primary) HC.Gold else Color(0x24FFFFFF)).border(1.dp, if (primary && enabled) HC.Gold else HC.Line, RoundedCornerShape(8.dp))
        .clickable(enabled = enabled, onClick = onClick).padding(horizontal = 12.dp, vertical = 6.dp)) { T(text, 11, if (!enabled) HC.Mut else if (primary) Color(0xFF1B1200) else HC.Txt, true) }

@Composable fun Meter(progress: Float, modifier: Modifier = Modifier, color: Color = HC.Teal) =
    Box(modifier.height(8.dp).clip(RoundedCornerShape(50)).background(Color(0x24FFFFFF))) { Box(Modifier.fillMaxHeight().fillMaxWidth(progress.coerceIn(0f, 1f)).background(color)) }

@Composable fun Stars(rating: Double, size: Int = 12) = T("★".repeat(Math.round(rating).toInt().coerceIn(0, 5)) + "☆".repeat(5 - Math.round(rating).toInt().coerceIn(0, 5)), size, HC.Gold)

@Composable fun TableHeader(cols: List<Pair<String, Float>>) = Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) { cols.forEach { (t, w) -> T(t, 9, HC.Mut, true, Modifier.weight(w)) } }

@Composable fun TableRow(cells: List<String>, weights: List<Float>, colors: List<Color?> = emptyList(), selected: Boolean = false, onClick: (() -> Unit)? = null) =
    Row(Modifier.fillMaxWidth().background(if (selected) Color(0xFF20344A) else Color.Transparent).let { if (onClick != null) it.clickable(onClick = onClick) else it }.padding(vertical = 4.dp, horizontal = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        cells.forEachIndexed { i, c -> T(c, 10, colors.getOrNull(i) ?: HC.Txt, false, Modifier.weight(weights[i]), maxLines = 1) }
    }

@Composable fun Divider() = Box(Modifier.fillMaxWidth().height(1.dp).background(HC.Line))

private fun hashColor(s: String, light: Boolean): Color { val h = (s.hashCode() and 0x7fffffff) % 360; return Color.hsv(h.toFloat(), if (light) 0.55f else 0.7f, if (light) 0.95f else 0.45f) }

/** Generated poster thumbnail (stands in for the Unity poster composer output until Phase 10). */
@Composable fun PosterThumb(title: String, genre: String, verdict: String?, w: Dp = 56.dp, h: Dp = 84.dp) = Box(Modifier.size(w, h).clip(RoundedCornerShape(4.dp))) {
    Canvas(Modifier.fillMaxSize()) { drawRect(Brush.verticalGradient(listOf(hashColor(genre, true), hashColor(title, false)))); drawCircle(Color(0x55FFFFFF), radius = size.width * 0.22f, center = Offset(size.width / 2, size.height * 0.34f)) }
    Column(Modifier.align(Alignment.BottomCenter).padding(3.dp), horizontalAlignment = Alignment.CenterHorizontally) { T(title.uppercase(), 8, Color.White, true, align = TextAlign.Center, maxLines = 2); if (verdict != null) T(verdict, 6, Color(0xFFFFE08A), true, maxLines = 1) }
}

// ------------------------------------------------------------------------------------------------ charts (Canvas, no dependency)
@Composable fun LineChart(values: List<Float>, modifier: Modifier = Modifier, color: Color = HC.Teal, fill: Boolean = true) {
    Canvas(modifier.fillMaxWidth().height(80.dp)) {
        if (values.size < 2) return@Canvas
        val lo = minOf(0f, values.min()); val hi = max(values.max(), lo + 1e-6f); val span = hi - lo
        for (g in 0..3) { val y = size.height * g / 3f; drawLine(HC.Line, Offset(0f, y), Offset(size.width, y), 1f) }
        val pts = values.mapIndexed { i, v -> Offset(i * size.width / (values.size - 1), size.height - (v - lo) / span * (size.height - 4f) - 2f) }
        val p = Path().apply { moveTo(pts[0].x, pts[0].y); pts.drop(1).forEach { lineTo(it.x, it.y) } }
        if (fill) { val f = Path().apply { addPath(p); lineTo(size.width, size.height); lineTo(0f, size.height); close() }; drawPath(f, color.copy(alpha = 0.22f)) }
        drawPath(p, color, style = Stroke(width = 3f, cap = StrokeCap.Round))
    }
}

@Composable fun StepChart(values: List<Float>, modifier: Modifier = Modifier, color: Color = HC.Violet) {
    Canvas(modifier.fillMaxWidth().height(80.dp)) {
        if (values.isEmpty()) return@Canvas
        val hi = max(values.max(), 1e-6f); val stepW = size.width / values.size
        val p = Path(); values.forEachIndexed { i, v -> val y = size.height - v / hi * (size.height - 4f) - 2f; if (i == 0) p.moveTo(0f, y) else p.lineTo(i * stepW, y); p.lineTo((i + 1) * stepW, y) }
        drawPath(p, color, style = Stroke(width = 3f))
    }
}

@Composable fun BarChart(values: List<Float>, labels: List<String>, colors: List<Color>, modifier: Modifier = Modifier, height: Dp = 70.dp) = Column(modifier) {
    Canvas(Modifier.fillMaxWidth().height(height)) {
        val hi = max(values.maxOrNull() ?: 0f, 1e-6f); val gap = 4f; val bw = (size.width - gap * (values.size + 1)) / max(values.size, 1)
        values.forEachIndexed { i, v -> val bh = max(2f, v / hi * (size.height - 4f)); drawRect(colors[i % colors.size], Offset(gap + i * (bw + gap), size.height - bh), Size(bw, bh)) }
    }
    Row(Modifier.fillMaxWidth()) { labels.forEach { T(it, 8, HC.Mut, modifier = Modifier.weight(1f), align = TextAlign.Center, maxLines = 1) } }
}

@Composable fun Donut(parts: List<Pair<Float, Color>>, center: String, size: Dp = 70.dp) = Box(Modifier.size(size), contentAlignment = Alignment.Center) {
    Canvas(Modifier.fillMaxSize()) {
        val total = max(parts.sumOf { it.first.toDouble() }.toFloat(), 1e-6f); var start = -90f; val sw = this.size.minDimension * 0.14f
        parts.forEach { (v, c) -> val sweep = v / total * 360f; drawArc(c, start, sweep, false, Offset(sw / 2, sw / 2), Size(this.size.width - sw, this.size.height - sw), style = Stroke(sw)); start += sweep }
    }
    T(center, 12, HC.Txt, true)
}
