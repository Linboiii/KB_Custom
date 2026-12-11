package com.example.keyconfig.ui.shop

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.keyconfig.data.remote.CartItemDto
import com.example.keyconfig.parseHex
import com.example.keyconfig.ui.common.GhostButton
import com.example.keyconfig.ui.common.GlowButton
import com.example.keyconfig.ui.common.MonoBadge
import com.example.keyconfig.ui.theme.KC

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartBottomSheet(vm: CatalogViewModel, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val cart = vm.cart

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = KC.PanelSolid) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).navigationBarsPadding().padding(bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Build cart", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = KC.TextHi, modifier = Modifier.weight(1f))
                MonoBadge("${cart.itemsCount} ITEM(S)", color = KC.TextHi, accent = KC.Cyan)
            }
            Spacer(Modifier.size(12.dp))

            if (cart.items.isEmpty()) {
                Column(
                    Modifier.fillMaxWidth().padding(vertical = 36.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Your cart is empty", style = MaterialTheme.typography.titleMedium, color = KC.TextHi)
                    Text("Add parts from the catalog. Your cart is saved to your account.", color = KC.TextMid, style = MaterialTheme.typography.bodySmall)
                }
            } else {
                LazyColumn(Modifier.heightIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(cart.items, key = { it.id }) { item ->
                        CartRow(
                            item = item,
                            busy = vm.busyItemId == item.id,
                            onMinus = { vm.changeQuantity(item.id, item.quantity - 1) },
                            onPlus = { vm.changeQuantity(item.id, item.quantity + 1) },
                            onRemove = { vm.remove(item.id) }
                        )
                    }
                }
                Spacer(Modifier.size(12.dp))
                HorizontalDivider(color = KC.Hairline)
                Spacer(Modifier.size(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("SUBTOTAL", fontFamily = KC.Mono, fontSize = 12.sp, letterSpacing = 2.sp, color = KC.TextMid, modifier = Modifier.weight(1f))
                    Text(money(cart.totalPrice), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = KC.TextHi)
                }
                Spacer(Modifier.size(14.dp))
                GlowButton(
                    text = "Complete Build Order",
                    onClick = vm::checkout,
                    modifier = Modifier.fillMaxWidth(),
                    loading = vm.checkingOut,
                    loadingText = "Placing order"
                )
            }
        }
    }
}

@Composable
private fun CartRow(item: CartItemDto, busy: Boolean, onMinus: () -> Unit, onPlus: () -> Unit, onRemove: () -> Unit) {
    val accent = Color(parseHex(item.part.accentHex) ?: 0xFF5CE1FF.toInt())
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier.fillMaxWidth().alpha(if (busy) 0.6f else 1f).clip(shape)
            .background(Color.Black.copy(alpha = 0.25f)).border(1.dp, KC.Hairline, shape).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(10.dp, 40.dp).clip(RoundedCornerShape(4.dp)).background(accent))
        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
            Text(item.part.name, color = KC.TextHi, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
            Text("${money(item.part.price)} each · ${money(item.lineTotal)}", fontFamily = KC.Mono, fontSize = 11.sp, color = KC.TextMid)
            Text("Remove", color = KC.Danger, fontSize = 12.sp, modifier = Modifier.clickable(enabled = !busy, onClick = onRemove).padding(top = 2.dp))
        }
        QtyButton("−", enabled = !busy, onClick = onMinus)
        Text("${item.quantity}", color = KC.TextHi, fontFamily = KC.Mono, modifier = Modifier.width(32.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        QtyButton("+", enabled = !busy && item.quantity < 99, onClick = onPlus)
    }
}

@Composable
private fun QtyButton(text: String, enabled: Boolean, onClick: () -> Unit) {
    GhostButton(text, onClick, enabled = enabled)
}
