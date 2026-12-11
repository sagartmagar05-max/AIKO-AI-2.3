package com.example.ui.screens

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.db.PaymentSubmissionEntity
import com.example.data.db.UserAccountEntity
import com.example.data.db.WalletTransactionEntity
import com.example.domain.AccountSecurityManager
import com.example.service.OrbPhase
import com.example.ui.components.AikoCosmicBackground
import com.example.ui.components.AikoSubScreenTopBar
import com.example.ui.components.AnimatedAikoOrb
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.theme.ActiveEmerald
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Initial Network-Verified Phone Login Screen.
 * Initial sign-in checks Wi-Fi / Mobile Data connectivity; once signed in, the app works 100% offline.
 */
@Composable
fun PhoneLoginScreen(
    adminPinConfigured: Boolean,
    knownAccounts: List<UserAccountEntity>,
    isNetworkConnected: Boolean,
    loginError: String?,
    onRecheckNetwork: () -> Unit,
    onClearError: () -> Unit,
    onSubmitLogin: (phone: String, passwordOrPin: String, confirmSecret: String) -> Unit
) {
    var phoneInput by remember { mutableStateOf("") }
    var secretInput by remember { mutableStateOf("") }
    var confirmSecretInput by remember { mutableStateOf("") }

    val normalized = AccountSecurityManager.normalizePhone(phoneInput)
    val isAdminEntered = AccountSecurityManager.isAdminPhone(normalized)
    val existingUserHasPassword = remember(normalized, knownAccounts) {
        knownAccounts.any { it.phoneNumber == normalized && it.passwordHash.isNotBlank() }
    }

    AikoCosmicBackground(
        modifier = Modifier.fillMaxSize(),
        showCityHorizon = true
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            AnimatedAikoOrb(
                orbPhase = OrbPhase.IDLE_LISTENING,
                micLevel = 0.25f,
                size = 132.dp,
                showAvatar = true
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "AIKO AI",
                style = MaterialTheme.typography.displayLarge.copy(fontStyle = FontStyle.Italic),
                color = TextPrimary
            )
            Text(
                text = "Network Sign-In • Full Offline Mode Inside",
                style = MaterialTheme.typography.titleMedium,
                color = ElectricBlue,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(12.dp))

            // Live Initial Login Network Status Badge
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isNetworkConnected) ActiveEmerald.copy(alpha = 0.14f) else DangerCrimson.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, if (isNetworkConnected) ActiveEmerald else DangerCrimson),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 480.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isNetworkConnected) Icons.Filled.Wifi else Icons.Filled.WifiOff,
                        contentDescription = null,
                        tint = if (isNetworkConnected) ActiveEmerald else DangerCrimson,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isNetworkConnected) {
                            "Internet Connected • Ready for initial login (offline afterward)"
                        } else {
                            "Internet required for initial login. Turn on Wi-Fi or Mobile Data."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onRecheckNetwork, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Recheck network", tint = ElectricBlue, modifier = Modifier.size(18.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 480.dp)
            ) {
                OutlinedTextField(
                    value = phoneInput,
                    onValueChange = {
                        phoneInput = it.filter { ch -> ch.isDigit() || ch == '+' }.take(15)
                        onClearError()
                    },
                    label = { Text("Phone Number") },
                    placeholder = { Text("e.g. 98XXXXXXXX", color = TextMuted) },
                    leadingIcon = { Icon(Icons.Filled.PhoneAndroid, contentDescription = null, tint = ElectricBlue) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricBlue,
                        unfocusedBorderColor = GlassBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("login_phone_input")
                )

                Spacer(modifier = Modifier.height(12.dp))

                if (isAdminEntered) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = NeonPurple.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = ElectricBlue)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (adminPinConfigured) {
                                    "Admin number verified • Lifetime Pro Pre-Activated. Enter your 4-digit PIN."
                                } else {
                                    "Admin first-time PIN setup: Enter & confirm your 4-digit PIN to lock Admin Panel."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = secretInput,
                        onValueChange = {
                            secretInput = it.filter { ch -> ch.isDigit() }.take(4)
                            onClearError()
                        },
                        label = { Text(if (adminPinConfigured) "4-Digit Admin PIN" else "Create 4-Digit Admin PIN") },
                        leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null, tint = NeonPurple) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_admin_pin_input")
                    )

                    if (!adminPinConfigured) {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = confirmSecretInput,
                            onValueChange = {
                                confirmSecretInput = it.filter { ch -> ch.isDigit() }.take(4)
                                onClearError()
                            },
                            label = { Text("Confirm 4-Digit PIN") },
                            leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null, tint = ElectricBlue) },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("login_admin_pin_confirm_input")
                        )
                    }
                } else {
                    OutlinedTextField(
                        value = secretInput,
                        onValueChange = {
                            secretInput = it.take(32)
                            onClearError()
                        },
                        label = {
                            Text(if (existingUserHasPassword) "Password" else "Create Password (min 4 chars)")
                        },
                        leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null, tint = NeonPurple) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonPurple,
                            unfocusedBorderColor = GlassBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_user_password_input")
                    )

                    if (!existingUserHasPassword) {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = confirmSecretInput,
                            onValueChange = {
                                confirmSecretInput = it.take(32)
                                onClearError()
                            },
                            label = { Text("Confirm Password") },
                            leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null, tint = ElectricBlue) },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ElectricBlue,
                                unfocusedBorderColor = GlassBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("login_user_password_confirm_input")
                        )
                    }
                }

                if (!loginError.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = loginError,
                        style = MaterialTheme.typography.bodyMedium,
                        color = DangerCrimson
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                NeonGradientButton(
                    text = when {
                        isAdminEntered -> "Unlock Admin Lifetime"
                        existingUserHasPassword -> "Sign In to AIKO AI"
                        else -> "Register & Continue"
                    },
                    onClick = { onSubmitLogin(phoneInput, secretInput, confirmSecretInput) },
                    testTag = "login_submit_button",
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 480.dp)
            ) {
                Text("Login Once • Use Offline Anytime", style = MaterialTheme.typography.titleMedium, color = ActiveEmerald)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "• Network is checked only on login; once inside, AIKO AI works 100% offline.\n• Deposit money to your Wallet or buy the Rs. 980 Pro package anytime inside.\n• Admin (${AccountSecurityManager.ADMIN_PHONE}) has Lifetime Pro pre-activated.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }
    }
}

/**
 * Separated Paisa Deposit + Pro Package Activation Hub with Wallet Balance & Receipts
 */
@Composable
fun UpgradeProScreen(
    currentAccount: UserAccountEntity?,
    submissions: List<PaymentSubmissionEntity>,
    walletTransactions: List<WalletTransactionEntity>,
    onSubmitDepositOrProProof: (Uri, Int, String, String) -> Unit,
    onBuyProFromWallet: () -> Unit,
    onShareScreenshot: (String) -> Unit,
    onActivateProKey: (String) -> Unit,
    onBack: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Paisa Deposit, 1 = Activate Pro Package
    var depositAmountText by remember { mutableStateOf("980") }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var txNote by remember { mutableStateOf("") }
    var proUri by remember { mutableStateOf<Uri?>(null) }
    var proTxNote by remember { mutableStateOf("") }
    var activationKeyInput by remember { mutableStateOf("") }

    val isPro = currentAccount?.isProLifetime == true || currentAccount?.isAdmin == true
    val walletBalance = currentAccount?.walletBalanceNpr ?: 0
    val totalReceived = remember(walletTransactions) {
        walletTransactions.filter { it.amountNpr > 0 }.sumOf { it.amountNpr }
    }

    val depositPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) selectedUri = uri }

    val proPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) proUri = uri }

    AikoCosmicBackground(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
        ) {
            AikoSubScreenTopBar(title = "Wallet & Pro Package", onBack = onBack)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 620.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Account Wallet Balance & Plan Card
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = if (isPro) ActiveEmerald else NeonPurple
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.AccountBalanceWallet,
                            contentDescription = null,
                            tint = ElectricBlue,
                            modifier = Modifier.size(30.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Wallet Balance: Rs. $walletBalance",
                                style = MaterialTheme.typography.titleLarge,
                                color = ActiveEmerald,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (totalReceived > 0) {
                                    "Total Received in Account: Rs. $totalReceived"
                                } else {
                                    "Deposit balance via QR to buy Pro anytime"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = ElectricBlue
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = (if (isPro) ActiveEmerald else WarningAmber).copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, if (isPro) ActiveEmerald else WarningAmber)
                        ) {
                            Text(
                                text = when {
                                    currentAccount?.isAdmin == true -> "ADMIN PRO"
                                    isPro -> "PRO ACTIVE"
                                    else -> "FREE PLAN"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isPro) ActiveEmerald else WarningAmber,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // Clear Separation Tabs: Paisa Deposit vs Pro Package Activation
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selectedTab == 0) NeonPurple.copy(alpha = 0.28f) else Color(0x66121024),
                        border = BorderStroke(1.dp, if (selectedTab == 0) ElectricBlue else GlassBorder),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { selectedTab = 0 }
                            .testTag("tab_deposit_money")
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Filled.QrCode2, contentDescription = null, tint = ElectricBlue)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("1. Deposit Paisa", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                            Text("QR & Balance Top-Up", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selectedTab == 1) ActiveEmerald.copy(alpha = 0.22f) else Color(0x66121024),
                        border = BorderStroke(1.dp, if (selectedTab == 1) ActiveEmerald else GlassBorder),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { selectedTab = 1 }
                            .testTag("tab_activate_pro")
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Filled.Star, contentDescription = null, tint = ActiveEmerald)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("2. Activate Pro", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                            Text("Rs. 980 Package", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                    }
                }

                if (selectedTab == 0) {
                    // SECTION 1: SEPARATE PAISA DEPOSIT AREA
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Deposit Paisa to Wallet", style = MaterialTheme.typography.titleMedium, color = ElectricBlue)
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color.White)
                                .padding(14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_payment_qr),
                                contentDescription = "Admin Payment QR Code",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(190.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Choose Deposit Amount (NPR)", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(vertical = 6.dp)
                        ) {
                            listOf("500", "980", "1500", "2000").forEach { amt ->
                                FilterChip(
                                    selected = depositAmountText == amt,
                                    onClick = { depositAmountText = amt },
                                    label = { Text("Rs. $amt") }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = depositAmountText,
                            onValueChange = { depositAmountText = it.filter { c -> c.isDigit() }.take(6) },
                            label = { Text("Deposit Amount (Rs.)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                depositPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            border = BorderStroke(1.dp, ElectricBlue),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pick_deposit_screenshot_button")
                        ) {
                            Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = ElectricBlue)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (selectedUri == null) "Attach Deposit Screenshot" else "Screenshot Ready (Change)", color = ElectricBlue)
                        }
                        if (selectedUri != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            UriThumbnailPreview(uri = selectedUri!!)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = txNote,
                            onValueChange = { txNote = it },
                            label = { Text("Remark / Transaction ID (optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        NeonGradientButton(
                            text = "Submit Wallet Deposit",
                            onClick = {
                                val uri = selectedUri
                                val amount = depositAmountText.toIntOrNull()?.coerceIn(10, 100_000) ?: AccountSecurityManager.PRO_PRICE_NPR
                                if (uri != null) {
                                    onSubmitDepositOrProProof(uri, amount, "DEPOSIT", txNote)
                                    selectedUri = null
                                    txNote = ""
                                }
                            },
                            testTag = "submit_deposit_button",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                } else {
                    // SECTION 2: SEPARATE PRO PACKAGE ACTIVATION AREA
                    GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = if (isPro) ActiveEmerald else ElectricBlue) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (isPro) Icons.Filled.VerifiedUser else Icons.Filled.Star,
                                contentDescription = null,
                                tint = if (isPro) ActiveEmerald else WarningAmber
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isPro) "Pro Package Already Active!" else "Self-Activate Pro Package (Rs. 980)",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (isPro) {
                                "Your account (${currentAccount.phoneNumber}) has full Lifetime Pro unlocked: Background Voice, Calls, Brightness, Mobile Data, Screen Monitor & Social Assistant."
                            } else {
                                "Available Wallet Balance: Rs. $walletBalance • Pro Price: Rs. ${AccountSecurityManager.PRO_PRICE_NPR}."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        if (!isPro) {
                            Spacer(modifier = Modifier.height(12.dp))
                            NeonGradientButton(
                                text = if (walletBalance >= AccountSecurityManager.PRO_PRICE_NPR) {
                                    "Buy & Activate Pro Now (Rs. 980)"
                                } else {
                                    "Need Rs. ${AccountSecurityManager.PRO_PRICE_NPR - walletBalance} More in Wallet"
                                },
                                onClick = {
                                    if (walletBalance >= AccountSecurityManager.PRO_PRICE_NPR) {
                                        onBuyProFromWallet()
                                    } else {
                                        selectedTab = 0
                                    }
                                },
                                colors = if (walletBalance >= AccountSecurityManager.PRO_PRICE_NPR) {
                                    listOf(ActiveEmerald, ElectricBlue)
                                } else {
                                    listOf(NeonViolet, NeonPurple)
                                },
                                testTag = "self_activate_pro_button",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    if (!isPro) {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text("Or Submit Direct Rs. 980 Pro Proof", style = MaterialTheme.typography.titleMedium, color = ElectricBlue)
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = {
                                    proPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                border = BorderStroke(1.dp, ElectricBlue),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = ElectricBlue)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (proUri == null) "Select Rs. 980 Payment Screenshot" else "Screenshot Selected", color = ElectricBlue)
                            }
                            if (proUri != null) {
                                Spacer(modifier = Modifier.height(8.dp))
                                UriThumbnailPreview(uri = proUri!!)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = proTxNote,
                                onValueChange = { proTxNote = it },
                                label = { Text("Transaction Note") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = {
                                    val uri = proUri ?: return@Button
                                    onSubmitDepositOrProProof(uri, AccountSecurityManager.PRO_PRICE_NPR, "PRO_PURCHASE", proTxNote)
                                    proUri = null
                                    proTxNote = ""
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Send Pro Approval Request") }
                        }

                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text("Activate With Admin Pro Key", style = MaterialTheme.typography.titleMedium, color = ElectricBlue)
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = activationKeyInput,
                                    onValueChange = { activationKeyInput = it },
                                    placeholder = { Text("AIKO-XXXX-XXXX") },
                                    leadingIcon = { Icon(Icons.Filled.Key, contentDescription = null, tint = ElectricBlue) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        onActivateProKey(activationKeyInput)
                                        activationKeyInput = ""
                                    }
                                ) { Text("Unlock") }
                            }
                        }
                    }
                }

                // Wallet Receipts / Received History
                if (walletTransactions.isNotEmpty()) {
                    Text("Account Wallet Receipts (${walletTransactions.size})", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    walletTransactions.take(10).forEach { tx ->
                        val isCredit = tx.amountNpr >= 0
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            borderColor = (if (isCredit) ActiveEmerald else ElectricBlue).copy(alpha = 0.55f)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isCredit) "+ Rs. ${tx.amountNpr} Received" else "- Rs. ${-tx.amountNpr} Pro Package",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isCredit) ActiveEmerald else ElectricBlue
                                    )
                                    Text(tx.note, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                    Text(
                                        SimpleDateFormat("MMM d • hh:mm a", Locale.getDefault()).format(Date(tx.timestamp)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                // Submitted Requests History
                if (submissions.isNotEmpty()) {
                    Text("Submitted Deposit & Pro Requests (${submissions.size})", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    submissions.forEach { sub ->
                        val statusColor = when (sub.status) {
                            "APPROVED" -> ActiveEmerald
                            "REJECTED" -> DangerCrimson
                            else -> WarningAmber
                        }
                        GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = statusColor.copy(alpha = 0.6f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                FileThumbnailPreview(path = sub.screenshotPath, modifier = Modifier.size(58.dp))
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    val typeLabel = if (sub.requestType == "PRO_PURCHASE") "Pro Package" else "Deposit"
                                    Text("$typeLabel • Rs. ${sub.amountNpr} • ${sub.status}", style = MaterialTheme.typography.titleMedium, color = statusColor)
                                    if (sub.transactionNote.isNotBlank()) {
                                        Text(sub.transactionNote, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                    }
                                    Text(
                                        SimpleDateFormat("MMM d • hh:mm a", Locale.getDefault()).format(Date(sub.submittedAt)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                                OutlinedButton(onClick = { onShareScreenshot(sub.screenshotPath) }) {
                                    Icon(Icons.Filled.Share, contentDescription = "Send screenshot to admin", tint = ElectricBlue, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

/**
 * Admin Panel Screen (strictly visible & usable ONLY for Admin 9706845883 after PIN login)
 */
@Composable
fun AdminPanelScreen(
    isAdmin: Boolean,
    accounts: List<UserAccountEntity>,
    submissions: List<PaymentSubmissionEntity>,
    onApproveSubmission: (PaymentSubmissionEntity) -> Unit,
    onRejectSubmission: (PaymentSubmissionEntity) -> Unit,
    onCreditUserWallet: (String, Int, String) -> Unit,
    onSetUserProStatus: (String, Boolean) -> Unit,
    onGenerateKey: (String) -> String?,
    onChangeAdminPin: (String, String, String) -> Unit,
    onBack: () -> Unit
) {
    var targetPhone by remember { mutableStateOf("") }
    var walletCreditText by remember { mutableStateOf("980") }
    var generatedKey by remember { mutableStateOf<String?>(null) }
    var currentPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    val clipboard = LocalClipboardManager.current

    AikoCosmicBackground(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
        ) {
            AikoSubScreenTopBar(title = "Admin Panel", onBack = onBack)

            if (!isAdmin) {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    Text("Access Denied", style = MaterialTheme.typography.titleLarge, color = DangerCrimson)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Only Admin (${AccountSecurityManager.ADMIN_PHONE}) can access this panel.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
                return@Column
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 620.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = ActiveEmerald) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(ActiveEmerald.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = ActiveEmerald)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Admin: ${AccountSecurityManager.ADMIN_PHONE}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("Pro Package Pre-Activated • Lifetime Full Access", style = MaterialTheme.typography.bodyMedium, color = ActiveEmerald)
                        }
                    }
                }

                // Credit Wallet or Manage User Pro Status
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Manage Customer Wallet & Pro Package", style = MaterialTheme.typography.titleMedium, color = ElectricBlue)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = targetPhone,
                        onValueChange = { targetPhone = it.filter { ch -> ch.isDigit() || ch == '+' }.take(15) },
                        label = { Text("Customer Phone Number") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_target_phone_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = walletCreditText,
                            onValueChange = { walletCreditText = it.filter { c -> c.isDigit() }.take(6) },
                            label = { Text("Credit Wallet Rs.") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val amt = walletCreditText.toIntOrNull() ?: 0
                                if (amt > 0) onCreditUserWallet(targetPhone, amt, "Admin Wallet Credit")
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
                        ) { Text("Add Balance", color = Color.Black) }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onSetUserProStatus(targetPhone, true) },
                            colors = ButtonDefaults.buttonColors(containerColor = ActiveEmerald),
                            modifier = Modifier.weight(1f)
                        ) { Text("Activate Pro") }
                        OutlinedButton(
                            onClick = { onSetUserProStatus(targetPhone, false) },
                            modifier = Modifier.weight(1f)
                        ) { Text("Set Free") }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { generatedKey = onGenerateKey(targetPhone) },
                        border = BorderStroke(1.dp, NeonPurple),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Key, contentDescription = null, tint = ElectricBlue)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Generate Offline Pro Key for Customer", color = ElectricBlue)
                    }
                    if (!generatedKey.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = NeonViolet.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, ElectricBlue),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(generatedKey!!, style = MaterialTheme.typography.titleMedium, color = ElectricBlue, modifier = Modifier.weight(1f))
                                OutlinedButton(onClick = { clipboard.setText(AnnotatedString(generatedKey!!)) }) {
                                    Text("Copy")
                                }
                            }
                        }
                    }
                }

                // Submitted Deposits & Pro Package Requests
                Text("Deposit & Pro Approval Queue (${submissions.size})", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                if (submissions.isEmpty()) {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("No deposit or package requests submitted yet.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                } else {
                    submissions.forEach { sub ->
                        val statusColor = when (sub.status) {
                            "APPROVED" -> ActiveEmerald
                            "REJECTED" -> DangerCrimson
                            else -> WarningAmber
                        }
                        val isProReq = sub.requestType == "PRO_PURCHASE"
                        GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = statusColor.copy(alpha = 0.6f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                FileThumbnailPreview(path = sub.screenshotPath, modifier = Modifier.size(72.dp))
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Phone: ${sub.phoneNumber}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text(
                                        "${if (isProReq) "PRO PACKAGE" else "WALLET DEPOSIT"} • Rs. ${sub.amountNpr} • ${sub.status}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = statusColor
                                    )
                                    if (sub.transactionNote.isNotBlank()) {
                                        Text("Note: ${sub.transactionNote}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                    }
                                }
                            }
                            if (sub.status == "PENDING") {
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { onApproveSubmission(sub) },
                                        colors = ButtonDefaults.buttonColors(containerColor = ActiveEmerald),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (isProReq) "Approve Pro" else "Approve Deposit")
                                    }
                                    OutlinedButton(
                                        onClick = { onRejectSubmission(sub) },
                                        border = BorderStroke(1.dp, DangerCrimson),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Filled.Close, contentDescription = null, tint = DangerCrimson, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Reject", color = DangerCrimson)
                                    }
                                }
                            }
                        }
                    }
                }

                // Registered Users List
                Text("Registered Accounts (${accounts.size})", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                accounts.forEach { acc ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (acc.displayName.isNotBlank()) "${acc.displayName} (${acc.phoneNumber})" else acc.phoneNumber,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Wallet: Rs. ${acc.walletBalanceNpr} • " + when {
                                        acc.isAdmin -> "Admin Lifetime Pro"
                                        acc.isProLifetime -> "Pro Lifetime Active"
                                        else -> "Free Tier"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (acc.isAdmin || acc.isProLifetime) ActiveEmerald else WarningAmber
                                )
                            }
                            if (!acc.isAdmin) {
                                OutlinedButton(onClick = { onSetUserProStatus(acc.phoneNumber, !acc.isProLifetime) }) {
                                    Text(if (acc.isProLifetime) "Revoke Pro" else "Activate Pro")
                                }
                            }
                        }
                    }
                }

                // Change 4-Digit Admin PIN
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Change 4-Digit Admin PIN", style = MaterialTheme.typography.titleMedium, color = NeonMagenta)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = currentPin,
                        onValueChange = { currentPin = it.filter { c -> c.isDigit() }.take(4) },
                        label = { Text("Current 4-Digit PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newPin,
                            onValueChange = { newPin = it.filter { c -> c.isDigit() }.take(4) },
                            label = { Text("New PIN") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = confirmPin,
                            onValueChange = { confirmPin = it.filter { c -> c.isDigit() }.take(4) },
                            label = { Text("Confirm") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            onChangeAdminPin(currentPin, newPin, confirmPin)
                            currentPin = ""
                            newPin = ""
                            confirmPin = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Update Admin PIN") }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun UriThumbnailPreview(uri: Uri) {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(initialValue = null, uri) {
        value = withContext(Dispatchers.IO) {
            try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                    BitmapFactory.decodeStream(stream, null, opts)?.asImageBitmap()
                }
            } catch (_: Throwable) {
                null
            }
        }
    }
    bitmap?.let { img ->
        Image(
            bitmap = img,
            contentDescription = "Selected payment screenshot preview",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .clip(RoundedCornerShape(14.dp))
                .border(1.dp, ElectricBlue, RoundedCornerShape(14.dp))
        )
    }
}

@Composable
private fun FileThumbnailPreview(path: String, modifier: Modifier = Modifier) {
    val bitmap by produceState<ImageBitmap?>(initialValue = null, path) {
        value = withContext(Dispatchers.IO) {
            try {
                val f = File(path)
                if (!f.exists()) null
                else {
                    val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                    BitmapFactory.decodeFile(f.absolutePath, opts)?.asImageBitmap()
                }
            } catch (_: Throwable) {
                null
            }
        }
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap!!,
            contentDescription = "Payment proof thumbnail",
            contentScale = ContentScale.Crop,
            modifier = modifier
                .clip(RoundedCornerShape(10.dp))
                .border(1.dp, GlassBorder, RoundedCornerShape(10.dp))
        )
    } else {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF1F1A3D)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = TextSecondary)
        }
    }
}
