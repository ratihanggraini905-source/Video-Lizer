package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class SidebarTab {
    MEDIA, VISUALIZER, TEXT, SETTINGS, EXPORT
}

@Composable
fun Sidebar(
    selectedTab: SidebarTab,
    onTabSelected: (SidebarTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .width(80.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "VDZ",
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.titleLarge,
            fontSize = 18.sp
        )

        Spacer(modifier = Modifier.height(8.dp))

        SidebarItem(
            icon = Icons.Default.PermMedia,
            label = "Media",
            isSelected = selectedTab == SidebarTab.MEDIA,
            onClick = { onTabSelected(SidebarTab.MEDIA) }
        )

        SidebarItem(
            icon = Icons.Default.Equalizer,
            label = "Visual",
            isSelected = selectedTab == SidebarTab.VISUALIZER,
            onClick = { onTabSelected(SidebarTab.VISUALIZER) }
        )

        SidebarItem(
            icon = Icons.Default.TextFields,
            label = "Text",
            isSelected = selectedTab == SidebarTab.TEXT,
            onClick = { onTabSelected(SidebarTab.TEXT) }
        )

        SidebarItem(
            icon = Icons.Default.Settings,
            label = "Settings",
            isSelected = selectedTab == SidebarTab.SETTINGS,
            onClick = { onTabSelected(SidebarTab.SETTINGS) }
        )

        Spacer(modifier = Modifier.weight(1f))

        SidebarItem(
            icon = Icons.Default.Download,
            label = "Export",
            isSelected = selectedTab == SidebarTab.EXPORT,
            onClick = { onTabSelected(SidebarTab.EXPORT) }
        )
    }
}

@Composable
fun SidebarItem(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val backgroundColor = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface
    val contentColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = Modifier
            .size(64.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(backgroundColor)
            .clickable(onClick = onClick)
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            color = contentColor,
            fontSize = 10.sp,
            maxLines = 1
        )
    }
}
