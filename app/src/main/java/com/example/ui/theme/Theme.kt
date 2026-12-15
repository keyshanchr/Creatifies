package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val CreatifiesLightColorScheme =
  lightColorScheme(
    primary = Burgundy,
    onPrimary = Color(0xFFFFF8CA),
    primaryContainer = BurgundySoft,
    onPrimaryContainer = Burgundy,
    secondary = LightBlue,
    onSecondary = DarkChocolate,
    secondaryContainer = LightBlue,
    onSecondaryContainer = DarkChocolate,
    tertiary = DarkChocolate,
    onTertiary = Cream,
    background = Cream,
    onBackground = DarkChocolate,
    surface = CreamSurfaceCard,
    onSurface = DarkChocolate,
    surfaceVariant = CreamSurfaceMuted,
    onSurfaceVariant = DarkChocolateMuted,
    outline = CreamOutline,
    outlineVariant = CreamOutline,
    error = Burgundy,
    onError = Cream,
  )

val CreatifiesShapes =
  Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

@Composable
fun CreatifiesTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = CreatifiesLightColorScheme,
    typography = CreatifiesTypography,
    shapes = CreatifiesShapes,
    content = content,
  )
}
