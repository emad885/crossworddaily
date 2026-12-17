package com.emd.crossworddaily.core.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.emd.crossworddaily.core.data.model.Category
import com.emd.crossworddaily.core.ui.theme.CrosswordTheme

/** Each themed pack gets its own muted colour so packs are easy to tell apart. */
private val CATEGORY_COLORS = mapOf(
    "animals" to Color(0xFF6F8F5E), // moss
    "food" to Color(0xFFD08A2E), // ochre
    "science" to Color(0xFF4F7397), // slate blue
    "geography" to Color(0xFF3F8A86), // teal
    "sports" to Color(0xFFC0583E), // terracotta
    "music" to Color(0xFF8A5C86), // plum
)

/** The pack's accent colour; unknown packs get a neutral bronze. */
fun Category.accent(): Color = CATEGORY_COLORS[id] ?: Color(0xFF9A7B4F)

/** A soft wash of the pack's colour for tile backgrounds. */
@Composable
fun Category.wash(): Color = accent().copy(alpha = if (CrosswordTheme.colors.isDark) 0.22f else 0.14f)
