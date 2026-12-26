package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.data.BlobMood
import com.example.data.MAX_MEL_CREDITS
import com.example.data.MelModelMode
import com.example.ui.theme.AgentOrange
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MelCyan
import com.example.ui.theme.MelPink
import com.example.ui.theme.MelTheme
import com.example.ui.theme.MelViolet
import com.example.ui.theme.NewsreaderFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

private data class AboutFeatureSpec(
    val icon: ImageVector,
    val title: String,
    val description: String,
    val accent: Color
)

private data class AboutPillarSpec(
    val letter: String,
    val title: String,
    val subtitle: String,
    val description: String,
    val accent: Color
)

private val MEL_PILLARS = listOf(
    AboutPillarSpec(
        letter = "M",
        title = "Modular",
        subtitle = "Arsitektur fleksibel sesuai kebutuhan",
        description = "Kombinasikan mode Percakapan atau Agent, pilih model komputasi yang paling pas, lalu pasang atau rancang modul keahlian (@skill) tanpa membebani alur kerja Anda.",
        accent = MelCyan
    ),
    AboutPillarSpec(
        letter = "E",
        title = "Execution",
        subtitle = "Bukan sekadar menjawab teks",
        description = "Ubah ide menjadi hasil nyata. Mel AI mampu menyusun kode antarmuka interaktif, menjalankannya langsung di Mel Sandbox, membaca log Terminal, hingga memproses lampiran foto, dokumen, dan suara.",
        accent = AgentOrange
    ),
    AboutPillarSpec(
        letter = "L",
        title = "Learning",
        subtitle = "Penalaran adaptif & terstruktur",
        description = "Dilengkapi alur berpikir bertahap (Chain of Thought), riwayat percakapan yang terorganisir, serta instruksi kustom yang membantu Mel AI memahami gaya kerja Anda dari waktu ke waktu.",
        accent = MelViolet
    )
)

private val MEL_FEATURES = listOf(
    AboutFeatureSpec(
        icon = MelIcons.Sparkle,
        title = "Mode Percakapan & Agent",
        description = "Beralih cepat antara obrolan harian yang santai dan mode Agent dengan penalaran bertahap untuk penyelesaian tugas terstruktur.",
        accent = MelCyan
    ),
    AboutFeatureSpec(
        icon = MelIcons.Tools,
        title = "Tools, @skill & Konektor",
        description = "Pasang preset keahlian atau buat instruksi kustom sendiri. Panggil lewat mention @nama-skill dan bagikan langsung ke sesama pengguna.",
        accent = AgentOrange
    ),
    AboutFeatureSpec(
        icon = MelIcons.Terminal,
        title = "Mel Sandbox & Terminal",
        description = "Pratinjau langsung HTML, CSS, dan JavaScript di dalam aplikasi lengkap dengan tampilan kode dan konsol log real-time.",
        accent = MelViolet
    ),
    AboutFeatureSpec(
        icon = MelIcons.Camera,
        title = "Multimodal & Suara",
        description = "Lampirkan gambar dari kamera atau galeri, unggah file teks maupun kode, gunakan dikte suara Bahasa Indonesia, dan dengarkan jawaban dengan TTS.",
        accent = MelPink
    ),
    AboutFeatureSpec(
        icon = MelIcons.Users,
        title = "MelChat Sosial & Kontak Mutual",
        description = "Ruang pesan langsung (DM) teks murni dan catatan status singkat. Cari akun lewat @username dan saling mengikuti untuk otomatis menjadi kontak.",
        accent = MelCyan
    ),
    AboutFeatureSpec(
        icon = MelIcons.Gallery,
        title = "Profil Kustom & Fluid Glass UI",
        description = "Atur foto profil, banner foto maupun video dalam satu set, bio, dan tanggal lahir dengan tampilan kaca bening adaptif mode terang dan gelap.",
        accent = MelViolet
    ),
    AboutFeatureSpec(
        icon = MelIcons.Megaphone,
        title = "Pemberitahuan Resmi Owner",
        description = "Dapatkan info pembaruan, status server, dan pengumuman resmi dari owner/DEV lewat popup pill interaktif serta panel notifikasi Android.",
        accent = AgentOrange
    )
)

private val MEL_PRIVACY_POINTS = listOf(
    "Masuk aman menggunakan akun Google tanpa menyimpan kata sandi lokal.",
    "Pencarian MelChat hanya berdasarkan @username—akun pengguna lain tidak ditampilkan bebas sebelum dicari.",
    "Dilengkapi kontrol keamanan penuh untuk memblokir dan melaporkan pengguna di MelChat.",
    "Pemilih media memakai pemilih foto sistem tanpa meminta izin penyimpanan luas.",
    "Panel notifikasi Android hanya mengirim pesan langsung MelChat (dengan balas cepat) dan pengumuman resmi owner seperti pembaruan & status server."
)

private data class RoadmapMilestoneSpec(
    val phase: String,
    val window: String,
    val summary: String,
    val accent: Color,
    val isActive: Boolean = false
)

private val MEL_ROADMAP_MILESTONES = listOf(
    RoadmapMilestoneSpec(
        phase = "Fase 1 · Fondasi Kokoh (v1.0.x)",
        window = "Q1 2027",
        summary = "Stabilitas chat & streaming tanpa glitch, kode berwarna dengan tombol salin cepat, panduan notifikasi lintas HP, dan polesan Liquid Glass.",
        accent = MelCyan
    ),
    RoadmapMilestoneSpec(
        phase = "Fase 2 · Kecerdasan & Agent (v1.1)",
        window = "Q2–Q3 2027",
        summary = "Memori konteks panjang, pencarian riwayat, suara lebih responsif, dan pengalaman multimodal yang semakin mulus.",
        accent = MelViolet
    ),
    RoadmapMilestoneSpec(
        phase = "Fase 3 · Ekosistem Sosial (v1.3)",
        window = "Q4 2027",
        summary = "Logo & ikon rounded baru, splash Droplet Merge, blob slime ekspresif, Share Card karya AI, What's New, arsip owner, mute MelChat, serta optimasi 60Hz–120Hz hemat baterai.",
        accent = AgentOrange,
        isActive = true
    ),
    RoadmapMilestoneSpec(
        phase = "Fase 4 · Beta Publik (v1.8–v1.9)",
        window = "Q1–Q2 2028",
        summary = "Uji coba bertahap, penguatan keamanan, freeze fitur besar, dan kesiapan distribusi untuk lonjakan pengguna.",
        accent = MelPink
    ),
    RoadmapMilestoneSpec(
        phase = "Grand Launch v2.0.0",
        window = "08 Agu 2028",
        summary = "Peluncuran stabil penuh Mel AI sebagai pencapaian utama dan tonggak distribusi resmi.",
        accent = MelCyan
    )
)

/**
 * Full-screen editorial "Tentang Mel AI" page explaining Modular Execution Learning,
 * models, capabilities, MelChat, privacy principles, and app version metadata.
 */
@Composable
fun AboutMelScreen(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onDismiss() }

    val colors = MelTheme.colors
    val scope = rememberCoroutineScope()
    var blobMood by remember { mutableStateOf(BlobMood.IDLE) }
    val versionLabel = remember {
        "v${BuildConfig.VERSION_NAME}"
    }
    val formattedMaxCredits = remember {
        NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID")).format(MAX_MEL_CREDITS)
    }
    val conicAccent = remember {
        listOf(MelCyan, MelViolet, MelPink, Color(0xFF38BDF8), MelCyan)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgPage)
            .testTag("about_mel_screen")
    ) {
        LiquidBackdrop(isAgentMode = false)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .navigationBarsPadding()
        ) {
            // Sticky Header Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("about_back_button")
                    ) {
                        Icon(
                            imageVector = MelIcons.ArrowBack,
                            contentDescription = "Kembali dari Tentang Mel AI",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Text(
                        text = "Tentang Aplikasi",
                        fontFamily = NewsreaderFontFamily,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.textPrimary
                    )
                }

                FluidGlassPill(
                    shadowElevation = 2.dp,
                    modifier = Modifier.testTag("about_version_chip")
                ) {
                    Text(
                        text = versionLabel,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                    )
                }
            }

            HorizontalDivider(color = colors.borderSubtle)

            // Responsive centered scrollable content
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Hero Section
                    item(key = "about_hero") {
                        FluidGlassCard(
                            cornerRadius = 28.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 22.dp, vertical = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                MelBlobCanvas(
                                    mood = blobMood,
                                    isAgentMode = false,
                                    isDarkMode = colors.isDark,
                                    size = 112.dp,
                                    onClick = {
                                        blobMood = BlobMood.HAPPY
                                        scope.launch {
                                            delay(1600)
                                            blobMood = BlobMood.IDLE
                                        }
                                    }
                                )

                                Text(
                                    text = "Mel AI",
                                    style = TextStyle(
                                        fontFamily = NewsreaderFontFamily,
                                        fontSize = 36.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.textPrimary
                                    ),
                                    textAlign = TextAlign.Center
                                )

                                RotatingConicBorderPill(
                                    gradientColors = conicAccent,
                                    borderWidth = 1.4.dp,
                                    rotationDurationMs = 7000
                                ) {
                                    Text(
                                        text = "Modular Execution Learning",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                    )
                                }

                                Text(
                                    text = "Asisten kecerdasan buatan modular yang menyatukan penalaran adaptif, eksekusi alat nyata, ruang kerja kode interaktif, dan komunikasi komunitas dalam satu antarmuka kaca bening yang tenang.",
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 13.5.sp,
                                    lineHeight = 20.5.sp,
                                    color = colors.textSecondary,
                                    textAlign = TextAlign.Center
                                )

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                                ) {
                                    HeroMetaPill(label = "3 Model AI")
                                    HeroMetaPill(label = "Sandbox")
                                    HeroMetaPill(label = "MelChat")
                                }
                            }
                        }
                    }

                    // Concept Section: Apa itu Modular Execution Learning?
                    item(key = "about_concept_header") {
                        AboutSectionHeader(
                            eyebrow = "FILOSOFI & KONSEP",
                            title = "Apa itu Mel AI?"
                        )
                    }

                    item(key = "about_concept_body") {
                        FluidGlassCard(
                            cornerRadius = 24.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Text(
                                    text = "Mel AI adalah singkatan dari Modular Execution Learning — pendekatan ruang kerja AI yang tidak hanya memberi jawaban, tetapi merakit komponen yang tepat untuk membantu Anda berpikir, mengeksekusi, dan belajar lebih cepat di perangkat mobile.",
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 13.5.sp,
                                    lineHeight = 20.5.sp,
                                    color = colors.textSecondary
                                )

                                HorizontalDivider(color = colors.borderSubtle)

                                MEL_PILLARS.forEachIndexed { idx, pillar ->
                                    PillarRow(pillar = pillar)
                                    if (idx != MEL_PILLARS.lastIndex) {
                                        HorizontalDivider(color = colors.borderSubtle)
                                    }
                                }
                            }
                        }
                    }

                    // Models Section
                    item(key = "about_models_header") {
                        AboutSectionHeader(
                            eyebrow = "MESIN PENALARAN",
                            title = "Pilihan Model & Mel Coin"
                        )
                    }

                    item(key = "about_models_body") {
                        FluidGlassCard(
                            cornerRadius = 24.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                MelModelMode.entries.forEachIndexed { idx, mode ->
                                    val detailCopy = when (mode) {
                                        MelModelMode.MEL_4_QUANTUM ->
                                            "Dirancang untuk penalaran mendalam, perancangan arsitektur, coding kompleks, dan analisis bertahap."
                                        MelModelMode.MEL_35_QUANTUM ->
                                            "Pilihan seimbang antara kecepatan dan ketelitian untuk pengembangan kode, penulisan, serta tugas harian."
                                        MelModelMode.MEL_3_LYRIA ->
                                            "Respons sangat cepat dengan latensi rendah dan hemat kredit untuk ide instan maupun tanya-jawab singkat."
                                    }
                                    val iconVec = when (mode) {
                                        MelModelMode.MEL_4_QUANTUM -> MelIcons.Sparkle
                                        MelModelMode.MEL_35_QUANTUM -> MelIcons.Layers
                                        MelModelMode.MEL_3_LYRIA -> MelIcons.Bolt
                                    }
                                    val accent = when (mode) {
                                        MelModelMode.MEL_4_QUANTUM -> MelViolet
                                        MelModelMode.MEL_35_QUANTUM -> MelCyan
                                        MelModelMode.MEL_3_LYRIA -> AgentOrange
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(accent.copy(alpha = if (colors.isDark) 0.16f else 0.12f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = iconVec,
                                                contentDescription = null,
                                                tint = accent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = mode.displayName,
                                                    fontFamily = PlusJakartaSansFontFamily,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = colors.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                FluidGlassPill {
                                                    Text(
                                                        text = "-${mode.creditCost} Coin",
                                                        fontFamily = JetBrainsMonoFontFamily,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = colors.textSecondary,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = mode.description,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontSize = 11.sp,
                                                color = accent
                                            )
                                            Text(
                                                text = detailCopy,
                                                fontFamily = PlusJakartaSansFontFamily,
                                                fontSize = 12.5.sp,
                                                lineHeight = 18.sp,
                                                color = colors.textSecondary
                                            )
                                        }
                                    }

                                    if (idx != MelModelMode.entries.lastIndex) {
                                        HorizontalDivider(color = colors.borderSubtle)
                                    }
                                }

                                HorizontalDivider(color = colors.borderSubtle)

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    MelCoinIcon(size = 20.dp)
                                    Text(
                                        text = "Setiap akun memperoleh hingga $formattedMaxCredits Mel Coin yang otomatis terisi ulang setiap 24 jam.",
                                        fontFamily = PlusJakartaSansFontFamily,
                                        fontSize = 12.sp,
                                        lineHeight = 17.sp,
                                        color = colors.textMuted
                                    )
                                }
                            }
                        }
                    }

                    // Key Features Section
                    item(key = "about_features_header") {
                        AboutSectionHeader(
                            eyebrow = "EKOSISTEM FITUR",
                            title = "Kemampuan Lengkap Mel AI"
                        )
                    }

                    item(key = "about_features_body") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            MEL_FEATURES.forEach { feature ->
                                FeatureRowCard(feature = feature)
                            }
                        }
                    }

                    // Security & Privacy Section
                    item(key = "about_privacy_header") {
                        AboutSectionHeader(
                            eyebrow = "KEAMANAN & PRIVASI",
                            title = "Dirancang Aman & Transparan"
                        )
                    }

                    item(key = "about_privacy_body") {
                        FluidGlassCard(
                            cornerRadius = 24.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(colors.bgActive),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = MelIcons.Lock,
                                            contentDescription = null,
                                            tint = colors.textPrimary,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                    Text(
                                        text = "Prinsip Perlindungan Pengguna",
                                        fontFamily = PlusJakartaSansFontFamily,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textPrimary
                                    )
                                }

                                MEL_PRIVACY_POINTS.forEach { point ->
                                    Row(
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                                    ) {
                                        Icon(
                                            imageVector = MelIcons.ShieldCheck,
                                            contentDescription = null,
                                            tint = MelCyan,
                                            modifier = Modifier
                                                .padding(top = 2.dp)
                                                .size(15.dp)
                                        )
                                        Text(
                                            text = point,
                                            fontFamily = PlusJakartaSansFontFamily,
                                            fontSize = 12.8.sp,
                                            lineHeight = 18.5.sp,
                                            color = colors.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Roadmap & Changelog Section
                    item(key = "about_roadmap_header") {
                        AboutSectionHeader(
                            eyebrow = "PETA JALAN & CATATAN RILIS",
                            title = "Menuju 8 Agustus 2028"
                        )
                    }

                    item(key = "about_roadmap_card") {
                        FluidGlassCard(
                            cornerRadius = 24.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("about_roadmap_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Pembaruan Terbaru",
                                        fontFamily = PlusJakartaSansFontFamily,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textPrimary
                                    )
                                    FluidGlassPill(selected = true, accentTint = MelCyan) {
                                        Text(
                                            text = versionLabel,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MelCyan,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "• Streaming jawaban lebih bersih tanpa dobel atau bayangan terpisah.\n• Model Mode Agent terkunci khusus di Mel 4.0 Quantum dengan coding rapi tanpa komentar.\n• Kode berwarna ala IDE di chat dan pratinjau sandbox lengkap dengan konfirmasi salin.\n• Panduan notifikasi & optimasi baterai lintas merek HP di Pengaturan.",
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 12.5.sp,
                                    lineHeight = 18.5.sp,
                                    color = colors.textSecondary
                                )

                                HorizontalDivider(color = colors.borderSubtle)

                                MEL_ROADMAP_MILESTONES.forEachIndexed { idx, milestone ->
                                    RoadmapMilestoneRow(milestone = milestone)
                                    if (idx != MEL_ROADMAP_MILESTONES.lastIndex) {
                                        HorizontalDivider(color = colors.borderSubtle)
                                    }
                                }
                            }
                        }
                    }

                    // Developer & Metadata Card
                    item(key = "about_meta_header") {
                        AboutSectionHeader(
                            eyebrow = "INFORMASI RILIS",
                            title = "Identitas Aplikasi"
                        )
                    }

                    item(key = "about_meta_card") {
                        FluidGlassCard(
                            cornerRadius = 24.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MetaInfoRow(label = "Nama Aplikasi", value = "Mel AI")
                                HorizontalDivider(color = colors.borderSubtle)
                                MetaInfoRow(label = "Akronim", value = "Modular Execution Learning")
                                HorizontalDivider(color = colors.borderSubtle)
                                MetaInfoRow(
                                    label = "Versi",
                                    value = "${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})"
                                )
                                HorizontalDivider(color = colors.borderSubtle)
                                MetaInfoRow(label = "Pengembang", value = "RIZVERSE.ID")
                                HorizontalDivider(color = colors.borderSubtle)
                                MetaInfoRow(label = "Platform", value = "Android Native")
                            }
                        }
                    }

                    // Bottom Action & Copyright Footer
                    item(key = "about_footer") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp, bottom = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            FluidGlassPill(
                                selected = true,
                                onClick = onDismiss,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("about_done_button")
                            ) {
                                Text(
                                    text = "Kembali ke Mel AI",
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary
                                )
                            }

                            Text(
                                text = "©2028 MEL AI | RIZVERSE.ID",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                color = colors.textMuted,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AboutSectionHeader(
    eyebrow: String,
    title: String
) {
    val colors = MelTheme.colors
    Column(
        modifier = Modifier.padding(start = 4.dp, top = 6.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = eyebrow,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp,
            color = colors.textMuted
        )
        Text(
            text = title,
            fontFamily = NewsreaderFontFamily,
            fontSize = 22.sp,
            fontWeight = FontWeight.Medium,
            color = colors.textPrimary
        )
    }
}

@Composable
private fun HeroMetaPill(label: String) {
    FluidGlassPill {
        Text(
            text = label,
            fontFamily = PlusJakartaSansFontFamily,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            color = MelTheme.colors.textSecondary,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun PillarRow(pillar: AboutPillarSpec) {
    val colors = MelTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(pillar.accent.copy(alpha = if (colors.isDark) 0.18f else 0.13f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = pillar.letter,
                fontFamily = NewsreaderFontFamily,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = pillar.accent
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = pillar.title,
                fontFamily = PlusJakartaSansFontFamily,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.textPrimary
            )
            Text(
                text = pillar.subtitle,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.5.sp,
                color = pillar.accent
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = pillar.description,
                fontFamily = PlusJakartaSansFontFamily,
                fontSize = 12.8.sp,
                lineHeight = 18.5.sp,
                color = colors.textSecondary
            )
        }
    }
}

@Composable
private fun FeatureRowCard(feature: AboutFeatureSpec) {
    val colors = MelTheme.colors
    FluidGlassCard(
        cornerRadius = 20.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(feature.accent.copy(alpha = if (colors.isDark) 0.16f else 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = feature.icon,
                    contentDescription = null,
                    tint = feature.accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = feature.title,
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary
                )
                Text(
                    text = feature.description,
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                    color = colors.textSecondary
                )
            }
        }
    }
}

@Composable
private fun MetaInfoRow(
    label: String,
    value: String
) {
    val colors = MelTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontFamily = PlusJakartaSansFontFamily,
            fontSize = 12.5.sp,
            color = colors.textMuted
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun RoadmapMilestoneRow(milestone: RoadmapMilestoneSpec) {
    val colors = MelTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .padding(top = 5.dp)
                .size(if (milestone.isActive) 10.dp else 8.dp)
                .clip(CircleShape)
                .background(
                    if (milestone.isActive) milestone.accent else milestone.accent.copy(alpha = 0.55f)
                )
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = milestone.phase,
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 13.sp,
                    fontWeight = if (milestone.isActive) FontWeight.Bold else FontWeight.SemiBold,
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f, fill = false),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = milestone.window,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (milestone.isActive) milestone.accent else colors.textMuted
                )
            }
            Text(
                text = milestone.summary,
                fontFamily = PlusJakartaSansFontFamily,
                fontSize = 12.sp,
                lineHeight = 17.5.sp,
                color = colors.textSecondary
            )
        }
    }
}

