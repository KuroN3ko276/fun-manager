package com.funmanager.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.funmanager.ui.theme.LocalAppColors

/** Nút ＋ dạng khối màu chủ đạo (viền & bóng mực), dùng thống nhất ở mọi màn. */
@Composable
fun AppFab(onClick: () -> Unit, contentDescription: String, modifier: Modifier = Modifier) {
    BrutalBox(
        color = LocalAppColors.current.accent,
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        border = LocalAppColors.current.accentEdge,
        onClick = onClick,
    ) {
        Box(Modifier.size(60.dp), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.Add, contentDescription, tint = LocalAppColors.current.onAccent, modifier = Modifier.size(30.dp))
        }
    }
}
