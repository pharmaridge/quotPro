// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.AboutPageContentEntity
import com.example.data.local.UserSession
import com.example.data.repository.SiteSabiGrowthRepository
import com.example.ui.components.AmbientGlassBackdrop
import com.example.ui.components.GlassSurface
import com.example.util.WhatsAppFlowHelper
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

private data class AboutTitleDetail(val title: String, val detail: String)
private data class AboutMetric(val label: String, val value: String)
private data class AboutTeamMember(
    val name: String,
    val rank: String,
    val bio: String,
    val photoUrl: String = "",
    val isFounder: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutUsScreen(
    repository: SiteSabiGrowthRepository,
    session: UserSession?,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val content by repository.observeAboutContent()
        .collectAsState(initial = SiteSabiGrowthRepository.defaultAboutContent())
    val active = content ?: SiteSabiGrowthRepository.defaultAboutContent()
    val isAdmin = session?.isAdmin == true
    var showEditor by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        repository.syncAboutContent()
    }

    val goals = remember(active.goalsJson) { parseTitleDetails(active.goalsJson) }
    val values = remember(active.coreValuesJson) { parseTitleDetails(active.coreValuesJson) }
    val metrics = remember(active.metricsJson) { parseMetrics(active.metricsJson) }
    val team = remember(active.teamJson) { parseTeam(active.teamJson) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("About ${active.companyName}", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("about_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (isAdmin) {
                        FilledTonalButton(
                            onClick = { showEditor = true },
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .heightIn(min = 48.dp)
                                .testTag("about_admin_edit_btn")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Edit Page")
                        }
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            AmbientGlassBackdrop()
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    statusMsg?.let { msg ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(msg, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    // Investor-Grade Hero Banner
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth().testTag("about_hero_card")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.primary,
                                            MaterialTheme.colorScheme.tertiary
                                        )
                                    )
                                )
                                .padding(20.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f)
                                ) {
                                    Text(
                                        text = "${active.companyName} • ${active.headquarters}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Text(
                                    text = active.heroHeadline,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Text(
                                    text = active.heroSubheadline,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.92f)
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(
                                        onClick = {
                                            WhatsAppFlowHelper.openWhatsApp(
                                                context,
                                                active.officialWhatsapp,
                                                WhatsAppFlowHelper.partnershipInquiryMessage(
                                                    senderName = session?.fullName.orEmpty(),
                                                    organization = session?.businessName.orEmpty(),
                                                    interestType = "Investor / Strategic Partner"
                                                )
                                            )
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.onPrimary,
                                            contentColor = MaterialTheme.colorScheme.primary
                                        ),
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("about_partner_wa_hero_btn")
                                    ) {
                                        Icon(Icons.Default.Handshake, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Partner With Us")
                                    }
                                }
                            }
                        }
                    }

                    // Key Metrics Strip
                    if (metrics.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            metrics.take(4).forEach { m ->
                                GlassSurface(
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = m.value,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = m.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Mission & Vision
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GlassSurface(shape = RoundedCornerShape(18.dp), modifier = Modifier.weight(1f)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.Flag, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    Text("Our Mission", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                }
                                Text(active.mission, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        GlassSurface(shape = RoundedCornerShape(18.dp), modifier = Modifier.weight(1f)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.RocketLaunch, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(18.dp))
                                    Text("Our Vision", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                }
                                Text(active.vision, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }

                    // Leadership & Team Ranks (Featuring Founder mhyusuf)
                    GlassSurface(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text("Founder & Leadership Team", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            team.forEach { member ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (member.isFounder) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (member.isFounder) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        val isLocalFounder = member.photoUrl.contains("founder_mhyusuf", ignoreCase = true) ||
                                            member.isFounder
                                        if (member.photoUrl.startsWith("http", ignoreCase = true)) {
                                            AsyncImage(
                                                model = member.photoUrl,
                                                contentDescription = member.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.size(84.dp).clip(CircleShape)
                                            )
                                        } else if (isLocalFounder) {
                                            Image(
                                                painter = painterResource(id = R.drawable.founder_mhyusuf),
                                                contentDescription = member.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.size(84.dp).clip(CircleShape)
                                            )
                                        } else {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(64.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        member.name.take(2).uppercase(),
                                                        color = MaterialTheme.colorScheme.onPrimary,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = member.name,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                                if (member.isFounder) {
                                                    Icon(
                                                        Icons.Default.Verified,
                                                        contentDescription = "Verified Founder",
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = MaterialTheme.colorScheme.primary
                                            ) {
                                                Text(
                                                    text = member.rank,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                            Text(member.bio, style = MaterialTheme.typography.bodySmall)
                                            if (member.isFounder) {
                                                OutlinedButton(
                                                    onClick = {
                                                        WhatsAppFlowHelper.openWhatsApp(
                                                            context,
                                                            active.officialWhatsapp,
                                                            WhatsAppFlowHelper.partnershipInquiryMessage(
                                                                senderName = session?.fullName.orEmpty(),
                                                                organization = session?.businessName.orEmpty(),
                                                                interestType = "Direct Founder Connection"
                                                            )
                                                        )
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                    modifier = Modifier
                                                        .padding(top = 6.dp)
                                                        .heightIn(min = 48.dp)
                                                        .testTag("about_founder_whatsapp_btn")
                                                ) {
                                                    Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("Connect with Founder", style = MaterialTheme.typography.labelMedium)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Executive Story & Market Opportunity
                    GlassSurface(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("The Opportunity & Why SiteSabi Exists", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(active.executiveStory, style = MaterialTheme.typography.bodyMedium)
                            HorizontalDivider()
                            Text("Market Scale & Dual-Engine Growth", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(active.marketOpportunity, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    // Strategic Goals
                    if (goals.isNotEmpty()) {
                        GlassSurface(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.TrendingUp, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text("Strategic Goals & Roadmap", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                                goals.forEachIndexed { idx, g ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text("${idx + 1}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(g.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text(g.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Core Values
                    if (values.isNotEmpty()) {
                        GlassSurface(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.Verified, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text("Core Values", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                                values.forEachIndexed { idx, v ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                                modifier = Modifier.size(30.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = (idx + 1).toString().padStart(2, '0'),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            }
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(v.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                                Text(v.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Investor & Individual Partnership Thesis
                    GlassSurface(
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Why Investors & Partners Back SiteSabi", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(active.investorPitch, style = MaterialTheme.typography.bodySmall)
                            HorizontalDivider()
                            Text(active.partnerCtaHeadline, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                            Text(active.partnerCtaBody, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = {
                                        WhatsAppFlowHelper.openWhatsApp(
                                            context,
                                            active.officialWhatsapp,
                                            WhatsAppFlowHelper.partnershipInquiryMessage(
                                                senderName = session?.fullName.orEmpty(),
                                                organization = session?.businessName.orEmpty(),
                                                interestType = "Investor / Individual Partner"
                                            )
                                        )
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("about_cta_whatsapp_btn")
                                ) {
                                    Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("WA ${active.officialWhatsapp}")
                                }
                                OutlinedButton(
                                    onClick = { WhatsAppFlowHelper.openDialer(context, active.officialPhone) },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("about_cta_call_btn")
                                ) {
                                    Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Call ${active.officialPhone}")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor && isAdmin && session != null) {
        AboutUsAdminEditorDialog(
            initial = active,
            onDismiss = { showEditor = false },
            onSave = { updated ->
                scope.launch {
                    repository.adminSaveAboutContent(session, updated)
                        .onSuccess {
                            statusMsg = "About Us page updated live."
                            showEditor = false
                        }
                        .onFailure { statusMsg = it.message ?: "Failed to save About Us page." }
                }
            }
        )
    }
}

@Composable
private fun AboutUsAdminEditorDialog(
    initial: AboutPageContentEntity,
    onDismiss: () -> Unit,
    onSave: (AboutPageContentEntity) -> Unit
) {
    var companyName by remember { mutableStateOf(initial.companyName) }
    var heroHeadline by remember { mutableStateOf(initial.heroHeadline) }
    var heroSub by remember { mutableStateOf(initial.heroSubheadline) }
    var mission by remember { mutableStateOf(initial.mission) }
    var vision by remember { mutableStateOf(initial.vision) }
    var story by remember { mutableStateOf(initial.executiveStory) }
    var market by remember { mutableStateOf(initial.marketOpportunity) }
    var pitch by remember { mutableStateOf(initial.investorPitch) }
    var ctaHead by remember { mutableStateOf(initial.partnerCtaHeadline) }
    var ctaBody by remember { mutableStateOf(initial.partnerCtaBody) }
    var wa by remember { mutableStateOf(initial.officialWhatsapp) }
    var phone by remember { mutableStateOf(initial.officialPhone) }
    var hq by remember { mutableStateOf(initial.headquarters) }
    var goalsText by remember { mutableStateOf(goalsToText(initial.goalsJson)) }
    var valuesText by remember { mutableStateOf(goalsToText(initial.coreValuesJson)) }
    var metricsText by remember { mutableStateOf(metricsToText(initial.metricsJson)) }
    var teamList by remember { mutableStateOf(parseTeam(initial.teamJson)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Admin: Edit About Us Page") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).heightIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(companyName, { companyName = it }, label = { Text("Company Name") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(heroHeadline, { heroHeadline = it }, label = { Text("Hero Headline") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(heroSub, { heroSub = it }, label = { Text("Hero Subheadline") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(mission, { mission = it }, label = { Text("Mission") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(vision, { vision = it }, label = { Text("Vision") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(story, { story = it }, label = { Text("Executive Story") }, maxLines = 5, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(market, { market = it }, label = { Text("Market Opportunity") }, maxLines = 4, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(pitch, { pitch = it }, label = { Text("Investor & Partner Pitch") }, maxLines = 5, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(goalsText, { goalsText = it }, label = { Text("Goals (Title | Detail per line)") }, maxLines = 4, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(valuesText, { valuesText = it }, label = { Text("Core Values (Title | Detail per line)") }, maxLines = 4, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(metricsText, { metricsText = it }, label = { Text("Metrics (Label | Value per line)") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(ctaHead, { ctaHead = it }, label = { Text("CTA Headline") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(ctaBody, { ctaBody = it }, label = { Text("CTA Description") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(wa, { wa = it }, label = { Text("WhatsApp") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(phone, { phone = it }, label = { Text("Call Phone") }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(hq, { hq = it }, label = { Text("Headquarters") }, modifier = Modifier.fillMaxWidth())

                HorizontalDivider()
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Team & Ranks", fontWeight = FontWeight.Bold)
                    TextButton(onClick = {
                        teamList = teamList + AboutTeamMember("New Team Member", "Role / Rank", "Short bio", "", false)
                    }) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("Add Member")
                    }
                }
                teamList.forEachIndexed { idx, m ->
                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)) {
                        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Text("Member #${idx + 1}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                IconButton(onClick = { teamList = teamList.filterIndexed { i, _ -> i != idx } }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Remove member", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                }
                            }
                            OutlinedTextField(m.name, { v -> teamList = teamList.toMutableList().also { it[idx] = m.copy(name = v) } }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(m.rank, { v -> teamList = teamList.toMutableList().also { it[idx] = m.copy(rank = v) } }, label = { Text("Rank / Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(m.bio, { v -> teamList = teamList.toMutableList().also { it[idx] = m.copy(bio = v) } }, label = { Text("Bio") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(m.photoUrl, { v -> teamList = teamList.toMutableList().also { it[idx] = m.copy(photoUrl = v) } }, label = { Text("Photo URL or founder_mhyusuf") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            companyName = companyName.trim().ifBlank { "SiteSabi" },
                            heroHeadline = heroHeadline.trim(),
                            heroSubheadline = heroSub.trim(),
                            mission = mission.trim(),
                            vision = vision.trim(),
                            executiveStory = story.trim(),
                            marketOpportunity = market.trim(),
                            goalsJson = textToTitleDetailJson(goalsText),
                            coreValuesJson = textToTitleDetailJson(valuesText),
                            metricsJson = textToMetricsJson(metricsText),
                            teamJson = teamToJson(teamList),
                            investorPitch = pitch.trim(),
                            partnerCtaHeadline = ctaHead.trim(),
                            partnerCtaBody = ctaBody.trim(),
                            officialWhatsapp = wa.trim().ifBlank { "07043979846" },
                            officialPhone = phone.trim().ifBlank { "07019923947" },
                            headquarters = hq.trim().ifBlank { "Nigeria" },
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                },
                modifier = Modifier.testTag("about_admin_save_btn")
            ) { Text("Save Changes") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

private fun parseTitleDetails(raw: String): List<AboutTitleDetail> = runCatching {
    val arr = JSONArray(raw)
    (0 until arr.length()).map { i ->
        val obj = arr.getJSONObject(i)
        AboutTitleDetail(obj.optString("title"), obj.optString("detail"))
    }
}.getOrDefault(emptyList())

private fun parseMetrics(raw: String): List<AboutMetric> = runCatching {
    val arr = JSONArray(raw)
    (0 until arr.length()).map { i ->
        val obj = arr.getJSONObject(i)
        AboutMetric(obj.optString("label"), obj.optString("value"))
    }
}.getOrDefault(emptyList())

private fun parseTeam(raw: String): List<AboutTeamMember> = runCatching {
    val arr = JSONArray(raw)
    (0 until arr.length()).map { i ->
        val obj = arr.getJSONObject(i)
        AboutTeamMember(
            name = obj.optString("name"),
            rank = obj.optString("rank"),
            bio = obj.optString("bio"),
            photoUrl = obj.optString("photoUrl"),
            isFounder = obj.optBoolean("isFounder", false)
        )
    }
}.getOrDefault(emptyList())

private fun goalsToText(raw: String): String =
    parseTitleDetails(raw).joinToString("\n") { "${it.title} | ${it.detail}" }

private fun metricsToText(raw: String): String =
    parseMetrics(raw).joinToString("\n") { "${it.label} | ${it.value}" }

private fun textToTitleDetailJson(text: String): String {
    val arr = JSONArray()
    text.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.forEach { line ->
        val parts = line.split("|", limit = 2)
        arr.put(JSONObject().put("title", parts[0].trim()).put("detail", parts.getOrElse(1) { "" }.trim()))
    }
    return arr.toString()
}

private fun textToMetricsJson(text: String): String {
    val arr = JSONArray()
    text.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.forEach { line ->
        val parts = line.split("|", limit = 2)
        arr.put(JSONObject().put("label", parts[0].trim()).put("value", parts.getOrElse(1) { "" }.trim()))
    }
    return arr.toString()
}

private fun teamToJson(list: List<AboutTeamMember>): String {
    val arr = JSONArray()
    list.forEach { m ->
        arr.put(
            JSONObject()
                .put("name", m.name.trim())
                .put("rank", m.rank.trim())
                .put("bio", m.bio.trim())
                .put("photoUrl", m.photoUrl.trim())
                .put("isFounder", m.isFounder)
        )
    }
    return arr.toString()
}
