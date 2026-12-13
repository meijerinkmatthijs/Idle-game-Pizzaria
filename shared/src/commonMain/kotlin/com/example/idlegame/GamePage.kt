package org.example.project

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Shared page layout used by every tab.
 *
 * It gives all pages the same structure:
 * - a title at the top,
 * - 16dp of padding around the content,
 * - a fixed gap between rows,
 * - scrolling when the content is taller than the screen.
 *
 * Keeping this in one place means a new page automatically matches the others.
 *
 * @param title text shown at the top of the page
 * @param spacing gap between the page's children
 * @param content the page itself; it is placed below the title
 */
@Composable
fun GamePage(
    title: String,
    spacing: Dp = 12.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier
            // fillMaxSize makes the page use the whole available area.
            .fillMaxSize()
            // verticalScroll lets the player scroll when content is too tall.
            .verticalScroll(rememberScrollState())
            // Space between the screen edges and the content.
            .padding(16.dp),
        // spacedBy adds the same gap between every child.
        verticalArrangement = Arrangement.spacedBy(spacing),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Every page gets the same title style.
        Text(title, style = MaterialTheme.typography.titleLarge)

        // The screen's own content starts here.
        content()
    }
}
