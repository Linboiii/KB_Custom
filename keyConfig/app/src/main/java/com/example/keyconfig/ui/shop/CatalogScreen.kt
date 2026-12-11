package com.example.keyconfig.ui.shop

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.keyconfig.data.remote.PartDto
import com.example.keyconfig.parseHex
import com.example.keyconfig.ui.common.GlowButton
import com.example.keyconfig.ui.common.MonoBadge
import com.example.keyconfig.ui.common.studioFieldColors
import com.example.keyconfig.ui.theme.KC
import java.util.Locale

private val CATEGORIES = listOf(null to "All", "PCB" to "PCB", "SWITCH" to "Switch", "KEYCAP" to "Keycap", "CASE" to "Case")

fun money(v: Double): String = String.format(Locale.US, "$%.2f", v)

private fun PartDto.accent(): Color {
    val raw = Color(parseHex(accentHex) ?: 0xFF5CE1FF.toInt())
    return if (raw.luminance() < 0.08f) lerp(raw, Color(0xFF9AA4B4), 0.55f) else raw
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogScreen(vm: CatalogViewModel, onTryOnBoard: (PartDto) -> Unit) {
    val snackbar = remember { SnackbarHostState() }
    var showCart by remember { mutableStateOf(false) }
    var details by remember { mutableStateOf<PartDto?>(null) }

    LaunchedEffect(vm) { vm.messages.collect { snackbar.showSnackbar(it) } }
    LaunchedEffect(Unit) { vm.loadCart() }

    Scaffold(
        containerColor = KC.Obsidian,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = { StoreHeader(cartCount = vm.cart.itemsCount, onCart = { vm.loadCart(); showCart = true }) }
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            OutlinedTextField(
                value = vm.search,
                onValueChange = vm::changeSearch,
                singleLine = true,
                leadingIcon = { Text("⌕", color = KC.TextMid, fontSize = 18.sp) },
                placeholder = { Text("Search parts, brands…", color = KC.TextLo) },
                colors = studioFieldColors(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp)
            )
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CATEGORIES.forEach { (value, label) ->
                    CategoryChip(label, selected = vm.category == value) { vm.selectCategory(value) }
                }
            }
            when {
                !vm.hasLoaded && vm.loadError == null -> CenterBlock {
                    CircularProgressIndicator(color = KC.Cyan, strokeWidth = 2.dp, modifier = Modifier.size(28.dp))
                    Text("LOADING CATALOG", fontFamily = KC.Mono, fontSize = 11.sp, letterSpacing = 2.sp, color = KC.TextMid)
                }
                vm.loadError != null -> CenterBlock {
                    MonoBadge("LINK ERROR", color = KC.Danger, accent = KC.Danger)
                    Text(vm.loadError.orEmpty(), textAlign = TextAlign.Center, color = KC.TextMid)
                    GlowButton("Retry", vm::loadParts, loading = vm.loading, loadingText = "Retrying")
                }
                vm.parts.isEmpty() -> CenterBlock {
                    Text("No parts match", style = MaterialTheme.typography.titleMedium, color = KC.TextHi)
                    Text("Try another category or search word.", color = KC.TextMid)
                }
                else -> LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text("${vm.parts.size} PARTS", fontFamily = KC.Mono, fontSize = 11.sp, letterSpacing = 1.6.sp, color = KC.TextLo)
                    }
                    items(vm.parts, key = { it.id }) { part ->
                        PartCard(
                            part = part,
                            adding = vm.addingPartId == part.id,
                            onAdd = { vm.addToCart(part) },
                            onTry = { onTryOnBoard(part) },
                            onClick = { details = part }
                        )
                    }
                }
            }
        }
    }

    if (showCart) CartBottomSheet(vm, onDismiss = { showCart = false })

    details?.let { part ->
        PartDetailSheet(
            part = part,
            adding = vm.addingPartId == part.id,
            onDismiss = { details = null },
            onAdd = { vm.addToCart(part) },
            onTry = { details = null; onTryOnBoard(part) }
        )
    }

    vm.receipt?.let { r ->
        AlertDialog(
            onDismissRequest = vm::dismissReceipt,
            containerColor = KC.PanelSolid,
            title = { Text("Build order placed", color = KC.TextHi) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MonoBadge(r.orderId, color = KC.TextHi, accent = KC.Cyan)
                    r.items.orEmpty().forEach { item ->
                        Row {
                            Text("${item.quantity} × ${item.name}", color = KC.TextMid, modifier = Modifier.weight(1f))
                            Text(money(item.lineTotal), color = KC.TextHi, fontFamily = KC.Mono)
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text("${r.itemsCount} item(s) · total ${money(r.totalPaid)}", color = KC.Cyan, fontWeight = FontWeight.SemiBold)
                    Text("This is a demo checkout. No payment was taken.", color = KC.TextLo, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = { TextButton(onClick = vm::dismissReceipt) { Text("Done") } }
        )
    }
}

private fun specText(v: Any?): String = when (v) {
    null -> "—"
    is Boolean -> if (v) "Yes" else "No"
    is Double -> if (v % 1.0 == 0.0) v.toLong().toString() else v.toString()
    else -> v.toString()
}

private fun PartDto.specBadge(): String {
    val s = specs.orEmpty()
    fun v(k: String) = s[k]?.let(::specText)
    return when (category) {
        "SWITCH" -> listOfNotNull(v("type"), v("actuation")).joinToString(" · ")
        "KEYCAP" -> listOfNotNull(v("material"), v("profile")).joinToString(" · ")
        "CASE" -> listOfNotNull(v("layout"), v("mount")).joinToString(" · ")
        else -> listOfNotNull(v("layout"), if (s["hotswap"] == true) "Hot-swap" else null).joinToString(" · ")
    }.uppercase()
}

@Composable
private fun StoreHeader(cartCount: Int, onCart: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text("PARTS STORE", fontFamily = KC.Mono, fontSize = 11.sp, letterSpacing = 3.sp, color = KC.Cyan)
            Text("Build your board", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = KC.TextHi)
        }
        Box {
            val shape = RoundedCornerShape(14.dp)
            Row(
                Modifier.clip(shape).background(KC.Panel).border(1.dp, KC.Hairline, shape)
                    .clickable(onClick = onCart).padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CartGlyph(Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("CART", fontFamily = KC.Mono, fontSize = 11.sp, letterSpacing = 1.5.sp, color = KC.TextHi)
            }
            if (cartCount > 0) {
                Box(
                    Modifier.align(Alignment.TopEnd).offset(x = 6.dp, y = (-6).dp).size(20.dp).clip(CircleShape).background(KC.Magenta),
                    contentAlignment = Alignment.Center
                ) { Text(if (cartCount > 99) "99+" else "$cartCount", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@Composable
private fun CartGlyph(modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
        val path = Path().apply {
            moveTo(0f, h * 0.12f)
            lineTo(w * 0.18f, h * 0.12f)
            lineTo(w * 0.32f, h * 0.66f)
            lineTo(w * 0.88f, h * 0.66f)
            lineTo(w, h * 0.28f)
            lineTo(w * 0.24f, h * 0.28f)
        }
        drawPath(path, KC.TextHi, style = stroke)
        drawCircle(KC.TextHi, radius = 1.6.dp.toPx(), center = Offset(w * 0.38f, h * 0.88f))
        drawCircle(KC.TextHi, radius = 1.6.dp.toPx(), center = Offset(w * 0.8f, h * 0.88f))
    }
}

@Composable
private fun CategoryChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Text(
        label.uppercase(),
        fontFamily = KC.Mono, fontSize = 11.sp, letterSpacing = 1.sp,
        color = if (selected) KC.TextHi else KC.TextMid,
        modifier = Modifier
            .clip(shape)
            .background(if (selected) KC.PanelRaised else Color.Black.copy(alpha = 0.3f))
            .border(1.dp, if (selected) KC.Cyan.copy(alpha = 0.7f) else KC.Hairline, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp)
    )
}

@Composable
private fun PartCard(part: PartDto, adding: Boolean, onAdd: () -> Unit, onTry: () -> Unit, onClick: () -> Unit) {
    val accent = part.accent()
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.verticalGradient(listOf(KC.PanelRaised.copy(alpha = 0.9f), KC.Panel)))
            .border(1.dp, KC.Hairline, shape)
            .clickable(onClick = onClick)
    ) {
        Box(Modifier.fillMaxWidth().height(104.dp)) {
            PartPreview(part.category, accent, Modifier.fillMaxSize())
            Row(Modifier.align(Alignment.TopStart).padding(8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                part.badge?.let { MonoBadge(it, color = KC.Amber, accent = KC.Amber) }
            }
            if (part.stock <= 0) {
                MonoBadge("SOLD OUT", color = KC.Danger, accent = KC.Danger, modifier = Modifier.align(Alignment.TopEnd).padding(8.dp))
            }
        }
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(part.specBadge(), fontFamily = KC.Mono, fontSize = 9.sp, letterSpacing = 0.6.sp, color = accent.copy(alpha = 0.9f),
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(part.brand.uppercase(), fontFamily = KC.Mono, fontSize = 9.sp, letterSpacing = 1.sp, color = KC.TextLo, maxLines = 1)
            Text(part.name, color = KC.TextHi, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.heightIn(min = 40.dp))
            Text(money(part.price), color = KC.Cyan, fontFamily = KC.Mono, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SmallAction(if (adding) "…" else "+ CART", KC.Cyan, filled = true, enabled = part.stock > 0 && !adding, modifier = Modifier.weight(1f), onClick = onAdd)
                SmallAction("TRY", KC.Magenta, filled = false, enabled = true, modifier = Modifier.weight(1f), onClick = onTry)
            }
        }
    }
}

@Composable
private fun SmallAction(text: String, color: Color, filled: Boolean, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier
            .height(32.dp)
            .clip(shape)
            .background(if (filled) color.copy(alpha = if (enabled) 0.18f else 0.06f) else Color.Transparent)
            .border(1.dp, color.copy(alpha = if (enabled) 0.55f else 0.2f), shape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(text, fontFamily = KC.Mono, fontSize = 10.sp, letterSpacing = 0.8.sp, fontWeight = FontWeight.Bold,
            color = if (enabled) color else color.copy(alpha = 0.4f), maxLines = 1)
    }
}

@Composable
fun PartPreview(category: String, accent: Color, modifier: Modifier) {
    Canvas(modifier.background(Brush.verticalGradient(listOf(Color(0xFF101725), Color(0xFF080B12))))) {
        drawCircle(
            Brush.radialGradient(listOf(accent.copy(alpha = 0.28f), Color.Transparent), center = center, radius = size.minDimension),
            radius = size.minDimension, center = center
        )
        when (category) {
            "PCB" -> drawPcb(accent)
            "SWITCH" -> drawSwitch(accent)
            "KEYCAP" -> drawKeycap(accent)
            else -> drawCase(accent)
        }
    }
}

private fun DrawScope.drawPcb(accent: Color) {
    val w = size.width * 0.72f
    val h = size.height * 0.62f
    val tl = Offset((size.width - w) / 2, (size.height - h) / 2)
    drawRoundRect(Color(0xFF0E3B2E), tl, Size(w, h), CornerRadius(6.dp.toPx()))
    drawRoundRect(accent.copy(alpha = 0.6f), tl, Size(w, h), CornerRadius(6.dp.toPx()), style = Stroke(1.dp.toPx()))
    val trace = accent.copy(alpha = 0.75f)
    val sw = 1.2.dp.toPx()
    for (i in 0 until 5) {
        val y = tl.y + h * (0.2f + i * 0.15f)
        val x0 = tl.x + w * 0.08f
        val bend = tl.x + w * (0.35f + 0.04f * i)
        drawLine(trace, Offset(x0, y), Offset(bend, y), sw)
        drawLine(trace, Offset(bend, y), Offset(bend + h * 0.1f, y - h * 0.1f), sw)
        drawLine(trace, Offset(bend + h * 0.1f, y - h * 0.1f), Offset(tl.x + w * 0.64f, y - h * 0.1f), sw)
        drawCircle(trace, 2.dp.toPx(), Offset(x0, y))
    }
    val chip = Size(w * 0.18f, h * 0.36f)
    val chipTl = Offset(tl.x + w * 0.74f, tl.y + h * 0.32f)
    drawRoundRect(Color(0xFF111111), chipTl, chip, CornerRadius(2.dp.toPx()))
    for (i in 0 until 4) {
        val y = chipTl.y + chip.height * (0.15f + i * 0.23f)
        drawLine(Color(0xFFC9A646), Offset(chipTl.x - 3.dp.toPx(), y), Offset(chipTl.x, y), sw)
        drawLine(Color(0xFFC9A646), Offset(chipTl.x + chip.width, y), Offset(chipTl.x + chip.width + 3.dp.toPx(), y), sw)
    }
    drawCircle(accent, 2.5.dp.toPx(), Offset(tl.x + w * 0.9f, tl.y + h * 0.15f))
}

private fun DrawScope.drawSwitch(accent: Color) {
    val cx = size.width / 2
    val base = size.height * 0.82f
    val bw = size.minDimension * 0.62f
    drawRoundRect(Color(0xFF1C2230), Offset(cx - bw / 2, base - bw * 0.32f), Size(bw, bw * 0.32f), CornerRadius(4.dp.toPx()))
    val top = Path().apply {
        moveTo(cx - bw * 0.5f, base - bw * 0.32f)
        lineTo(cx - bw * 0.38f, base - bw * 0.62f)
        lineTo(cx + bw * 0.38f, base - bw * 0.62f)
        lineTo(cx + bw * 0.5f, base - bw * 0.32f)
        close()
    }
    drawPath(top, Color.White.copy(alpha = 0.22f))
    drawPath(top, Color.White.copy(alpha = 0.35f), style = Stroke(1.dp.toPx()))
    val stemTop = base - bw * 0.95f
    val arm = bw * 0.09f
    drawRect(accent, Offset(cx - arm / 2, stemTop), Size(arm, bw * 0.36f))
    drawRect(accent, Offset(cx - arm * 1.7f, stemTop + bw * 0.06f), Size(arm * 3.4f, arm))
    drawRect(accent.copy(alpha = 0.9f), Offset(cx - bw * 0.14f, stemTop + bw * 0.3f), Size(bw * 0.28f, bw * 0.06f))
}

private fun DrawScope.drawKeycap(accent: Color) {
    val cx = size.width / 2
    val cy = size.height / 2
    val s = size.minDimension * 0.62f
    val skirt = Path().apply {
        moveTo(cx - s / 2, cy + s * 0.38f)
        lineTo(cx - s * 0.36f, cy - s * 0.36f)
        lineTo(cx + s * 0.36f, cy - s * 0.36f)
        lineTo(cx + s / 2, cy + s * 0.38f)
        close()
    }
    drawPath(skirt, accent.copy(alpha = 0.55f))
    drawPath(skirt, Color.Black.copy(alpha = 0.25f))
    val dishTl = Offset(cx - s * 0.3f, cy - s * 0.34f)
    val dish = Size(s * 0.6f, s * 0.56f)
    drawRoundRect(
        Brush.verticalGradient(listOf(accent, accent.copy(alpha = 0.78f)), startY = dishTl.y, endY = dishTl.y + dish.height),
        dishTl, dish, CornerRadius(5.dp.toPx())
    )
    drawLine(Color.White.copy(alpha = 0.45f), Offset(dishTl.x + 4.dp.toPx(), dishTl.y + 2.dp.toPx()),
        Offset(dishTl.x + dish.width - 4.dp.toPx(), dishTl.y + 2.dp.toPx()), 1.dp.toPx())
    drawCircle(Color.White.copy(alpha = 0.85f), 2.5.dp.toPx(), Offset(dishTl.x + dish.width * 0.25f, dishTl.y + dish.height * 0.3f))
}

private fun DrawScope.drawCase(accent: Color) {
    val w = size.width * 0.78f
    val h = size.height * 0.5f
    val tl = Offset((size.width - w) / 2, (size.height - h) / 2 + 4.dp.toPx())
    drawRoundRect(Color.Black.copy(alpha = 0.45f), tl + Offset(0f, 5.dp.toPx()), Size(w, h), CornerRadius(10.dp.toPx()))
    drawRoundRect(
        Brush.verticalGradient(listOf(accent, accent.copy(alpha = 0.65f)), startY = tl.y, endY = tl.y + h),
        tl, Size(w, h), CornerRadius(10.dp.toPx())
    )
    drawRoundRect(Color.White.copy(alpha = 0.25f), tl, Size(w, h), CornerRadius(10.dp.toPx()), style = Stroke(1.dp.toPx()))
    val inset = 7.dp.toPx()
    drawRoundRect(Color(0xFF090D16), tl + Offset(inset, inset), Size(w - inset * 2, h - inset * 2), CornerRadius(5.dp.toPx()))
    val cols = 10
    val rows = 3
    val gap = 2.dp.toPx()
    val kw = (w - inset * 2 - gap * (cols + 1)) / cols
    val kh = (h - inset * 2 - gap * (rows + 1)) / rows
    for (r in 0 until rows) for (c in 0 until cols) {
        drawRoundRect(
            Color.White.copy(alpha = 0.1f),
            Offset(tl.x + inset + gap + c * (kw + gap), tl.y + inset + gap + r * (kh + gap)),
            Size(kw, kh), CornerRadius(1.5.dp.toPx())
        )
    }
    drawCircle(accent, 1.8.dp.toPx(), Offset(tl.x + w - inset - 3.dp.toPx(), tl.y + inset / 2))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PartDetailSheet(part: PartDto, adding: Boolean, onDismiss: () -> Unit, onAdd: () -> Unit, onTry: () -> Unit) {
    val accent = part.accent()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = KC.PanelSolid
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp).navigationBarsPadding().padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PartPreview(part.category, accent, Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(16.dp)))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MonoBadge(part.category, color = KC.TextHi, accent = accent)
                part.badge?.let { MonoBadge(it, color = KC.Amber, accent = KC.Amber) }
            }
            Text(part.brand.uppercase(), fontFamily = KC.Mono, fontSize = 11.sp, letterSpacing = 1.sp, color = KC.TextLo)
            Text(part.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = KC.TextHi)
            Text(part.description, color = KC.TextMid, style = MaterialTheme.typography.bodyMedium)
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color.Black.copy(alpha = 0.3f))
                    .border(1.dp, KC.Hairline, RoundedCornerShape(12.dp)).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("SPEC SHEET", fontFamily = KC.Mono, fontSize = 10.sp, letterSpacing = 2.sp, color = KC.TextLo)
                part.specs.orEmpty().forEach { (k, v) ->
                    Row {
                        Text(k.uppercase(), fontFamily = KC.Mono, fontSize = 11.sp, color = KC.TextLo, modifier = Modifier.width(120.dp))
                        Text(specText(v), fontFamily = KC.Mono, fontSize = 11.sp, color = KC.TextHi)
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(money(part.price), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = KC.Cyan,
                    modifier = Modifier.weight(1f))
                Text(if (part.stock > 0) "${part.stock} IN STOCK" else "SOLD OUT", fontFamily = KC.Mono, fontSize = 11.sp,
                    color = if (part.stock > 0) KC.TextMid else KC.Danger)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                SmallAction("TRY ON BOARD", KC.Magenta, filled = false, enabled = true, modifier = Modifier.weight(1f).height(44.dp), onClick = onTry)
                GlowButton("+ Cart", onAdd, enabled = part.stock > 0, loading = adding, loadingText = "Adding", modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun CenterBlock(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 64.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) { content() }
}
