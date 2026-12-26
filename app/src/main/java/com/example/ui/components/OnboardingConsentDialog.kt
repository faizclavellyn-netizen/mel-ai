package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.INDONESIAN_MONTHS
import com.example.data.daysInMonth
import com.example.data.formatBirthDate
import com.example.ui.theme.AgentOrange
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MelCyan
import com.example.ui.theme.MelPink
import com.example.ui.theme.MelTheme
import com.example.ui.theme.MelViolet
import com.example.ui.theme.NewsreaderFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily

@Composable
fun OnboardingConsentDialog(
    initialDisplayName: String,
    initialBirthDay: Int,
    initialBirthMonth: Int,
    initialBirthYear: Int,
    onComplete: (displayName: String, birthDay: Int, birthMonth: Int, birthYear: Int, updatesOptIn: Boolean) -> Unit
) {
    val colors = MelTheme.colors
    var step by remember { mutableIntStateOf(0) }

    var acceptedTerms by remember { mutableStateOf(false) }
    var acceptedAiSafety by remember { mutableStateOf(false) }
    var updatesOptIn by remember { mutableStateOf(false) }

    var nameDraft by remember(initialDisplayName) { mutableStateOf(initialDisplayName.ifBlank { "" }) }
    var selectedDay by remember { mutableIntStateOf(if (initialBirthDay in 1..31) initialBirthDay else 15) }
    var selectedMonth by remember { mutableIntStateOf(if (initialBirthMonth in 1..12) initialBirthMonth else 6) }
    var selectedYear by remember { mutableIntStateOf(if (initialBirthYear in 1900..2026) initialBirthYear else 2002) }

    val canProceedStep0 = acceptedTerms && acceptedAiSafety
    val canFinishStep1 = nameDraft.trim().isNotEmpty()

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = colors.glassMenu,
            shadowElevation = 24.dp,
            border = BorderStroke(1.dp, colors.borderHairline),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .widthIn(max = 440.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header + Step Indicator
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        MelCyan.copy(alpha = 0.22f),
                                        MelViolet.copy(alpha = 0.22f),
                                        MelPink.copy(alpha = 0.22f)
                                    )
                                )
                            )
                            .border(1.dp, colors.borderHairline, RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when (step) {
                                0 -> MelIcons.ShieldCheck
                                1 -> MelIcons.Calendar
                                else -> MelIcons.Sparkle
                            },
                            contentDescription = null,
                            tint = colors.textPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        repeat(3) { idx ->
                            val w by animateDpAsState(
                                targetValue = if (idx == step) 24.dp else 8.dp,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                label = "stepPillW"
                            )
                            Box(
                                modifier = Modifier
                                    .height(6.dp)
                                    .width(w)
                                    .clip(CircleShape)
                                    .background(
                                        if (idx == step) colors.accentSolid else colors.borderSubtle
                                    )
                            )
                        }
                    }
                }

                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        val dir = if (targetState > initialState) 1 else -1
                        (fadeIn(tween(220)) + slideInHorizontally(spring(stiffness = Spring.StiffnessMediumLow)) { dir * it / 5 }) togetherWith
                            (fadeOut(tween(150)) + slideOutHorizontally(tween(180)) { -dir * it / 6 })
                    },
                    label = "onboardingStep"
                ) { currentStep ->
                    if (currentStep == 0) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Persetujuan & Kebijakan",
                                    style = TextStyle(
                                        fontFamily = NewsreaderFontFamily,
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.textPrimary
                                    )
                                )
                                Text(
                                    text = "Sebelum mulai menggunakan Mel AI, silakan tinjau dan setujui ketentuan akun di bawah ini.",
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 13.sp,
                                    lineHeight = 19.sp,
                                    color = colors.textSecondary
                                )
                            }

                            ConsentCheckCard(
                                title = "Syarat Layanan & Kebijakan Privasi",
                                subtitle = "Saya menyetujui ketentuan layanan dan pengelolaan data akun secara aman.",
                                requiredLabel = "Wajib",
                                checked = acceptedTerms,
                                onToggle = { acceptedTerms = !acceptedTerms },
                                modifier = Modifier.testTag("consent_terms_checkbox")
                            )

                            ConsentCheckCard(
                                title = "Pedoman Penggunaan AI Aman",
                                subtitle = "Saya memahami jawaban AI bersifat informatif dan tidak digunakan untuk aktivitas berbahaya.",
                                requiredLabel = "Wajib",
                                checked = acceptedAiSafety,
                                onToggle = { acceptedAiSafety = !acceptedAiSafety },
                                modifier = Modifier.testTag("consent_safety_checkbox")
                            )

                            ConsentCheckCard(
                                title = "Pembaruan Fitur & Tips",
                                subtitle = "Kirimkan info fitur baru dan panduan singkat Mel AI.",
                                requiredLabel = "Opsional",
                                checked = updatesOptIn,
                                onToggle = { updatesOptIn = !updatesOptIn },
                                modifier = Modifier.testTag("consent_updates_checkbox")
                            )

                            Spacer(Modifier.height(4.dp))

                            Button(
                                onClick = { step = 1 },
                                enabled = canProceedStep0,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.accentSolid,
                                    contentColor = colors.textInverse,
                                    disabledContainerColor = colors.bgHover,
                                    disabledContentColor = colors.textMuted
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("onboarding_next_button")
                            ) {
                                Text(
                                    text = "Lanjutkan",
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    } else if (currentStep == 1) {
                        val preview = formatBirthDate(selectedDay, selectedMonth, selectedYear)
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Lengkapi Profil Anda",
                                    style = TextStyle(
                                        fontFamily = NewsreaderFontFamily,
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.textPrimary
                                    )
                                )
                                Text(
                                    text = "Nama tampilan dan tanggal lahir akan ditampilkan di halaman profil akun Anda.",
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 13.sp,
                                    lineHeight = 19.sp,
                                    color = colors.textSecondary
                                )
                            }

                            OutlinedTextField(
                                value = nameDraft,
                                onValueChange = { nameDraft = it.take(120) },
                                label = { Text("Nama tampilan") },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onboarding_name_input")
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Tanggal Lahir",
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.textSecondary
                                )
                                BirthDatePickerRow(
                                    day = selectedDay,
                                    month = selectedMonth,
                                    year = selectedYear,
                                    onDateChange = { d, m, y ->
                                        selectedDay = d
                                        selectedMonth = m
                                        selectedYear = y
                                    }
                                )
                                if (preview.isNotEmpty()) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = colors.bgHover,
                                        border = BorderStroke(1.dp, colors.borderSubtle)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = MelIcons.Calendar,
                                                contentDescription = null,
                                                tint = colors.textSecondary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "Kelahiran: $preview",
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontSize = 11.5.sp,
                                                color = colors.textSecondary
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(4.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = { step = 0 },
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text(
                                        text = "Kembali",
                                        fontFamily = PlusJakartaSansFontFamily,
                                        color = colors.textSecondary
                                    )
                                }
                                Button(
                                    onClick = { step = 2 },
                                    enabled = canFinishStep1,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.accentSolid,
                                        contentColor = colors.textInverse,
                                        disabledContainerColor = colors.bgHover,
                                        disabledContentColor = colors.textMuted
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("onboarding_profile_next_button")
                                ) {
                                    Text(
                                        text = "Lanjutkan",
                                        fontFamily = PlusJakartaSansFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Kenali Mel AI",
                                    style = TextStyle(
                                        fontFamily = NewsreaderFontFamily,
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.textPrimary
                                    )
                                )
                                Text(
                                    text = "Tiga ruang utama siap menemani ide, kerja, dan obrolan harianmu.",
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 13.sp,
                                    lineHeight = 19.sp,
                                    color = colors.textSecondary
                                )
                            }

                            OnboardingFeatureCard(
                                icon = MelIcons.ChatBubble,
                                accent = MelCyan,
                                title = "Mode Percakapan",
                                description = "Obrolan natural, memori konteks panjang, pencarian cepat, simpan favorit, dan jawaban kode berwarna."
                            )

                            OnboardingFeatureCard(
                                icon = MelIcons.Terminal,
                                accent = AgentOrange,
                                title = "Mode Agent · Mel 4.0 Quantum",
                                description = "Coding rapi tanpa komentar, pratinjau langsung HTML/JS, dan asisten suara aman dengan konfirmasi di tanganmu."
                            )

                            OnboardingFeatureCard(
                                icon = MelIcons.Users,
                                accent = MelViolet,
                                title = "MelChat & Komunitas",
                                description = "Pesan langsung teks maupun media bersama teman lewat @username dan berbagi keahlian @skill."
                            )

                            Spacer(Modifier.height(4.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = { step = 1 },
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text(
                                        text = "Kembali",
                                        fontFamily = PlusJakartaSansFontFamily,
                                        color = colors.textSecondary
                                    )
                                }
                                Button(
                                    onClick = {
                                        val maxD = daysInMonth(selectedMonth, selectedYear)
                                        onComplete(
                                            nameDraft.trim(),
                                            selectedDay.coerceIn(1, maxD),
                                            selectedMonth.coerceIn(1, 12),
                                            selectedYear.coerceIn(1900, 2026),
                                            updatesOptIn
                                        )
                                    },
                                    enabled = canFinishStep1,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.accentSolid,
                                        contentColor = colors.textInverse,
                                        disabledContainerColor = colors.bgHover,
                                        disabledContentColor = colors.textMuted
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("onboarding_finish_button")
                                ) {
                                    Text(
                                        text = "Mulai Sekarang",
                                        fontFamily = PlusJakartaSansFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConsentCheckCard(
    title: String,
    subtitle: String,
    requiredLabel: String,
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MelTheme.colors
    val borderCol by animateColorAsState(
        targetValue = if (checked) colors.textPrimary.copy(alpha = 0.45f) else colors.borderSubtle,
        animationSpec = tween(180),
        label = "consentBorder"
    )
    val boxFill by animateColorAsState(
        targetValue = if (checked) colors.accentSolid else Color.Transparent,
        animationSpec = tween(180),
        label = "consentCheckFill"
    )

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (checked) colors.glassSurfaceHover else colors.bgHover,
        border = BorderStroke(1.dp, borderCol),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onToggle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(22.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(boxFill)
                    .border(
                        width = if (checked) 0.dp else 1.5.dp,
                        color = if (checked) Color.Transparent else colors.textMuted,
                        shape = RoundedCornerShape(7.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (checked) {
                    Icon(
                        imageVector = MelIcons.Check,
                        contentDescription = null,
                        tint = colors.textInverse,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = title,
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = requiredLabel,
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.textMuted
                    )
                }
                Text(
                    text = subtitle,
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                    color = colors.textSecondary
                )
            }
        }
    }
}

@Composable
fun BirthDatePickerRow(
    day: Int,
    month: Int,
    year: Int,
    onDateChange: (day: Int, month: Int, year: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val safeYear = if (year in 1900..2026) year else 2002
    val safeMonth = if (month in 1..12) month else 6
    val maxDay = daysInMonth(safeMonth, safeYear)
    val safeDay = day.coerceIn(1, maxDay)

    val dayOptions = remember(maxDay) { (1..maxDay).toList() }
    val yearOptions = remember { (2020 downTo 1930).toList() }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        RoundedSelectPill(
            label = "Hari",
            value = safeDay.toString(),
            options = dayOptions,
            optionLabel = { it.toString() },
            onSelect = { newDay -> onDateChange(newDay, safeMonth, safeYear) },
            modifier = Modifier
                .weight(0.75f)
                .testTag("birth_day_picker")
        )
        RoundedSelectPill(
            label = "Bulan",
            value = INDONESIAN_MONTHS[safeMonth - 1].take(3),
            options = (1..12).toList(),
            optionLabel = { INDONESIAN_MONTHS[it - 1] },
            onSelect = { newMonth ->
                val clampedDay = safeDay.coerceIn(1, daysInMonth(newMonth, safeYear))
                onDateChange(clampedDay, newMonth, safeYear)
            },
            modifier = Modifier
                .weight(1.1f)
                .testTag("birth_month_picker")
        )
        RoundedSelectPill(
            label = "Tahun",
            value = safeYear.toString(),
            options = yearOptions,
            optionLabel = { it.toString() },
            onSelect = { newYear ->
                val clampedDay = safeDay.coerceIn(1, daysInMonth(safeMonth, newYear))
                onDateChange(clampedDay, safeMonth, newYear)
            },
            modifier = Modifier
                .weight(0.95f)
                .testTag("birth_year_picker")
        )
    }
}

@Composable
private fun <T> RoundedSelectPill(
    label: String,
    value: String,
    options: List<T>,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MelTheme.colors
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Surface(
            onClick = { expanded = true },
            shape = RoundedCornerShape(16.dp),
            color = colors.glassSurface,
            border = BorderStroke(1.dp, colors.borderHairline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label,
                        fontSize = 10.sp,
                        color = colors.textMuted,
                        fontFamily = PlusJakartaSansFontFamily
                    )
                    Text(
                        text = value,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.textPrimary,
                        fontFamily = PlusJakartaSansFontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = MelIcons.ChevronDown,
                    contentDescription = "Pilih $label",
                    tint = colors.textMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = RoundedCornerShape(20.dp),
            containerColor = colors.glassMenu,
            shadowElevation = 14.dp,
            tonalElevation = 0.dp,
            border = BorderStroke(1.dp, colors.borderHairline),
            modifier = Modifier.heightIn(max = 260.dp)
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = optionLabel(option),
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 13.5.sp,
                            color = colors.textPrimary
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelect(option)
                    },
                    modifier = Modifier
                        .padding(horizontal = 6.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            }
        }
    }
}

@Composable
private fun OnboardingFeatureCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    title: String,
    description: String
) {
    val colors = MelTheme.colors
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.bgHover,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.30f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(accent.copy(alpha = if (colors.isDark) 0.18f else 0.13f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.5.sp,
                    color = colors.textPrimary
                )
                Text(
                    text = description,
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = colors.textSecondary
                )
            }
        }
    }
}

