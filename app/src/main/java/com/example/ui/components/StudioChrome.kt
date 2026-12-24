package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppTab
import com.example.model.BannerMessage
import com.example.model.PlatformType
import com.example.model.StudioUser
import com.example.model.Workspace
import com.example.model.WorkspaceRole
import com.example.ui.theme.AmberSolid
import com.example.ui.theme.EmeraldBg
import com.example.ui.theme.EmeraldBorder
import com.example.ui.theme.EmeraldText
import com.example.ui.theme.FbBlue
import com.example.ui.theme.FbBlueBg
import com.example.ui.theme.FbBlueBorder
import com.example.ui.theme.FbGradientEnd
import com.example.ui.theme.FbGradientStart
import com.example.ui.theme.IgGradientEnd
import com.example.ui.theme.IgGradientStart
import com.example.ui.theme.IgPink
import com.example.ui.theme.IgPinkBg
import com.example.ui.theme.IgPinkBorder
import com.example.ui.theme.RedBg
import com.example.ui.theme.RedBorder
import com.example.ui.theme.RedText
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioInk
import com.example.ui.theme.StudioInkFaint
import com.example.ui.theme.StudioInkMuted
import com.example.ui.theme.StudioInkSubtle
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceAlt
import com.example.ui.theme.XBg
import com.example.ui.theme.XBorder
import com.example.ui.theme.XDark
import com.example.ui.theme.YtRed
import com.example.ui.theme.YtRedBg
import com.example.ui.theme.YtRedBorder

fun tabIcon(tab: AppTab, selected: Boolean): ImageVector = when (tab) {
    AppTab.ACCOUNTS -> if (selected) Icons.Filled.Link else Icons.Outlined.Link
    AppTab.COMPOSE -> if (selected) Icons.AutoMirrored.Filled.Send else Icons.Outlined.Send
    AppTab.REPURPOSE -> if (selected) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome
    AppTab.QUEUE -> if (selected) Icons.Filled.CalendarMonth else Icons.Outlined.CalendarMonth
    AppTab.ANALYTICS -> if (selected) Icons.Filled.BarChart else Icons.Outlined.BarChart
    AppTab.SETTINGS -> if (selected) Icons.Filled.Settings else Icons.Outlined.Settings
}

@Composable
fun StudioCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = StudioSurface,
        border = BorderStroke(1.dp, StudioBorder),
        shadowElevation = 0.dp
    ) {
        content()
    }
}

@Composable
fun PlatformAvatar(platform: PlatformType, size: Dp = 40.dp) {
    val brush = when (platform) {
        PlatformType.INSTAGRAM -> Brush.linearGradient(listOf(IgGradientStart, IgGradientEnd))
        PlatformType.FACEBOOK -> Brush.linearGradient(listOf(FbGradientStart, FbGradientEnd))
        PlatformType.X -> Brush.linearGradient(listOf(StudioInk, Color(0xFF404040)))
        PlatformType.YOUTUBE -> Brush.linearGradient(listOf(YtRed, Color(0xFFF43F5E)))
    }
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(brush),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = platform.shortCode,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = (size.value * 0.3f).sp
        )
    }
}

@Composable
fun PlatformBadge(platform: PlatformType, compact: Boolean = false) {
    val (bg, border, fg) = when (platform) {
        PlatformType.INSTAGRAM -> Triple(IgPinkBg, IgPinkBorder, IgPink)
        PlatformType.FACEBOOK -> Triple(FbBlueBg, FbBlueBorder, FbBlue)
        PlatformType.X -> Triple(XBg, XBorder, XDark)
        PlatformType.YOUTUBE -> Triple(YtRedBg, YtRedBorder, YtRed)
    }
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bg,
        border = BorderStroke(1.dp, border)
    ) {
        Text(
            text = if (compact) platform.shortCode else platform.label,
            color = fg,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            maxLines = 1
        )
    }
}

@Composable
fun StatusBanner(
    banner: BannerMessage,
    onDismiss: () -> Unit,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val bg = if (banner.isSuccess) EmeraldBg else RedBg
    val border = if (banner.isSuccess) EmeraldBorder else RedBorder
    val fg = if (banner.isSuccess) EmeraldText else RedText
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = bg,
        border = BorderStroke(1.dp, border)
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (banner.isSuccess) Icons.Filled.CheckCircle else Icons.Filled.Error,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = banner.text,
                color = fg,
                fontSize = 12.sp,
                modifier = Modifier.weight(1f)
            )
            if (banner.actionLabel != null && onAction != null) {
                TextButton(onClick = onAction) {
                    Text(
                        banner.actionLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = StudioInk
                    )
                }
            }
            TextButton(onClick = onDismiss) {
                Text("Dismiss", fontSize = 11.sp, color = fg)
            }
        }
    }
}

@Composable
fun KpiCard(
    label: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    StudioCard(modifier = modifier) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioInkSubtle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = StudioInkFaint,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = StudioInk
            )
        }
    }
}

@Composable
fun StudioBottomBar(
    activeTab: AppTab,
    onSelectTab: (AppTab) -> Unit
) {
    val primaryTabs = listOf(
        AppTab.ACCOUNTS,
        AppTab.COMPOSE,
        AppTab.REPURPOSE,
        AppTab.QUEUE,
        AppTab.ANALYTICS
    )
    NavigationBar(
        containerColor = StudioSurface,
        tonalElevation = 0.dp,
        modifier = Modifier
            .border(width = 1.dp, color = StudioBorder)
            .navigationBarsPadding()
    ) {
        primaryTabs.forEach { tab ->
            val selected = tab == activeTab
            NavigationBarItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = {
                    Icon(
                        imageVector = tabIcon(tab, selected),
                        contentDescription = tab.label,
                        modifier = Modifier.size(20.dp)
                    )
                },
                label = {
                    Text(
                        text = tab.shortLabel,
                        fontSize = 10.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = StudioInk,
                    selectedTextColor = StudioInk,
                    indicatorColor = StudioSurfaceAlt,
                    unselectedIconColor = StudioInkSubtle,
                    unselectedTextColor = StudioInkSubtle
                ),
                modifier = Modifier.testTag("bottom_nav_${tab.id}")
            )
        }
    }
}

@Composable
fun StudioSidebarContent(
    workspaces: List<Workspace>,
    activeWorkspace: Workspace?,
    activeTab: AppTab,
    role: WorkspaceRole,
    user: StudioUser,
    onSelectWorkspace: (String) -> Unit,
    onCreateWorkspaceClick: () -> Unit,
    onSelectTab: (AppTab) -> Unit,
    onOpenProfileClick: () -> Unit,
    onShareAppClick: () -> Unit = {},
    onCloseDrawer: (() -> Unit)? = null
) {
    var wsMenuOpen by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxHeight()
            .width(276.dp)
            .background(StudioSurface)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Brand Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(StudioInk),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Layers,
                            contentDescription = "CrossPost Studio logo",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "CrossPost Studio",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (role == WorkspaceRole.VIEWER) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = AmberSolid,
                                    modifier = Modifier.size(11.dp)
                                )
                                Spacer(Modifier.width(3.dp))
                            }
                            Text(
                                text = "${role.label} ${if (role == WorkspaceRole.VIEWER) "(Read-Only)" else "Access"}",
                                fontSize = 11.sp,
                                color = StudioInkSubtle
                            )
                        }
                    }
                }
                if (onCloseDrawer != null) {
                    IconButton(onClick = onCloseDrawer) {
                        Icon(Icons.Filled.Close, contentDescription = "Close navigation", modifier = Modifier.size(18.dp))
                    }
                }
            }

            // Workspace Switcher Dropdown
            Box {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = StudioSurfaceAlt.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, StudioBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { wsMenuOpen = true }
                        .testTag("workspace_switcher")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "WORKSPACE",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = StudioInkFaint,
                                letterSpacing = 0.8.sp
                            )
                            Text(
                                text = activeWorkspace?.name ?: "Loading...",
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.ExpandMore,
                            contentDescription = "Switch workspace",
                            tint = StudioInkSubtle,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                DropdownMenu(
                    expanded = wsMenuOpen,
                    onDismissRequest = { wsMenuOpen = false },
                    modifier = Modifier.background(StudioSurface)
                ) {
                    workspaces.forEach { ws ->
                        DropdownMenuItem(
                            text = { Text(ws.name, fontSize = 13.sp, fontWeight = FontWeight.Medium) },
                            trailingIcon = {
                                if (ws.id == activeWorkspace?.id) {
                                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            },
                            onClick = {
                                wsMenuOpen = false
                                onSelectWorkspace(ws.id)
                            }
                        )
                    }
                    HorizontalDivider(color = StudioBorder)
                    DropdownMenuItem(
                        leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        text = { Text("New Isolated Workspace", fontSize = 13.sp, fontWeight = FontWeight.Medium) },
                        onClick = {
                            wsMenuOpen = false
                            onCreateWorkspaceClick()
                        }
                    )
                }
            }

            // 6 Navigation Tabs
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                AppTab.entries.forEach { tab ->
                    val selected = tab == activeTab
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) StudioInk else Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelectTab(tab)
                                onCloseDrawer?.invoke()
                            }
                            .testTag("drawer_nav_${tab.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = tabIcon(tab, selected),
                                contentDescription = null,
                                tint = if (selected) Color.White else StudioInkMuted,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = tab.label,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (selected) Color.White else StudioInkMuted
                            )
                        }
                    }
                }
            }

            // Share App / Open on Web Shortcut
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = StudioSurfaceAlt,
                border = BorderStroke(1.dp, StudioBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onShareAppClick() }
                    .testTag("sidebar_share_app")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = null,
                        tint = StudioInk,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Share / Open on Other Device",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = StudioInk
                    )
                }
            }

            // Offline Storage Notice
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = StudioSurfaceAlt,
                border = BorderStroke(1.dp, StudioBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Offline storage active (Room). Cross-device cloud sync requires Firebase.",
                    fontSize = 11.sp,
                    color = StudioInkSubtle,
                    modifier = Modifier.padding(10.dp),
                    lineHeight = 15.sp
                )
            }
        }

        // Bottom User Profile
        Column {
            HorizontalDivider(color = StudioBorder, modifier = Modifier.padding(bottom = 10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onOpenProfileClick() }
                        .padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(StudioInk),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = user.name.firstOrNull()?.uppercaseChar()?.toString() ?: "U",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = user.name,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = user.email,
                            fontSize = 10.sp,
                            color = StudioInkFaint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(onClick = onOpenProfileClick) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = "Switch profile",
                        tint = StudioInkSubtle,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun CreateWorkspaceDialog(
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioSurface,
        title = { Text("New Isolated Workspace", style = MaterialTheme.typography.titleMedium) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Workspace Name") },
                placeholder = { Text("e.g. Client Brand B") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onCreate(name) },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = StudioInk)
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun SwitchProfileDialog(
    currentUser: StudioUser,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var name by remember { mutableStateOf(currentUser.name) }
    var email by remember { mutableStateOf(currentUser.email) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioSurface,
        title = { Text("Switch Local Studio Profile", style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Cross-device Google Sign-In requires Firebase. Switch your local offline profile below.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, email) },
                colors = ButtonDefaults.buttonColors(containerColor = StudioInk)
            ) {
                Text("Update Profile")
            }
        },
        dismissButton = {
            TextButton(onClick = { onSave("Guest Studio", "guest@crosspost.studio") }) {
                Text("Use Guest")
            }
        }
    )
}
