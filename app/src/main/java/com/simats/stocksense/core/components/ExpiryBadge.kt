package com.simats.stocksense.core.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.simats.stocksense.core.theme.InkDark

@Composable
fun ExpiryBadge(
    expiryStatus: String?,
    daysToExpiry: Int?,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val label: String
    val bgColor: Color
    val textColor: Color

    when (expiryStatus) {
        "expired" -> {
            label = "Expired"
            bgColor = Color(0xFFE5484D)
            textColor = Color.White
        }
        "urgent", "watch" -> {
            label = when {
                daysToExpiry == 0 -> "Expires today"
                daysToExpiry != null -> "Expires in $daysToExpiry day${if (daysToExpiry == 1) "" else "s"}"
                else -> "Expiring soon"
            }
            bgColor = Color(0xFFFFC93C)
            textColor = Color(0xFF0B1230)
        }
        else -> return
    }

    val shape = RoundedCornerShape(8.dp)
    val clickMod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier

    Box(
        modifier = modifier
            .clip(shape)
            .background(bgColor)
            .border(1.dp, InkDark, shape)
            .then(clickMod)
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
