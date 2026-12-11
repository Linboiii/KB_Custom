package com.example.keyconfig.ui.shop

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.keyconfig.data.remote.PartDto
import com.example.keyconfig.parseHex
import com.example.keyconfig.ui.common.GhostButton
import com.example.keyconfig.ui.common.GlowButton
import com.example.keyconfig.ui.common.MonoBadge
import com.example.keyconfig.ui.common.studioFieldColors
import com.example.keyconfig.ui.theme.KC
import java.util.Locale

private val CATEGORIES = listOf(null to "All", "PCB" to "PCB", "SWITCH" to "Switches", "KEYCAP" to "Keycaps", "CASE" to "Cases")

fun money(v: Double): String = String.format(Locale.US, "$%.2f", v)

@Composable
fun CatalogScreen(vm: CatalogViewModel, onBack: () -> Unit) {
    val snackbar = remember { SnackbarHostState() }
    var showCart by remember { mutableStateOf(false) }
    var details by remember { mutableStateOf<PartDto?>(null) }

    LaunchedEffect(vm) { vm.messages.collect { snackbar.showSnackbar(it) } }
    BackHandler(onBack = onBack)

    Scaffold(
        containerColor = KC.Obsidian,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = { ShopTopBar(cartCount = vm.cart.itemsCount, onBack = onBack, onCart = { vm.loadCart(); showCart = true }) }
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            OutlinedTextField(
                value = vm.search,
                onValueChange = vm::changeSearch,
                singleLine = true,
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
                else -> LazyColumn(
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Text("${vm.parts.size} PARTS", fontFamily = KC.Mono, fontSize = 11.sp, letterSpacing = 1.6.sp, color = KC.TextLo)
                    }
                    items(vm.parts, key = { it.id }) { part ->
                        PartCard(
                            part = part,
                            adding = vm.addingPartId == part.id,
                            onAdd = { vm.addToCart(part) },
                            onClick = { details = part }
                        )
                    }
                    item { Spacer(Modifier.navigationBarsPadding()) }
                }
            }
        }
    }

    if (showCart) CartBottomSheet(vm, onDismiss = { showCart = false })

    details?.let { part ->
        AlertDialog(
            onDismissRequest = { details = null },
            containerColor = KC.PanelSolid,
            title = { Text(part.name, color = KC.TextHi) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${part.brand} · ${part.category}", fontFamily = KC.Mono, fontSize = 12.sp, color = KC.TextMid)
                    Text(part.description, color = KC.TextHi, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(4.dp))
                    part.specs.orEmpty().forEach { (k, v) ->
                        Row {
                            Text(k.uppercase(), fontFamily = KC.Mono, fontSize = 11.sp, color = KC.TextLo, modifier = Modifier.width(110.dp))
                            Text(specText(v), fontFamily = KC.Mono, fontSize = 11.sp, color = KC.TextHi)
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text("${money(part.price)} · ${part.stock} in stock", color = KC.Cyan, fontWeight = FontWeight.SemiBold)
                }
            },
            confirmButton = { TextButton(onClick = { vm.addToCart(part); details = null }, enabled = part.stock > 0) { Text("Add to cart") } },
            dismissButton = { TextButton(onClick = { details = null }) { Text("Close") } }
        )
    }

    vm.receipt?.let { r ->
        AlertDialog(
            onDismissRequest = vm::dismissReceipt,
            containerColor = KC.PanelSolid,
            title = { Text("Order placed", color = KC.TextHi) },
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

private fun categoryCode(c: String) = when (c) {
    "SWITCH" -> "SW"
    "KEYCAP" -> "KEY"
    else -> c
}

private fun specText(v: Any?): String = when (v) {
    null -> "—"
    is Boolean -> if (v) "Yes" else "No"
    is Double -> if (v % 1.0 == 0.0) v.toLong().toString() else v.toString()
    else -> v.toString()
}

@Composable
private fun ShopTopBar(cartCount: Int, onBack: () -> Unit, onCart: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(KC.Panel)
                .border(1.dp, KC.Hairline, RoundedCornerShape(12.dp)).clickable(onClick = onBack),
            contentAlignment = Alignment.Center
        ) { Text("‹", color = KC.TextHi, fontSize = 24.sp, modifier = Modifier.offset(y = (-2).dp)) }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text("PARTS STORE", fontFamily = KC.Mono, fontSize = 11.sp, letterSpacing = 3.sp, color = KC.Cyan)
            Text("Catalog", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = KC.TextHi)
        }
        Box {
            GhostButton("CART", onCart)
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
private fun PartCard(part: PartDto, adding: Boolean, onAdd: () -> Unit, onClick: () -> Unit) {
    val accent = Color(parseHex(part.accentHex) ?: 0xFF5CE1FF.toInt())
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.verticalGradient(listOf(KC.PanelRaised.copy(alpha = 0.9f), KC.Panel)))
            .border(1.dp, KC.Hairline, shape)
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(56.dp).clip(RoundedCornerShape(14.dp))
                .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.85f), accent.copy(alpha = 0.35f))))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(categoryCode(part.category), fontFamily = KC.Mono, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(part.brand.uppercase(), fontFamily = KC.Mono, fontSize = 10.sp, letterSpacing = 1.sp, color = KC.TextLo)
                part.badge?.let { MonoBadge(it, color = KC.Amber, accent = KC.Amber) }
            }
            Text(part.name, color = KC.TextHi, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(part.description, color = KC.TextMid, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(money(part.price), color = KC.Cyan, fontFamily = KC.Mono, fontWeight = FontWeight.SemiBold)
                Text(
                    if (part.stock > 0) "${part.stock} in stock" else "Sold out",
                    fontFamily = KC.Mono, fontSize = 10.sp, color = if (part.stock > 0) KC.TextLo else KC.Danger
                )
            }
        }
        GlowButton("Add", onAdd, enabled = part.stock > 0, loading = adding, loadingText = "…")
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
