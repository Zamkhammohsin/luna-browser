package io.zam.luna.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.zam.luna.data.settings.AppThemeMode
import io.zam.luna.data.settings.SearchEngine

private fun SearchEngine.shortLabel(): String = when (this) {
    SearchEngine.DUCKDUCKGO -> "D"
    SearchEngine.GOOGLE -> "G"
    SearchEngine.BRAVE -> "B"
    SearchEngine.STARTPAGE -> "S"
    SearchEngine.CUSTOM -> "C"
}

@Composable
fun SearchEngineChip(
    engine: SearchEngine,
    onSelect: (SearchEngine) -> Unit,
    amoledMode: Boolean = true,
    themeMode: AppThemeMode = AppThemeMode.DEFAULT,
    accent: Color = Color(0xFF9CC7FF),
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.12f))
                .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)), CircleShape)
                .clickable { expanded = true },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = engine.shortLabel(),
                color = Color.White,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = lunaSurfaceContainerColor(amoledMode, themeMode),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, Color.White.copy(alpha = if (themeMode == AppThemeMode.FROSTED) 0.24f else 0.12f))
        ) {
            SearchEngine.entries.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.10f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(option.shortLabel(), color = Color.White, fontSize = 11.sp)
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(option.label, color = Color.White)
                        }
                    },
                    trailingIcon = {
                        if (option == engine) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = "Selected",
                                tint = accent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    },
                    onClick = {
                        expanded = false
                        onSelect(option)
                    }
                )
            }
        }
    }
}
