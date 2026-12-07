package com.example.keyconfig.ui.auth

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.keyconfig.ui.common.GlassPanel
import com.example.keyconfig.ui.common.GlowButton
import com.example.keyconfig.ui.common.MonoBadge
import com.example.keyconfig.ui.common.studioFieldColors
import com.example.keyconfig.ui.theme.KC

@Composable
fun LoginScreen(vm: AuthViewModel, onGoToRegister: () -> Unit) {
    AuthScaffold(
        badge = "SESSION · LOGIN",
        title = "Welcome back",
        subtitle = "Log in to load your saved keyboard builds."
    ) {
        EmailField(vm)
        PasswordField(vm, onDone = vm::login)
        ErrorCard(vm.error)
        GlowButton("Log in", vm::login, Modifier.fillMaxWidth(), loading = vm.loading, loadingText = "Signing in")
        SwitchLink("No account yet?", "Create one", enabled = !vm.loading) { vm.onSwitchScreen(); onGoToRegister() }
    }
}

@Composable
fun RegisterScreen(vm: AuthViewModel, onGoToLogin: () -> Unit) {
    AuthScaffold(
        badge = "SESSION · REGISTER",
        title = "Create your studio",
        subtitle = "Make an account to save builds to the cloud."
    ) {
        OutlinedTextField(
            value = vm.name,
            onValueChange = vm::onName,
            label = { Text("Name") },
            singleLine = true,
            isError = "name" in vm.fieldErrors,
            supportingText = vm.fieldErrors["name"]?.let { { Text(it) } },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            colors = studioFieldColors(),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        EmailField(vm)
        PasswordField(vm, onDone = vm::register, hint = "At least 6 characters")
        ErrorCard(vm.error)
        GlowButton("Create account", vm::register, Modifier.fillMaxWidth(), loading = vm.loading, loadingText = "Creating")
        SwitchLink("Already have an account?", "Log in", enabled = !vm.loading) { vm.onSwitchScreen(); onGoToLogin() }
    }
}

@Composable
private fun AuthScaffold(badge: String, title: String, subtitle: String, content: @Composable () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(KC.Obsidian)
            .drawBehind {
                drawCircle(
                    Brush.radialGradient(listOf(KC.Cyan.copy(alpha = 0.16f), Color.Transparent),
                        center = Offset(size.width * 0.15f, size.height * 0.12f), radius = size.width * 0.8f),
                    radius = size.width * 0.8f, center = Offset(size.width * 0.15f, size.height * 0.12f)
                )
                drawCircle(
                    Brush.radialGradient(listOf(KC.Magenta.copy(alpha = 0.12f), Color.Transparent),
                        center = Offset(size.width * 0.95f, size.height * 0.85f), radius = size.width * 0.9f),
                    radius = size.width * 0.9f, center = Offset(size.width * 0.95f, size.height * 0.85f)
                )
                val step = 22.dp.toPx()
                var x = 0f
                while (x < size.width) { drawLine(Color.White.copy(alpha = 0.018f), Offset(x, 0f), Offset(x, size.height)); x += step }
                var y = 0f
                while (y < size.height) { drawLine(Color.White.copy(alpha = 0.018f), Offset(0f, y), Offset(size.width, y)); y += step }
            }
    ) {
        Column(
            Modifier.fillMaxSize().systemBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(28.dp))
            KeycapEmblem()
            Spacer(Modifier.height(18.dp))
            Text("KEYCRAFT", fontFamily = KC.Mono, fontSize = 13.sp, letterSpacing = 6.sp, color = KC.Cyan)
            Spacer(Modifier.height(6.dp))
            Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = KC.TextHi)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = KC.TextMid)
            Spacer(Modifier.height(26.dp))
            GlassPanel(
                Modifier.widthIn(max = 440.dp).fillMaxWidth(),
                contentPadding = PaddingValues(20.dp),
                spacing = 12.dp
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MonoBadge(badge)
                    Spacer(Modifier.weight(1f))
                    Box(Modifier.size(7.dp).clip(CircleShape).background(KC.Cyan))
                }
                content()
            }
            Spacer(Modifier.height(20.dp))
            Text("STUDIO BUILD · API v1", fontFamily = KC.Mono, fontSize = 10.sp, letterSpacing = 2.sp, color = KC.TextLo)
        }
    }
}

/** A single glowing sculpted keycap with a pulsing RGB halo. */
@Composable
private fun KeycapEmblem() {
    val t = rememberInfiniteTransition(label = "emblem")
    val pulse by t.animateFloat(0.55f, 1f, infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Reverse), label = "pulse")
    Box(Modifier.size(132.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(
                Brush.radialGradient(listOf(KC.Cyan.copy(alpha = 0.45f * pulse), KC.Magenta.copy(alpha = 0.18f * pulse), Color.Transparent)),
                radius = size.minDimension / 2
            )
            val cap = size.minDimension * 0.56f
            val tl = Offset((size.width - cap) / 2, (size.height - cap) / 2)
            val r = CornerRadius(cap * 0.16f)
            // plate well + shadow
            drawRoundRect(Color(0xFF05070B), topLeft = tl - Offset(6.dp.toPx(), 6.dp.toPx()),
                size = Size(cap + 12.dp.toPx(), cap + 12.dp.toPx()), cornerRadius = CornerRadius(cap * 0.2f))
            drawRoundRect(Color.Black.copy(alpha = 0.6f), topLeft = tl + Offset(0f, 4.dp.toPx()), size = Size(cap, cap), cornerRadius = r)
            // skirt
            drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF1E2A3E), Color(0xFF0F1622)), startY = tl.y, endY = tl.y + cap),
                topLeft = tl, size = Size(cap, cap), cornerRadius = r)
            // dish
            val inset = cap * 0.08f
            val face = Size(cap - inset * 2, cap - inset * 2.6f)
            val ftl = tl + Offset(inset, inset * 0.6f)
            drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF34445E), Color(0xFF233046)), startY = ftl.y, endY = ftl.y + face.height),
                topLeft = ftl, size = face, cornerRadius = CornerRadius(cap * 0.12f))
            drawRoundRect(
                Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.45f), Color.Transparent), startY = ftl.y, endY = ftl.y + face.height * 0.6f),
                topLeft = ftl, size = face, cornerRadius = CornerRadius(cap * 0.12f), style = Stroke(1.dp.toPx())
            )
            // under-cap LED bleed
            drawRoundRect(
                Brush.horizontalGradient(listOf(KC.Cyan.copy(alpha = pulse), KC.Magenta.copy(alpha = pulse))),
                topLeft = Offset(tl.x + cap * 0.18f, tl.y + cap + 1.dp.toPx()), size = Size(cap * 0.64f, 2.dp.toPx()),
                cornerRadius = CornerRadius(2.dp.toPx())
            )
        }
        Text("K", color = KC.TextHi, fontSize = 30.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(bottom = 6.dp))
    }
}

@Composable
private fun EmailField(vm: AuthViewModel) {
    OutlinedTextField(
        value = vm.email,
        onValueChange = vm::onEmail,
        label = { Text("Email") },
        singleLine = true,
        isError = "email" in vm.fieldErrors,
        supportingText = vm.fieldErrors["email"]?.let { { Text(it) } },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
        colors = studioFieldColors(),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun PasswordField(vm: AuthViewModel, onDone: () -> Unit, hint: String? = null) {
    var visible by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = vm.password,
        onValueChange = vm::onPassword,
        label = { Text("Password") },
        singleLine = true,
        isError = "password" in vm.fieldErrors,
        supportingText = (vm.fieldErrors["password"] ?: hint)?.let { { Text(it) } },
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            TextButton(onClick = { visible = !visible }) {
                Text(if (visible) "HIDE" else "SHOW", fontFamily = KC.Mono, fontSize = 11.sp, letterSpacing = 1.sp, color = KC.Cyan)
            }
        },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        colors = studioFieldColors(),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun ErrorCard(message: String?) {
    if (message == null) return
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape)
            .background(KC.Danger.copy(alpha = 0.1f))
            .border(1.dp, KC.Danger.copy(alpha = 0.45f), shape)
            .padding(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text("ERR", fontFamily = KC.Mono, fontSize = 11.sp, letterSpacing = 1.sp, color = KC.Danger, modifier = Modifier.padding(top = 2.dp))
        Spacer(Modifier.size(10.dp))
        Text(message, style = MaterialTheme.typography.bodyMedium, color = KC.TextHi)
    }
}

@Composable
private fun SwitchLink(prompt: String, action: String, enabled: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable(enabled = enabled, onClick = onClick).padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.Center
    ) {
        Text("$prompt ", color = KC.TextMid, style = MaterialTheme.typography.bodyMedium)
        Text(action, color = KC.Cyan, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
    }
}
