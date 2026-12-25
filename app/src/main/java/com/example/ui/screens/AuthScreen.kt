package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.UserRole
import com.example.firebase.attemptAutoSignIn
import com.example.firebase.onGoogleSignInClicked
import com.example.ui.theme.*

@Composable
fun AuthScreen(
    currentLanguage: AppLanguage = AppLanguage.EN,
    onAuthSuccess: (UserRole) -> Unit,
    onContinueAsGuest: () -> Unit
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var selectedRole by remember { mutableStateOf(UserRole.CITIZEN) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = { onAuthSuccess(selectedRole) },
            onUnauthenticated = { },
            scope = scope
        )
    }

    Scaffold(
        containerColor = DeepNavyDark,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(185.dp)
            ) {
                val brightenMatrix = remember {
                    ColorMatrix(
                        floatArrayOf(
                            1.38f, 0f, 0f, 0f, 18f,
                            0f, 1.38f, 0f, 0f, 18f,
                            0f, 0f, 1.42f, 0f, 22f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                }
                Image(
                    painter = painterResource(id = R.drawable.img_city_command_hero_1797336895772),
                    contentDescription = "Mumbai roads",
                    contentScale = ContentScale.Crop,
                    colorFilter = ColorFilter.colorMatrix(brightenMatrix),
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color(0x18070709),
                                    0.55f to Color(0x45070709),
                                    0.85f to Color(0xB8070709),
                                    1.0f to Color(0xF8070709)
                                )
                            )
                        )
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 24.dp, vertical = 22.dp)
                ) {
                    val isEnglish = currentLanguage == AppLanguage.EN
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_digsafe_logo),
                            contentDescription = "DIGSAFE",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Spacer(Modifier.width(12.dp))
                        if (isEnglish) {
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(
                                        SpanStyle(
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    ) {
                                        append("DIG")
                                    }
                                    withStyle(
                                        SpanStyle(
                                            color = BentoVolt,
                                            fontWeight = FontWeight.Bold
                                        )
                                    ) {
                                        append("SAFE")
                                    }
                                },
                                style = MaterialTheme.typography.displaySmall,
                                fontSize = 32.sp,
                                letterSpacing = 1.5.sp,
                                maxLines = 1
                            )
                        } else {
                            Text(
                                text = s.appName,
                                fontSize = 30.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .width(44.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(50))
                            .background(BentoVolt)
                    )

                    Text(
                        text = if (isEnglish) "ONE ROAD  •  ONE PLAN  •  ONE DIG" else s.tagline,
                        fontSize = if (isEnglish) 11.sp else 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = if (isEnglish) 1.5.sp else 0.sp,
                        color = Color(0xFFD6E2EA),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp)
            ) {
                Text(
                    text = s.chooseSignInMethod.uppercase(),
                    style = MonoCodeStyle.copy(letterSpacing = 0.8.sp),
                    color = Color(0xFF8B98A5)
                )

                Surface(
                    color = Color(0xFF121216),
                    border = BorderStroke(1.dp, Color(0xFF26262F)),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        RoleLoginRow(
                            title = s.roleCitizen,
                            subtitle = s.roleCitizenSub,
                            icon = Icons.Default.People,
                            accent = BentoGreen,
                            selected = selectedRole == UserRole.CITIZEN,
                            tag = "login_role_citizen",
                            onClick = { selectedRole = UserRole.CITIZEN }
                        )
                        HorizontalDivider(color = Color(0xFF1E1E26))
                        RoleLoginRow(
                            title = s.roleCompany,
                            subtitle = s.roleCompanySub,
                            icon = Icons.Default.ElectricalServices,
                            accent = BentoSky,
                            selected = selectedRole == UserRole.UTILITY_COMPANY,
                            tag = "login_role_company",
                            onClick = { selectedRole = UserRole.UTILITY_COMPANY }
                        )
                        HorizontalDivider(color = Color(0xFF1E1E26))
                        RoleLoginRow(
                            title = s.roleBmc,
                            subtitle = s.roleBmcSub,
                            icon = Icons.Default.AccountBalance,
                            accent = BentoVolt,
                            selected = selectedRole == UserRole.MUNICIPAL_AUTHORITY,
                            tag = "login_role_bmc",
                            onClick = { selectedRole = UserRole.MUNICIPAL_AUTHORITY }
                        )
                        HorizontalDivider(color = Color(0xFF1E1E26))
                        RoleLoginRow(
                            title = s.roleAuditor,
                            subtitle = s.roleAuditorSub,
                            icon = Icons.Default.FactCheck,
                            accent = BentoVolt,
                            selected = selectedRole == UserRole.AUDITOR,
                            tag = "login_role_auditor",
                            onClick = { selectedRole = UserRole.AUDITOR }
                        )
                        HorizontalDivider(color = Color(0xFF1E1E26))
                        RoleLoginRow(
                            title = s.roleTraffic,
                            subtitle = s.roleTrafficSub,
                            icon = Icons.Default.Traffic,
                            accent = BentoPink,
                            selected = selectedRole == UserRole.TRAFFIC_AUTHORITY,
                            tag = "login_role_traffic",
                            onClick = { selectedRole = UserRole.TRAFFIC_AUTHORITY }
                        )
                    }
                }

                if (errorMessage != null) {
                    Surface(
                        color = Color(0xFF4A1818),
                        border = BorderStroke(1.dp, Color(0xFF991B1B)),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFFCA5A5),
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                Button(
                    onClick = {
                        errorMessage = null
                        isLoading = true
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                isLoading = false
                                onAuthSuccess(selectedRole)
                            },
                            onAuthError = { msg ->
                                isLoading = false
                                errorMessage = msg
                            },
                            scope = scope,
                            onAuthCancelled = { isLoading = false }
                        )
                    },
                    enabled = !isLoading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BentoWhite,
                        contentColor = BentoInk
                    ),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .testTag("google_sign_in_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = BentoInk,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(s.signingIn, color = BentoInk, fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        val roleName = when (selectedRole) {
                            UserRole.CITIZEN -> s.roleCitizen
                            UserRole.UTILITY_COMPANY -> s.roleCompany
                            UserRole.AUDITOR -> s.roleAuditor
                            UserRole.TRAFFIC_AUTHORITY -> s.roleTraffic
                            else -> s.roleBmc
                        }
                        Text(
                            text = "${s.signInWithGoogleAs} $roleName",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                OutlinedButton(
                    onClick = onContinueAsGuest,
                    enabled = !isLoading,
                    border = BorderStroke(1.dp, Color(0xFF2D2D38)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFE4E4EC)),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("guest_mode_button")
                ) {
                    Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(s.exploreAsGuest, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun RoleLoginRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(if (selected) Color(0xFF192A34) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 12.dp)
            .heightIn(min = 48.dp)
            .testTag(tag)
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(30.dp)
                .background(if (selected) accent else Color.Transparent)
        )
        Spacer(Modifier.width(12.dp))
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = if (selected) accent else Color(0xFF7B8B97),
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (selected) Color.White else Color(0xFFCBD5DC),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF7E8E9A),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (selected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = "Selected",
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
