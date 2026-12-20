package com.example.ui.tools

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ToolboxApp
import com.example.data.db.CalcHistoryItem
import com.example.data.model.CalculatorTheme
import com.example.data.model.ToolboxPreferences
import com.example.ui.theme.JetBrainsMono
import com.example.util.MathEvaluator
import com.example.util.MediaStoreHelper
import kotlinx.coroutines.launch

@Composable
fun CalculatorTool(prefs: ToolboxPreferences) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dao = remember { ToolboxApp.instance.database.calcHistoryDao() }
    val history by dao.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())

    var expression by remember { mutableStateOf("") }
    var liveResult by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var showHistory by remember { mutableStateOf(false) }
    var openParensCount by remember { mutableIntStateOf(0) }

    val (surfaceBg, numBtnBg, opBtnBg, eqBtnBg, inkColor, eqInkColor) = remember(prefs.calcTheme) {
        when (prefs.calcTheme) {
            CalculatorTheme.LIGHT -> CalcColors(
                Color(0xFFF6F6F3), Color(0xFFFFFFFF), Color(0xFFE7E7E2), Color(0xFF0B0B0C), Color(0xFF111113), Color.White
            )
            CalculatorTheme.DARK -> CalcColors(
                Color(0xFF101013), Color(0xFF1E1E24), Color(0xFF2D2D36), Color(0xFFF2F2F0), Color(0xFFF5F5F2), Color(0xFF0B0B0C)
            )
            CalculatorTheme.FROSTED -> CalcColors(
                Color(0xFFEAEAE6), Color(0xCCF7F7F5), Color(0xCCD7D7D2), Color(0xFF232328), Color(0xFF111113), Color.White
            )
            CalculatorTheme.HIGH_CONTRAST -> CalcColors(
                Color(0xFF000000), Color(0xFF181818), Color(0xFFE08B1A), Color(0xFFFFFFFF), Color.White, Color.Black
            )
        }
    }

    fun beep() {
        if (!prefs.calcSoundEnabled) return
        runCatching {
            val tg = ToneGenerator(AudioManager.STREAM_SYSTEM, 35)
            tg.startTone(ToneGenerator.TONE_PROP_BEEP, 35)
            tg.release()
        }
    }

    fun recalc(expr: String) {
        errorText = null
        if (expr.isBlank()) {
            liveResult = ""
            return
        }
        MathEvaluator.evaluate(expr).onSuccess { liveResult = it }
    }

    fun append(token: String) {
        beep()
        val updated = expression + token
        expression = updated
        recalc(updated)
    }

    val btnHeight = (48f * prefs.calcButtonScale).dp.coerceIn(48.dp, 62.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(surfaceBg)
            .padding(12.dp)
    ) {
        // Toolbar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (prefs.calcHistoryEnabled) {
                IconButton(onClick = { showHistory = !showHistory }) {
                    Icon(
                        Icons.Rounded.History,
                        contentDescription = "Toggle calculation history",
                        tint = inkColor
                    )
                }
            } else {
                Spacer(Modifier.size(48.dp))
            }
            IconButton(
                onClick = {
                    val toCopy = liveResult.ifBlank { expression }
                    if (toCopy.isNotBlank()) MediaStoreHelper.copyText(context, toCopy, "Calculator Result")
                }
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy result", tint = inkColor)
            }
        }

        if (showHistory && prefs.calcHistoryEnabled) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("History", color = inkColor.copy(alpha = 0.7f), style = MaterialTheme.typography.labelMedium)
                IconButton(onClick = { scope.launch { dao.clearAll() } }) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear history", tint = inkColor)
                }
            }
            if (history.isEmpty()) {
                Text(
                    "No calculations yet",
                    color = inkColor.copy(alpha = 0.5f),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(vertical = 24.dp).align(Alignment.CenterHorizontally)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(230.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(history, key = { it.id }) { item ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = numBtnBg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    expression = item.result
                                    liveResult = item.result
                                    showHistory = false
                                }
                        ) {
                            Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.End) {
                                Text(
                                    item.expression,
                                    color = inkColor.copy(alpha = 0.65f),
                                    style = MaterialTheme.typography.labelSmall
                                )
                                Text(
                                    "= ${item.result}",
                                    color = inkColor,
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // Display
            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 10.dp)
            ) {
                Text(
                    text = expression.ifEmpty { "0" },
                    color = inkColor.copy(alpha = if (expression.isEmpty()) 0.4f else 0.9f),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = JetBrainsMono,
                        fontSize = 26.sp
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = errorText ?: liveResult,
                    color = if (errorText != null) MaterialTheme.colorScheme.error else inkColor.copy(alpha = 0.58f),
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                    maxLines = 1
                )
            }

            Spacer(Modifier.height(6.dp))

            val rows = listOf(
                listOf("C", "()", "%", "÷"),
                listOf("7", "8", "9", "×"),
                listOf("4", "5", "6", "−"),
                listOf("1", "2", "3", "+"),
                listOf("0", ".", "DEL", "=")
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rows.forEach { row ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        row.forEach { key ->
                            val isEq = key == "="
                            val isOp = key in listOf("C", "()", "%", "÷", "×", "−", "+")
                            val bg = when {
                                isEq -> eqBtnBg
                                isOp -> opBtnBg
                                else -> numBtnBg
                            }
                            val fg = if (isEq) eqInkColor else inkColor

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(btnHeight)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(bg)
                                    .clickable {
                                        when (key) {
                                            "C" -> {
                                                beep()
                                                expression = ""
                                                liveResult = ""
                                                errorText = null
                                                openParensCount = 0
                                            }
                                            "()" -> {
                                                val last = expression.lastOrNull()
                                                if (openParensCount > 0 && last != null && (last.isDigit() || last == ')' || last == '%')) {
                                                    openParensCount--
                                                    append(")")
                                                } else {
                                                    openParensCount++
                                                    append("(")
                                                }
                                            }
                                            "DEL" -> {
                                                beep()
                                                if (expression.isNotEmpty()) {
                                                    if (expression.last() == '(') openParensCount = (openParensCount - 1).coerceAtLeast(0)
                                                    if (expression.last() == ')') openParensCount++
                                                    expression = expression.dropLast(1)
                                                    recalc(expression)
                                                }
                                            }
                                            "=" -> {
                                                beep()
                                                val res = MathEvaluator.evaluate(expression)
                                                res.onSuccess { ans ->
                                                    if (ans.isNotBlank()) {
                                                        val prevExpr = expression
                                                        if (prefs.calcHistoryEnabled && prevExpr != ans) {
                                                            scope.launch {
                                                                dao.insert(CalcHistoryItem(expression = prevExpr, result = ans))
                                                            }
                                                        }
                                                        expression = ans
                                                        liveResult = ""
                                                        errorText = null
                                                        openParensCount = 0
                                                    }
                                                }.onFailure { err ->
                                                    errorText = err.message ?: "Error"
                                                }
                                            }
                                            else -> append(key)
                                        }
                                    }
                            ) {
                                if (key == "DEL") {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.Backspace,
                                        contentDescription = "Delete",
                                        tint = fg,
                                        modifier = Modifier.size(20.dp)
                                    )
                                } else {
                                    Text(
                                        text = key,
                                        color = fg,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = JetBrainsMono,
                                            fontWeight = if (isOp || isEq) FontWeight.Bold else FontWeight.Medium
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class CalcColors(
    val surfaceBg: Color,
    val numBtnBg: Color,
    val opBtnBg: Color,
    val eqBtnBg: Color,
    val inkColor: Color,
    val eqInkColor: Color
)
