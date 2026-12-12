package com.msgguard.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val ButtonShape = RoundedCornerShape(16.dp)

/** Full-bleed colored top area with the amulet hanging from the top. */
@Composable
internal fun StatusHeader(
    color: Color,
    @DrawableRes amulet: Int,
    title: String,
    description: String,
    extra: @Composable ColumnScope.() -> Unit = {},
) {
    val background by animateColorAsState(color, label = "header")
    Row(
        Modifier
            .fillMaxWidth()
            .background(background, RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
            .padding(start = 24.dp, end = 20.dp),
    ) {
        Column(
            Modifier.weight(1f).statusBarsPadding().padding(top = 40.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(title, color = Color.White, fontSize = HeadlineSize, lineHeight = 42.sp, fontWeight = FontWeight.Black)
            Text(description, color = Color.White, fontSize = BodySize, lineHeight = 29.sp)
            extra()
        }
        Column(Modifier.padding(start = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            // Fades in below the status bar so it does not cross the system icons.
            Box(
                Modifier
                    .statusBarsPadding()
                    .size(3.dp, 34.dp)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Cord))),
            )
            Image(painterResource(amulet), contentDescription = null, modifier = Modifier.size(84.dp, 98.dp))
        }
    }
}

@Composable
internal fun PrimaryButton(text: String, onClick: () -> Unit) {
    Button(onClick, Modifier.fillMaxWidth().heightIn(min = 56.dp), shape = ButtonShape) {
        Text(text, fontSize = BodySize, fontWeight = FontWeight.Bold)
    }
}

@Composable
internal fun SecondaryButton(text: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick,
        Modifier.fillMaxWidth().heightIn(min = 56.dp),
        shape = ButtonShape,
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
    ) {
        Text(text, fontSize = BodySize, fontWeight = FontWeight.Medium)
    }
}
