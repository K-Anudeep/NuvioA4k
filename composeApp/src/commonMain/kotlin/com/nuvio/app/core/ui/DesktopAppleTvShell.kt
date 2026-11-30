package com.nuvio.app.core.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuOpen
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nuvio.app.AppScreenTab
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.compose_nav_home
import nuvio.composeapp.generated.resources.compose_nav_library
import nuvio.composeapp.generated.resources.compose_nav_search
import org.jetbrains.compose.resources.stringResource

internal object DesktopNavigationShortcuts {
    private val _tabRequests = MutableSharedFlow<AppScreenTab>(extraBufferCapacity = 8)
    val tabRequests: SharedFlow<AppScreenTab> = _tabRequests.asSharedFlow()

    fun requestTab(tab: AppScreenTab) {
        _tabRequests.tryEmit(tab)
    }
}

private val AppleTvSidebarBackground = Color(0xFF141418)
private val AppleTvSidebarBorder = Color.White.copy(alpha = 0.08f)
private val AppleTvActivePill = Color.White.copy(alpha = 0.14f)
private val AppleTvHoverPill = Color.White.copy(alpha = 0.07f)

@Composable
internal fun DesktopAppleTvSidebar(
    selectedTab: AppScreenTab,
    onTabSelected: (AppScreenTab) -> Unit,
    bottomProfileContent: @Composable (collapsed: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var collapsed by rememberSaveable { mutableStateOf(false) }
    val sidebarWidth by animateDpAsState(
        targetValue = if (collapsed) 74.dp else 224.dp,
        animationSpec = tween(durationMillis = 180),
        label = "appleTvSidebarWidth",
    )

    Row(modifier = modifier.fillMaxHeight()) {
        Column(
            modifier = Modifier
                .width(sidebarWidth)
                .fillMaxHeight()
                .background(AppleTvSidebarBackground)
                .padding(horizontal = 12.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (collapsed) Arrangement.Center else Arrangement.SpaceBetween,
            ) {
                AnimatedVisibility(
                    visible = !collapsed,
                    enter = fadeIn(tween(120)),
                    exit = fadeOut(tween(80)),
                ) {
                    Text(
                        text = "Nuvio",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                    )
                }
                IconButton(
                    onClick = { collapsed = !collapsed },
                    modifier = Modifier
                        .size(34.dp)
                        .pointerHoverIcon(PointerIcon.Hand),
                ) {
                    Icon(
                        imageVector = if (collapsed) Icons.Rounded.Menu else Icons.AutoMirrored.Rounded.MenuOpen,
                        contentDescription = if (collapsed) "Expand sidebar" else "Collapse sidebar",
                        tint = Color.White.copy(alpha = 0.78f),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            AppleTvSidebarItem(
                label = stringResource(Res.string.compose_nav_home),
                icon = Icons.Filled.Home,
                selected = selectedTab == AppScreenTab.Home,
                collapsed = collapsed,
                onClick = { onTabSelected(AppScreenTab.Home) },
            )
            AppleTvSidebarItem(
                label = stringResource(Res.string.compose_nav_search),
                icon = Icons.Rounded.Search,
                selected = selectedTab == AppScreenTab.Search,
                collapsed = collapsed,
                onClick = { onTabSelected(AppScreenTab.Search) },
            )
            AppleTvSidebarItem(
                label = stringResource(Res.string.compose_nav_library),
                icon = Icons.Rounded.Bookmark,
                selected = selectedTab == AppScreenTab.Library,
                collapsed = collapsed,
                onClick = { onTabSelected(AppScreenTab.Library) },
            )
            AppleTvSidebarItem(
                label = "Settings",
                icon = Icons.Rounded.Settings,
                selected = selectedTab == AppScreenTab.Settings,
                collapsed = collapsed,
                onClick = { onTabSelected(AppScreenTab.Settings) },
            )

            Spacer(modifier = Modifier.weight(1f))

            HorizontalDivider(color = AppleTvSidebarBorder)
            Spacer(modifier = Modifier.height(4.dp))
            bottomProfileContent(collapsed)
        }

        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(AppleTvSidebarBorder),
        )
    }
}

@Composable
private fun AppleTvSidebarItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    collapsed: Boolean,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val backgroundColor = when {
        selected -> AppleTvActivePill
        hovered -> AppleTvHoverPill
        else -> Color.Transparent
    }
    val contentColor = if (selected) Color.White else Color.White.copy(alpha = 0.70f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(backgroundColor)
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = if (collapsed) 0.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (collapsed) Arrangement.Center else Arrangement.Start,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier.size(20.dp),
        )
        if (!collapsed) {
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
