package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AgentConnectorId
import com.example.data.AgentSkillDoc
import com.example.data.DEFAULT_PRESET_SKILLS
import com.example.data.PresetAgentSkill
import com.example.data.ToolsTab
import com.example.data.sanitizeSkillSlug
import com.example.ui.theme.AgentCyan
import com.example.ui.theme.AgentOrange
import com.example.ui.theme.AgentSky
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MelTheme
import com.example.ui.theme.NewsreaderFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily

/**
 * Full-screen Agent Tools overlay (Jelajahi / Konektor / Keahlian),
 * inspired by the user's attached reference screens and restricted to Agent mode.
 */
@Composable
fun ToolsFullScreenOverlay(
    installedSkills: List<AgentSkillDoc>,
    connectors: Map<AgentConnectorId, Boolean>,
    initialTab: ToolsTab = ToolsTab.EXPLORE,
    onInstallPreset: (PresetAgentSkill) -> Unit,
    onToggleSkill: (AgentSkillDoc, Boolean) -> Unit,
    onDeleteSkill: (AgentSkillDoc) -> Unit,
    onEditSkill: (AgentSkillDoc) -> Unit,
    onOpenCreateSkill: () -> Unit,
    onUseSkillMention: (String) -> Unit,
    onToggleConnector: (AgentConnectorId, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MelTheme.colors
    var selectedTab by remember(initialTab) { mutableStateOf(initialTab) }
    var searchExpanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    BackHandler(onBack = onDismiss)

    val pureBg = if (colors.isDark) Color.Black else Color.White
    val installedBySlug = remember(installedSkills) {
        installedSkills.associateBy { it.slug.lowercase() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(pureBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .navigationBarsPadding()
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("tools_back_button")
                    ) {
                        Icon(
                            imageVector = MelIcons.ArrowBack,
                            contentDescription = "Kembali",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Text(
                        text = "Tools",
                        fontFamily = NewsreaderFontFamily,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.textPrimary
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            searchExpanded = !searchExpanded
                            if (!searchExpanded) searchQuery = ""
                        },
                        modifier = Modifier.testTag("tools_search_toggle")
                    ) {
                        Icon(
                            imageVector = if (searchExpanded) MelIcons.Close else MelIcons.Search,
                            contentDescription = "Cari tools",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    if (selectedTab == ToolsTab.SKILLS) {
                        IconButton(
                            onClick = onOpenCreateSkill,
                            modifier = Modifier.testTag("tools_add_skill_button")
                        ) {
                            Icon(
                                imageVector = MelIcons.Plus,
                                contentDescription = "Buat keahlian khusus",
                                tint = colors.textPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            // Optional Search Bar
            AnimatedVisibility(visible = searchExpanded) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .clip(CircleShape)
                        .background(if (colors.isDark) Color(0xFF141518) else Color(0xFFF3F4F6))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = MelIcons.Search,
                        contentDescription = null,
                        tint = colors.textMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Cari konektor atau keahlian…",
                                color = colors.textMuted,
                                fontSize = 13.5.sp,
                                fontFamily = PlusJakartaSansFontFamily
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                fontFamily = PlusJakartaSansFontFamily,
                                fontSize = 13.5.sp,
                                color = colors.textPrimary
                            ),
                            cursorBrush = SolidColor(AgentOrange),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // 3 Pill Tabs: Jelajahi | Konektor | Keahlian
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ToolsTab.entries.forEach { tab ->
                    val active = tab == selectedTab
                    val pillBg = when {
                        active && colors.isDark -> Color(0xFF1C1D22)
                        active -> Color(0xFF141824)
                        else -> Color.Transparent
                    }
                    val pillText = when {
                        active -> Color.White
                        else -> colors.textMuted
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(pillBg)
                            .clickable { selectedTab = tab }
                            .padding(horizontal = 18.dp, vertical = 10.dp)
                            .testTag("tools_tab_${tab.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tab.label,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                            fontSize = 14.sp,
                            color = pillText
                        )
                    }
                }
            }

            // Tab Body
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                label = "toolsTabContent",
                modifier = Modifier.weight(1f)
            ) { tab ->
                when (tab) {
                    ToolsTab.EXPLORE -> ExploreToolsTab(
                        query = searchQuery,
                        installedBySlug = installedBySlug,
                        onInstallPreset = onInstallPreset,
                        onToggleSkill = onToggleSkill,
                        onUseSkillMention = onUseSkillMention
                    )
                    ToolsTab.CONNECTORS -> ConnectorsToolsTab(
                        query = searchQuery,
                        connectors = connectors,
                        onToggleConnector = onToggleConnector
                    )
                    ToolsTab.SKILLS -> SkillsToolsTab(
                        query = searchQuery,
                        installedSkills = installedSkills,
                        onInstallPreset = onInstallPreset,
                        onToggleSkill = onToggleSkill,
                        onDeleteSkill = onDeleteSkill,
                        onEditSkill = onEditSkill,
                        onOpenCreateSkill = onOpenCreateSkill,
                        onUseSkillMention = onUseSkillMention
                    )
                }
            }
        }
    }
}

@Composable
private fun ExploreToolsTab(
    query: String,
    installedBySlug: Map<String, AgentSkillDoc>,
    onInstallPreset: (PresetAgentSkill) -> Unit,
    onToggleSkill: (AgentSkillDoc, Boolean) -> Unit,
    onUseSkillMention: (String) -> Unit
) {
    val colors = MelTheme.colors
    val q = query.trim().lowercase()
    val filtered = remember(q) {
        if (q.isEmpty()) DEFAULT_PRESET_SKILLS
        else DEFAULT_PRESET_SKILLS.filter {
            it.title.lowercase().contains(q) ||
                it.slug.lowercase().contains(q) ||
                it.description.lowercase().contains(q)
        }
    }
    val grouped = remember(filtered) { filtered.groupBy { it.category } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        item {
            Text(
                text = "Sesuaikan Mel Agent Anda",
                fontFamily = NewsreaderFontFamily,
                fontSize = 26.sp,
                color = colors.textPrimary,
                letterSpacing = (-0.3).sp
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Tambahkan keahlian siap pakai agar Agent bekerja sesuai alur Anda. Panggil cepat dengan @nama di chat Agent.",
                fontFamily = PlusJakartaSansFontFamily,
                fontSize = 13.5.sp,
                lineHeight = 19.sp,
                color = colors.textMuted
            )
            Spacer(Modifier.height(14.dp))
        }

        if (grouped.isEmpty()) {
            item {
                EmptyToolsMessage("Tidak ada tools yang cocok dengan pencarian.")
            }
        } else {
            grouped.forEach { (category, items) ->
                item(key = "cat_$category") {
                    Text(
                        text = category,
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(top = 12.dp, bottom = 6.dp)
                    )
                }
                items(items, key = { "explore_${it.slug}" }) { preset ->
                    val existing = installedBySlug[preset.slug.lowercase()]
                    val isInstalled = existing != null
                    ToolListRow(
                        icon = presetIconFor(preset.slug),
                        badgeColor = Color(preset.accentHex),
                        title = preset.title,
                        subtitle = preset.description,
                        trailing = {
                            IconButton(
                                onClick = {
                                    if (existing == null) onInstallPreset(preset)
                                    else onToggleSkill(existing, !existing.enabled)
                                }
                            ) {
                                Icon(
                                    imageVector = if (isInstalled && existing.enabled) MelIcons.Check else MelIcons.Plus,
                                    contentDescription = if (isInstalled) "Terpasang" else "Pasang keahlian",
                                    tint = if (isInstalled && existing.enabled) AgentCyan else colors.textPrimary,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        },
                        onClick = {
                            if (isInstalled) onUseSkillMention("@${preset.slug}")
                            else onInstallPreset(preset)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ConnectorsToolsTab(
    query: String,
    connectors: Map<AgentConnectorId, Boolean>,
    onToggleConnector: (AgentConnectorId, Boolean) -> Unit
) {
    val colors = MelTheme.colors
    val q = query.trim().lowercase()
    val filtered = remember(q) {
        if (q.isEmpty()) AgentConnectorId.entries
        else AgentConnectorId.entries.filter {
            it.title.lowercase().contains(q) || it.description.lowercase().contains(q)
        }
    }
    val activeCount = filtered.count { connectors[it] ?: it.defaultEnabled }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Text(
                text = "Konektor",
                fontFamily = NewsreaderFontFamily,
                fontSize = 26.sp,
                color = colors.textPrimary,
                letterSpacing = (-0.3).sp
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Kelola kemampuan bawaan Mel Runtime yang terhubung langsung dengan Mel Agent.",
                fontFamily = PlusJakartaSansFontFamily,
                fontSize = 13.5.sp,
                lineHeight = 19.sp,
                color = colors.textMuted
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = "Aktif ($activeCount/${filtered.size})",
                fontFamily = PlusJakartaSansFontFamily,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.textSecondary,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }

        if (filtered.isEmpty()) {
            item { EmptyToolsMessage("Tidak ada konektor yang cocok.") }
        } else {
            items(filtered, key = { it.key }) { id ->
                val enabled = connectors[id] ?: id.defaultEnabled
                val accent = when (id) {
                    AgentConnectorId.RUNTIME_PREVIEW -> AgentCyan
                    AgentConnectorId.TERMINAL -> AgentOrange
                    AgentConnectorId.DOC_ATTACH -> AgentSky
                    AgentConnectorId.VOICE_DICTATION -> Color(0xFFEC4899)
                    AgentConnectorId.TTS_SPEAKER -> Color(0xFF10B981)
                }
                val icon = when (id) {
                    AgentConnectorId.RUNTIME_PREVIEW -> MelIcons.Layers
                    AgentConnectorId.TERMINAL -> MelIcons.Terminal
                    AgentConnectorId.DOC_ATTACH -> MelIcons.FileDoc
                    AgentConnectorId.VOICE_DICTATION -> MelIcons.Mic
                    AgentConnectorId.TTS_SPEAKER -> MelIcons.Sparkle
                }
                ToolListRow(
                    icon = icon,
                    badgeColor = accent,
                    title = id.title,
                    subtitle = id.description,
                    trailing = {
                        Switch(
                            checked = enabled,
                            onCheckedChange = { onToggleConnector(id, it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = AgentOrange,
                                uncheckedThumbColor = colors.textMuted,
                                uncheckedTrackColor = if (colors.isDark) Color(0xFF1F2127) else Color(0xFFE5E7EB),
                                uncheckedBorderColor = Color.Transparent
                            )
                        )
                    },
                    onClick = { onToggleConnector(id, !enabled) }
                )
            }
        }
    }
}

@Composable
private fun SkillsToolsTab(
    query: String,
    installedSkills: List<AgentSkillDoc>,
    onInstallPreset: (PresetAgentSkill) -> Unit,
    onToggleSkill: (AgentSkillDoc, Boolean) -> Unit,
    onDeleteSkill: (AgentSkillDoc) -> Unit,
    onEditSkill: (AgentSkillDoc) -> Unit,
    onOpenCreateSkill: () -> Unit,
    onUseSkillMention: (String) -> Unit
) {
    val colors = MelTheme.colors
    val q = query.trim().lowercase()

    val filteredInstalled = remember(installedSkills, q) {
        installedSkills.filter {
            q.isEmpty() ||
                it.slug.lowercase().contains(q) ||
                it.title.lowercase().contains(q) ||
                it.description.lowercase().contains(q)
        }
    }
    val installedSlugs = remember(installedSkills) {
        installedSkills.map { it.slug.lowercase() }.toSet()
    }
    val availablePresets = remember(installedSlugs, q) {
        DEFAULT_PRESET_SKILLS.filter {
            it.slug.lowercase() !in installedSlugs && (
                q.isEmpty() ||
                    it.slug.lowercase().contains(q) ||
                    it.title.lowercase().contains(q) ||
                    it.description.lowercase().contains(q)
                )
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Keahlian",
                        fontFamily = NewsreaderFontFamily,
                        fontSize = 26.sp,
                        color = colors.textPrimary,
                        letterSpacing = (-0.3).sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Beri tahu Mel Agent cara menyelesaikan tugas. Panggil dengan @nama atau @buat di chat.",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp,
                        color = colors.textMuted
                    )
                }
            }
            Spacer(Modifier.height(14.dp))

            // Quick Create Button matching "+" flow
            Surface(
                onClick = onOpenCreateSkill,
                shape = RoundedCornerShape(16.dp),
                color = if (colors.isDark) Color(0xFF14151A) else Color(0xFFF4F5F7),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_custom_skill_card")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(AgentOrange.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = MelIcons.Plus,
                            contentDescription = null,
                            tint = AgentOrange,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Buat keahlian khusus",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Simpan instruksi permanen dengan nama @khusus Anda",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 12.sp,
                            color = colors.textMuted
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }

        item {
            Text(
                text = "Diinstal (${filteredInstalled.size})",
                fontFamily = PlusJakartaSansFontFamily,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.textSecondary,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }

        if (filteredInstalled.isEmpty()) {
            item {
                Text(
                    text = "Belum ada keahlian yang terpasang. Tambah dari tombol di atas atau daftar di bawah.",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 12.5.sp,
                    color = colors.textMuted,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
        } else {
            items(filteredInstalled, key = { "inst_${it.slug}" }) { skill ->
                InstalledSkillRow(
                    skill = skill,
                    onToggle = { onToggleSkill(skill, !skill.enabled) },
                    onUse = { onUseSkillMention("@${skill.slug}") },
                    onEdit = { onEditSkill(skill) },
                    onDelete = { onDeleteSkill(skill) }
                )
            }
        }

        if (availablePresets.isNotEmpty()) {
            item {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Rekomendasi (${availablePresets.size})",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
            items(availablePresets, key = { "rec_${it.slug}" }) { preset ->
                ToolListRow(
                    icon = MelIcons.SkillDoc,
                    badgeColor = colors.textSecondary,
                    title = preset.slug,
                    subtitle = preset.description,
                    isMonoTitle = true,
                    trailing = {
                        IconButton(onClick = { onInstallPreset(preset) }) {
                            Icon(
                                imageVector = MelIcons.Plus,
                                contentDescription = "Pasang ${preset.slug}",
                                tint = colors.textPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    },
                    onClick = { onInstallPreset(preset) }
                )
            }
        }
    }
}

@Composable
private fun InstalledSkillRow(
    skill: AgentSkillDoc,
    onToggle: () -> Unit,
    onUse: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = MelTheme.colors
    var menuOpen by remember { mutableStateOf(false) }

    ToolListRow(
        icon = MelIcons.SkillDoc,
        badgeColor = if (skill.enabled) AgentCyan else colors.textMuted,
        title = skill.slug,
        subtitle = skill.description.ifBlank { skill.instructions.take(90) },
        isMonoTitle = true,
        badgeText = if (skill.enabled) "AKTIF" else null,
        trailing = {
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(
                        imageVector = MelIcons.MoreHorizontal,
                        contentDescription = "Opsi keahlian",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(19.dp)
                    )
                }
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false },
                    shape = RoundedCornerShape(18.dp),
                    containerColor = colors.glassMenu,
                    border = BorderStroke(1.dp, colors.borderHairline)
                ) {
                    DropdownMenuItem(
                        text = { Text("Gunakan @${skill.slug}", fontFamily = PlusJakartaSansFontFamily, fontSize = 13.5.sp) },
                        onClick = {
                            menuOpen = false
                            onUse()
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                if (skill.enabled) "Nonaktifkan" else "Aktifkan",
                                fontFamily = PlusJakartaSansFontFamily,
                                fontSize = 13.5.sp
                            )
                        },
                        onClick = {
                            menuOpen = false
                            onToggle()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Edit instruksi", fontFamily = PlusJakartaSansFontFamily, fontSize = 13.5.sp) },
                        onClick = {
                            menuOpen = false
                            onEdit()
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                "Hapus",
                                color = colors.danger,
                                fontFamily = PlusJakartaSansFontFamily,
                                fontSize = 13.5.sp
                            )
                        },
                        onClick = {
                            menuOpen = false
                            onDelete()
                        }
                    )
                }
            }
        },
        onClick = onUse
    )
}

@Composable
private fun ToolListRow(
    icon: ImageVector,
    badgeColor: Color,
    title: String,
    subtitle: String,
    isMonoTitle: Boolean = false,
    badgeText: String? = null,
    trailing: @Composable () -> Unit,
    onClick: () -> Unit
) {
    val colors = MelTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(badgeColor.copy(alpha = if (colors.isDark) 0.18f else 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = badgeColor,
                modifier = Modifier.size(21.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = title,
                    fontFamily = if (isMonoTitle) JetBrainsMonoFontFamily else PlusJakartaSansFontFamily,
                    fontSize = if (isMonoTitle) 14.sp else 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (badgeText != null) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(AgentCyan.copy(alpha = 0.16f))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = badgeText,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = AgentCyan,
                            fontFamily = JetBrainsMonoFontFamily
                        )
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontFamily = PlusJakartaSansFontFamily,
                fontSize = 12.5.sp,
                lineHeight = 16.sp,
                color = colors.textMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        trailing()
    }
}

@Composable
private fun EmptyToolsMessage(text: String) {
    Text(
        text = text,
        fontFamily = PlusJakartaSansFontFamily,
        fontSize = 13.sp,
        color = MelTheme.colors.textMuted,
        modifier = Modifier.padding(vertical = 24.dp)
    )
}

private fun presetIconFor(slug: String): ImageVector = when (slug) {
    "ui-glassmorphism" -> MelIcons.Layers
    "web-landing-page" -> MelIcons.Sparkle
    "game-html5" -> MelIcons.Bolt
    "android-compose" -> MelIcons.Terminal
    "debug-senior" -> MelIcons.ShieldCheck
    "api-architect" -> MelIcons.Connector
    "copywriting-id" -> MelIcons.Edit
    else -> MelIcons.SkillDoc
}

@Composable
fun CreateEditSkillDialog(
    editingSkill: AgentSkillDoc?,
    onSave: (slug: String, title: String, description: String, instructions: String, category: String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MelTheme.colors
    var slug by remember(editingSkill) { mutableStateOf(editingSkill?.slug.orEmpty()) }
    var title by remember(editingSkill) { mutableStateOf(editingSkill?.title.orEmpty()) }
    var description by remember(editingSkill) { mutableStateOf(editingSkill?.description.orEmpty()) }
    var instructions by remember(editingSkill) { mutableStateOf(editingSkill?.instructions.orEmpty()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = if (colors.isDark) Color(0xFF121318) else Color.White,
        title = {
            Text(
                text = if (editingSkill == null) "Buat Keahlian Khusus" else "Edit Keahlian",
                fontFamily = NewsreaderFontFamily,
                fontSize = 22.sp,
                color = colors.textPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = slug,
                    onValueChange = {
                        if (editingSkill == null) {
                            slug = sanitizeSkillSlug(it)
                            errorText = null
                        }
                    },
                    enabled = editingSkill == null,
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    label = { Text("Nama panggilan (@slug)") },
                    placeholder = { Text("mis. desain-dashboard-pro") },
                    supportingText = {
                        Text("Dipanggil lewat @${slug.ifBlank { "nama-keahlian" }} di mode Agent")
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(80) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    label = { Text("Judul") },
                    placeholder = { Text("Desain Dashboard Pro") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(240) },
                    maxLines = 2,
                    shape = RoundedCornerShape(14.dp),
                    label = { Text("Deskripsi singkat") },
                    placeholder = { Text("Membuat UI dashboard rapi dan responsif") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = instructions,
                    onValueChange = {
                        instructions = it.take(4000)
                        errorText = null
                    },
                    minLines = 3,
                    maxLines = 7,
                    shape = RoundedCornerShape(14.dp),
                    label = { Text("Instruksi / System Prompt") },
                    placeholder = { Text("Jelaskan gaya kode, struktur output, atau aturan yang wajib diikuti Mel Agent…") },
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        color = colors.danger,
                        fontSize = 12.sp,
                        fontFamily = PlusJakartaSansFontFamily
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanSlug = sanitizeSkillSlug(slug.ifBlank { title })
                    when {
                        cleanSlug.length < 2 -> errorText = "Isi nama panggilan minimal 2 karakter."
                        instructions.trim().isEmpty() -> errorText = "Instruksi keahlian wajib diisi."
                        else -> onSave(
                            cleanSlug,
                            title.trim().ifBlank { cleanSlug },
                            description.trim(),
                            instructions.trim(),
                            editingSkill?.category ?: "Kustom"
                        )
                    }
                },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AgentOrange,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("save_custom_skill_button")
            ) {
                Text("Simpan", fontFamily = PlusJakartaSansFontFamily, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", color = colors.textMuted, fontFamily = PlusJakartaSansFontFamily)
            }
        }
    )
}
