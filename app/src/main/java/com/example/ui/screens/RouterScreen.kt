package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.SavedRouterEntity
import com.example.data.model.RouterBrand
import com.example.data.model.RouterGuideStep
import com.example.data.router.RouterCatalog
import com.example.data.router.RouterProbeResult
import com.example.ui.components.BrandHeaderBar
import com.example.ui.components.GlassCard
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun RouterScreen(
    detectedGatewayIp: String?,
    routerProbe: RouterProbeResult,
    savedRouters: List<SavedRouterEntity>,
    completedGuideIds: Set<String>,
    onProbeRouter: (String) -> Unit,
    onOpenRouterWeb: (RouterWebContext) -> Unit,
    onCopyText: (label: String, value: String) -> Unit,
    onToggleGuideCompleted: (String) -> Unit,
    onSaveRouterProfile: (brandId: String, label: String, gatewayIp: String, username: String, note: String) -> Unit,
    onDeleteRouterProfile: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedBrand by remember { mutableStateOf<RouterBrand?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var customGateway by remember { mutableStateOf(detectedGatewayIp ?: "192.168.1.1") }
    var userEditedGateway by remember { mutableStateOf(false) }
    var showSaveDialogForBrand by remember { mutableStateOf<RouterBrand?>(null) }

    LaunchedEffect(detectedGatewayIp) {
        if (!userEditedGateway && !detectedGatewayIp.isNullOrBlank()) {
            customGateway = detectedGatewayIp
        }
    }

    LaunchedEffect(Unit) {
        if (routerProbe.checkedIp == null && !routerProbe.isProbing) {
            onProbeRouter(detectedGatewayIp ?: "192.168.1.1")
        }
    }

    BackHandler(enabled = selectedBrand != null) {
        selectedBrand = null
    }

    AnimatedContent(targetState = selectedBrand, label = "router_brand_transition") { brand ->
        if (brand == null) {
            RouterDirectoryView(
                detectedGatewayIp = detectedGatewayIp,
                routerProbe = routerProbe,
                customGateway = customGateway,
                onCustomGatewayChange = {
                    userEditedGateway = true
                    customGateway = it
                },
                searchQuery = searchQuery,
                onSearchChange = { searchQuery = it },
                savedRouters = savedRouters,
                onProbeRouter = onProbeRouter,
                onSelectBrand = { selectedBrand = it },
                onOpenRouterWeb = onOpenRouterWeb,
                onCopyText = onCopyText,
                onDeleteProfile = onDeleteRouterProfile,
                modifier = modifier
            )
        } else {
            RouterBrandDetailView(
                brand = brand,
                detectedGatewayIp = detectedGatewayIp,
                completedGuideIds = completedGuideIds,
                onBack = { selectedBrand = null },
                onOpenRouterWeb = onOpenRouterWeb,
                onCopyText = onCopyText,
                onToggleGuideCompleted = onToggleGuideCompleted,
                onSaveProfileClick = { showSaveDialogForBrand = brand },
                modifier = modifier
            )
        }
    }

    showSaveDialogForBrand?.let { brand ->
        SaveRouterProfileDialog(
            brand = brand,
            initialGateway = detectedGatewayIp ?: brand.defaultIps.firstOrNull().orEmpty(),
            onDismiss = { showSaveDialogForBrand = null },
            onSave = { label, gw, user, note ->
                onSaveRouterProfile(brand.id, label, gw, user, note)
                showSaveDialogForBrand = null
            }
        )
    }
}

@Composable
private fun RouterDirectoryView(
    detectedGatewayIp: String?,
    routerProbe: RouterProbeResult,
    customGateway: String,
    onCustomGatewayChange: (String) -> Unit,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    savedRouters: List<SavedRouterEntity>,
    onProbeRouter: (String) -> Unit,
    onSelectBrand: (RouterBrand) -> Unit,
    onOpenRouterWeb: (RouterWebContext) -> Unit,
    onCopyText: (String, String) -> Unit,
    onDeleteProfile: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_router_hub_1798158086825)
    } else null

    val matchedBrand = remember(routerProbe.detectedBrandId) {
        routerProbe.detectedBrandId?.let { RouterCatalog.findById(it) }
    }

    val filtered = remember(searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) RouterCatalog.brands
        else RouterCatalog.brands.filter {
            it.name.lowercase().contains(q) ||
                it.nameAr.contains(q) ||
                it.defaultIps.any { ip -> ip.contains(q) } ||
                it.descriptionAr.contains(q)
        }
    }

    val primaryTarget = detectedGatewayIp ?: customGateway.ifBlank { "192.168.1.1" }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                BrandHeaderBar(
                    title = "إعدادات الراوتر العربية",
                    subtitle = "دعم شامل لـ 17 نوع راوتر • مثل 192.168.1.1"
                )
            }

            // Hero Auto-Detected Router Card
            item {
                Box(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.extraLarge)
                ) {
                    AsyncImage(
                        model = R.drawable.img_router_hub_1798158086825,
                        contentDescription = "صورة الراوتر",
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(194.dp)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(194.dp)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color(0x990A1020), Color(0xF00A1020))
                                )
                            )
                            .padding(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = (if (routerProbe.isReachable) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary).copy(alpha = 0.22f),
                                    border = BorderStroke(
                                        1.dp,
                                        (if (routerProbe.isReachable) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary).copy(alpha = 0.65f)
                                    )
                                ) {
                                    Text(
                                        text = when {
                                            routerProbe.isProbing -> "جاري فحص الراوتر..."
                                            routerProbe.isReachable -> "متصل وجاهز للفتح"
                                            detectedGatewayIp != null -> "بوابة مكتشفة"
                                            else -> "دخول يدوي للراوتر"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Row {
                                    IconButton(onClick = { onProbeRouter(primaryTarget) }) {
                                        if (routerProbe.isProbing) {
                                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                                        } else {
                                            Icon(Icons.Rounded.Radar, contentDescription = "فحص الراوتر", tint = Color.White, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    IconButton(onClick = { onCopyText("عنوان الراوتر", primaryTarget) }) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "نسخ عنوان الراوتر", tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            Column {
                                Text(
                                    text = primaryTarget,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White
                                )
                                if (routerProbe.statusNoteAr != null) {
                                    Text(
                                        text = routerProbe.statusNoteAr,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.8f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Button(
                                    onClick = {
                                        val targetUrl = if (routerProbe.isReachable && routerProbe.checkedIp == primaryTarget && !routerProbe.recommendedUrl.isNullOrBlank()) {
                                            routerProbe.recommendedUrl
                                        } else {
                                            primaryTarget
                                        }
                                        onOpenRouterWeb(
                                            RouterWebContext(
                                                targetUrlOrIp = targetUrl,
                                                brandNameAr = matchedBrand?.nameAr,
                                                alternateIps = matchedBrand?.defaultIps ?: RouterCatalog.commonFallbackIps,
                                                suggestedUsernames = matchedBrand?.defaultUsernames ?: listOf("admin"),
                                                suggestedPasswords = matchedBrand?.defaultPasswords ?: listOf("admin")
                                            )
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("open_detected_router_btn"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.tertiary,
                                        contentColor = MaterialTheme.colorScheme.onTertiary
                                    )
                                ) {
                                    Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("فتح صفحة إعدادات الراوتر الآن")
                                }
                            }
                        }
                    }
                }
            }

            // Auto-Matched Brand Banner if detected
            if (matchedBrand != null) {
                item {
                    GlassCard(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f),
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.25f),
                        onClick = { onSelectBrand(matchedBrand) }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "تم التعرف على نوع الراوتر: ${matchedBrand.nameAr}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "اضغط لعرض دليل الضبط العربي الكامل وبيانات الدخول.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }

            // Custom IP Quick Open + Probe
            item {
                GlassCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = customGateway,
                                onValueChange = onCustomGatewayChange,
                                label = { Text("عنوان IP مخصص للراوتر") },
                                placeholder = { Text("192.168.1.1") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("custom_gateway_input")
                            )
                            Button(
                                onClick = {
                                    val clean = customGateway.ifBlank { "192.168.1.1" }
                                    onOpenRouterWeb(
                                        RouterWebContext(
                                            targetUrlOrIp = clean,
                                            alternateIps = RouterCatalog.commonFallbackIps
                                        )
                                    )
                                },
                                modifier = Modifier
                                    .height(54.dp)
                                    .testTag("open_custom_gateway_btn")
                            ) {
                                Text("فتح")
                            }
                        }
                        OutlinedButton(
                            onClick = { onProbeRouter(customGateway.ifBlank { "192.168.1.1" }) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("probe_custom_gateway_btn")
                        ) {
                            Icon(Icons.Rounded.Radar, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("فحص العنوان واكتشاف نوع الراوتر والمنفذ")
                        }
                    }
                }
            }

            // Saved Router Profiles
            if (savedRouters.isNotEmpty()) {
                item {
                    Text(
                        text = "راوتراتي المحفوظة",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
                items(savedRouters, key = { it.id }) { profile ->
                    val b = RouterCatalog.findById(profile.brandId)
                    GlassCard(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        onClick = {
                            onOpenRouterWeb(
                                RouterWebContext(
                                    targetUrlOrIp = profile.gatewayIp,
                                    brandNameAr = b?.nameAr ?: profile.label,
                                    alternateIps = b?.defaultIps ?: RouterCatalog.commonFallbackIps,
                                    suggestedUsernames = listOf(profile.adminUsername),
                                    suggestedPasswords = b?.defaultPasswords ?: emptyList()
                                )
                            )
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Router, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(profile.label, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                Text(
                                    "${profile.gatewayIp}  •  ${profile.adminUsername}",
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onDeleteProfile(profile.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "حذف الملف", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // Search bar for router brands
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("ابحث عن نوع الراوتر (TP-Link، هواوي، ZTE، 192.168.1.1...)") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("router_search_input")
                )
            }

            item {
                Text(
                    text = "اختر نوع الراوتر لعرض الإعدادات بالعربية (${filtered.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            items(filtered, key = { it.id }) { brand ->
                RouterBrandCard(
                    brand = brand,
                    onClick = { onSelectBrand(brand) },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }
    }
}

@Composable
private fun RouterBrandCard(
    brand: RouterBrand,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val badgeColor = Color(brand.badgeColorHex)
    GlassCard(
        modifier = modifier.testTag("router_brand_${brand.id}"),
        borderColor = badgeColor.copy(alpha = 0.35f),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(badgeColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = brand.name.take(2).uppercase(),
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    color = badgeColor
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${brand.nameAr} (${brand.name})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = brand.descriptionAr,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = brand.defaultIps.joinToString("  •  "),
                    fontFamily = JetBrainsMonoFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = badgeColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = "عرض التفاصيل",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun RouterBrandDetailView(
    brand: RouterBrand,
    detectedGatewayIp: String?,
    completedGuideIds: Set<String>,
    onBack: () -> Unit,
    onOpenRouterWeb: (RouterWebContext) -> Unit,
    onCopyText: (String, String) -> Unit,
    onToggleGuideCompleted: (String) -> Unit,
    onSaveProfileClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = Color(brand.badgeColorHex)
    val ipsToShow = remember(brand, detectedGatewayIp) {
        buildList {
            if (detectedGatewayIp != null) add(detectedGatewayIp)
            addAll(brand.defaultIps)
        }.distinct()
    }

    val openBrandWeb: (String) -> Unit = { targetIp ->
        onOpenRouterWeb(
            RouterWebContext(
                targetUrlOrIp = targetIp,
                brandNameAr = brand.nameAr,
                alternateIps = ipsToShow,
                suggestedUsernames = brand.defaultUsernames,
                suggestedPasswords = brand.defaultPasswords
            )
        )
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("router_detail_back_btn")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${brand.nameAr} (${brand.name})",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "واجهة الإرشادات العربية وإعدادات الدخول",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onSaveProfileClick, modifier = Modifier.testTag("save_router_profile_btn")) {
                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = "حفظ كراوتري", tint = accent)
                    }
                }
            }

            item {
                GlassCard(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    borderColor = accent.copy(alpha = 0.5f)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "عناوين الدخول الافتراضية",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        ipsToShow.forEach { ip ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { openBrandWeb(ip) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (ip == detectedGatewayIp) "$ip  (المكتشف حالياً)" else ip,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = accent,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = { onCopyText("عنوان الراوتر", ip) }) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "نسخ $ip", modifier = Modifier.size(18.dp))
                                    }
                                    Icon(Icons.Rounded.OpenInBrowser, contentDescription = "فتح", tint = accent)
                                }
                            }
                        }

                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "بيانات الدخول الشائعة",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "اسم المستخدم: ${brand.defaultUsernames.joinToString("  أو  ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "كلمة المرور: ${brand.defaultPasswords.joinToString("  أو  ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Button(
                            onClick = { openBrandWeb(ipsToShow.first()) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("brand_open_admin_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF06101B))
                        ) {
                            Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("فتح صفحة إعدادات ${brand.nameAr}")
                        }
                    }
                }
            }

            item {
                Text(
                    text = "خطوات الضبط بالعربية (اضغط لتحديد المكتمل)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            items(brand.guides, key = { "${brand.id}_${it.id}" }) { guide ->
                val guideKey = "${brand.id}:${guide.id}"
                val isDone = guideKey in completedGuideIds
                GuideStepCard(
                    guide = guide,
                    isCompleted = isDone,
                    accent = accent,
                    onToggle = { onToggleGuideCompleted(guideKey) },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }
    }
}

@Composable
private fun GuideStepCard(
    guide: RouterGuideStep,
    isCompleted: Boolean,
    accent: Color,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier,
        borderColor = if (isCompleted) MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f)
        else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onToggle, modifier = Modifier.testTag("guide_check_${guide.id}")) {
                    Icon(
                        imageVector = if (isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = if (isCompleted) "مكتمل" else "تحديد كمكتمل",
                        tint = if (isCompleted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = guide.titleAr,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = guide.summaryAr,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            guide.stepsAr.forEachIndexed { index, step ->
                Row(
                    modifier = Modifier.padding(vertical = 3.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = (index + 1).toString(),
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = accent
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = step,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            if (guide.tipAr != null) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            Icons.Rounded.Lightbulb,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = guide.tipAr,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SaveRouterProfileDialog(
    brand: RouterBrand,
    initialGateway: String,
    onDismiss: () -> Unit,
    onSave: (label: String, gw: String, username: String, note: String) -> Unit
) {
    var label by remember { mutableStateOf("راوتر ${brand.nameAr}") }
    var gateway by remember { mutableStateOf(initialGateway) }
    var username by remember { mutableStateOf(brand.defaultUsernames.firstOrNull() ?: "admin") }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("حفظ ملف الراوتر محلياً") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("اسم مخصص") }, singleLine = true)
                OutlinedTextField(value = gateway, onValueChange = { gateway = it }, label = { Text("عنوان IP للراوتر") }, singleLine = true)
                OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("اسم المستخدم") }, singleLine = true)
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("ملاحظة (اختياري)") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(onClick = { onSave(label, gateway, username, note) }) {
                Text("حفظ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}
