package com.example.admin.ui.tabs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.admin.model.AdminPermission
import com.example.admin.model.AdminRole
import com.example.admin.model.SellerAccount
import com.example.admin.model.SellerCurrency
import com.example.admin.ui.AdminColors
import com.example.admin.ui.adminOutlinedTextFieldColors
import com.example.admin.viewmodel.AdminViewModel
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun DiamondSellerPortalBody(
    viewModel: AdminViewModel,
    modifier: Modifier = Modifier
) {
    SellerPortalBody(
        viewModel = viewModel,
        currency = SellerCurrency.DIAMOND,
        modifier = modifier
    )
}

@Composable
fun CoinSellerPortalBody(
    viewModel: AdminViewModel,
    modifier: Modifier = Modifier
) {
    SellerPortalBody(
        viewModel = viewModel,
        currency = SellerCurrency.COIN,
        modifier = modifier
    )
}

@Composable
fun SellerPortalBody(
    viewModel: AdminViewModel,
    currency: SellerCurrency,
    modifier: Modifier = Modifier
) {
    val authSession by viewModel.authSession.collectAsStateWithLifecycle()
    val diamondSellers by viewModel.diamondSellers.collectAsStateWithLifecycle()
    val coinSellers by viewModel.coinSellers.collectAsStateWithLifecycle()
    val sellerTxns by viewModel.sellerTransactions.collectAsStateWithLifecycle()
    val nf = remember { NumberFormat.getNumberInstance(Locale.US) }
    val isDiamond = currency == SellerCurrency.DIAMOND
    val sellers = if (isDiamond) diamondSellers else coinSellers
    val currencyIcon = if (isDiamond) "💎" else "🪙"
    val currencyLabel = if (isDiamond) "DIAMOND" else "COIN"
    val currencyWord = if (isDiamond) "Diamond" else "Coin"

    val seller = remember(sellers, authSession) {
        sellers.firstOrNull {
            it.sellerUid == authSession.firebaseUid ||
                it.displayName.equals(authSession.displayName, ignoreCase = true)
        }
    }

    var showSellPopup by remember { mutableStateOf(false) }
    val myTxns = remember(sellerTxns, seller, authSession, currency) {
        val myUid = seller?.sellerUid ?: authSession.firebaseUid
        sellerTxns.filter { it.currency == currency && (it.sellerUid == myUid || it.receiverUid == myUid) }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag(if (isDiamond) "diamond_seller_portal" else "coin_seller_portal"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                border = BorderStroke(1.5.dp, AdminColors.Cyan.copy(alpha = 0.50f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "SELLER $currencyLabel BALANCE",
                        color = AdminColors.Cyan,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "$currencyIcon ${nf.format(seller?.remainingBalance ?: 0L)}",
                        color = AdminColors.TextPrimary,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "Total Received: ${nf.format(seller?.receivedTotal ?: 0L)} • Total Sold: ${nf.format(seller?.distributedTotal ?: 0L)}",
                        color = AdminColors.TextSecondary,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = { showSellPopup = true },
                        colors = ButtonDefaults.buttonColors(containerColor = AdminColors.GoldBright),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("seller_portal_sell_btn")
                    ) {
                        Icon(
                            if (isDiamond) Icons.Default.Diamond else Icons.Default.MonetizationOn,
                            contentDescription = null,
                            tint = Color.Black
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("SELL $currencyLabel", color = Color.Black, fontWeight = FontWeight.Black, fontSize = 14.sp)
                    }
                }
            }
        }

        item {
            Text("RECENT $currencyLabel SALES (${myTxns.size})", color = AdminColors.Gold, fontSize = 12.sp, fontWeight = FontWeight.Black)
        }

        if (myTxns.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AdminColors.SurfaceCard,
                    border = BorderStroke(1.dp, AdminColors.SurfaceBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "No ${currencyWord.lowercase()} transfers recorded yet.",
                        color = AdminColors.TextSecondary,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(myTxns, key = { it.transactionId }) { txn ->
                val dateStr = remember(txn.timestamp) { SimpleDateFormat("MMM dd HH:mm", Locale.US).format(Date(txn.timestamp)) }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, AdminColors.SurfaceBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${txn.type} • $currencyIcon ${nf.format(txn.amount)}", color = AdminColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("Recipient ID: ${txn.receiverPid} (${txn.receiverName})", color = AdminColors.TextSecondary, fontSize = 11.sp)
                        }
                        Text(dateStr, color = AdminColors.TextMuted, fontSize = 11.sp)
                    }
                }
            }
        }
    }

    if (showSellPopup) {
        var recipientId by remember { mutableStateOf("") }
        var amountStr by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("Seller ${currencyWord.lowercase()} sale") }
        AlertDialog(
            onDismissRequest = { showSellPopup = false },
            containerColor = Color.White,
            title = { Text("Sell $currencyWord", color = AdminColors.Gold, fontWeight = FontWeight.Black) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Available Stock: $currencyIcon ${nf.format(seller?.remainingBalance ?: 0L)}",
                        color = AdminColors.Cyan,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = recipientId,
                        onValueChange = { recipientId = it },
                        label = { Text("User ID") },
                        singleLine = true,
                        colors = adminOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("seller_popup_uid_input")
                    )
                    OutlinedTextField(
                        value = amountStr,
                        onValueChange = { amountStr = it.filter { ch -> ch.isDigit() } },
                        label = { Text("$currencyWord Amount") },
                        singleLine = true,
                        colors = adminOutlinedTextFieldColors(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().testTag("seller_popup_amount_input")
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Note (Optional)") },
                        singleLine = true,
                        colors = adminOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amountStr.toLongOrNull() ?: 0L
                        val sUid = seller?.sellerUid ?: authSession.firebaseUid
                        if (recipientId.isNotBlank() && amt > 0L) {
                            viewModel.transferSellerToUser(
                                sellerUid = sUid,
                                targetUserUid = recipientId.trim(),
                                currency = currency,
                                amount = amt,
                                reason = note
                            )
                        }
                        showSellPopup = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AdminColors.GoldBright),
                    modifier = Modifier.testTag("seller_popup_send_btn")
                ) { Text("Send", color = Color.Black, fontWeight = FontWeight.Black) }
            },
            dismissButton = {
                TextButton(onClick = { showSellPopup = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun EconomySellersTab(viewModel: AdminViewModel) {
    val diamondSellers by viewModel.diamondSellers.collectAsStateWithLifecycle()
    val coinSellers by viewModel.coinSellers.collectAsStateWithLifecycle()
    val sellerTxns by viewModel.sellerTransactions.collectAsStateWithLifecycle()
    val payments by viewModel.payments.collectAsStateWithLifecycle()
    val currentRole by viewModel.currentRole.collectAsStateWithLifecycle()

    val canSendDiamonds = viewModel.hasPermission(AdminPermission.MANAGE_DIAMONDS) ||
        viewModel.hasPermission(AdminPermission.MANAGE_DIAMOND_SELLERS) ||
        currentRole == AdminRole.OWNER
    val canCreateSeller = viewModel.hasPermission(AdminPermission.MANAGE_DIAMOND_SELLERS) ||
        currentRole == AdminRole.OWNER
    val canManageCoinSellers = viewModel.hasPermission(AdminPermission.MANAGE_COIN_SELLERS)
    val canReversePayments = viewModel.hasPermission(AdminPermission.MANAGE_PAYMENTS)

    var subTab by remember { mutableIntStateOf(0) } // 0=Diamonds & Sellers, 1=Coin Sellers, 2=Payments
    var showDirectSellDialog by remember { mutableStateOf(false) }
    var showCreateSellerDialog by remember { mutableStateOf(false) }
    var registerCoinCurrency by remember { mutableStateOf(false) }
    var transferSeller by remember { mutableStateOf<SellerAccount?>(null) }
    var allocateSeller by remember { mutableStateOf<SellerAccount?>(null) }
    val nf = remember { NumberFormat.getNumberInstance(Locale.US) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp).testTag("economy_sellers_tab")) {
        TabRow(selectedTabIndex = subTab, containerColor = Color.White, contentColor = AdminColors.Purple) {
            Tab(selected = subTab == 0, onClick = { subTab = 0 }, text = { Text("Diamonds") })
            Tab(selected = subTab == 1, onClick = { subTab = 1 }, text = { Text("Coin Sellers") })
            Tab(selected = subTab == 2, onClick = { subTab = 2 }, text = { Text("Payments (${payments.size})") })
        }

        Spacer(modifier = Modifier.height(12.dp))

        when (subTab) {
            0 -> {
                val filteredTxns = sellerTxns.filter { it.currency == SellerCurrency.DIAMOND }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Two Primary Diamond Actions: Sell Diamond & Create Seller
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (canSendDiamonds) {
                                Button(
                                    onClick = { showDirectSellDialog = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = AdminColors.Cyan),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("owner_sell_diamond_btn")
                                ) {
                                    Icon(Icons.Default.Diamond, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Sell Diamond", color = Color.White, fontWeight = FontWeight.Black, fontSize = 12.5.sp)
                                }
                            }
                            if (canCreateSeller) {
                                Button(
                                    onClick = { showCreateSellerDialog = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = AdminColors.GoldBright),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("owner_create_seller_btn")
                                ) {
                                    Icon(Icons.Default.PersonAdd, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Create Seller", color = Color.Black, fontWeight = FontWeight.Black, fontSize = 12.5.sp)
                                }
                            }
                        }
                    }

                    item {
                        Text("DIAMOND SELLERS (${diamondSellers.size})", color = AdminColors.Cyan, fontSize = 12.sp, fontWeight = FontWeight.Black)
                    }

                    if (diamondSellers.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = AdminColors.SurfaceCard,
                                border = BorderStroke(1.dp, AdminColors.SurfaceBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "No Diamond Sellers created yet. Tap 'Create Seller' to register an account with Email & Password.",
                                    color = AdminColors.TextSecondary,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    } else {
                        items(diamondSellers, key = { it.sellerUid }) { seller ->
                            SellerCard(
                                seller = seller,
                                canAllocate = currentRole == AdminRole.OWNER,
                                nf = nf,
                                onAllocate = { allocateSeller = seller },
                                onTransfer = { transferSeller = seller }
                            )
                        }
                    }

                    item {
                        Text("DIAMOND TRANSFER LEDGER (${filteredTxns.size})", color = AdminColors.Gold, fontSize = 12.sp, fontWeight = FontWeight.Black)
                    }

                    items(filteredTxns, key = { it.transactionId }) { txn ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, AdminColors.SurfaceBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("${txn.type} • 💎 ${nf.format(txn.amount)}", color = AdminColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                Text("From: ${txn.sellerName} -> To: ${txn.receiverName} (ID: ${txn.receiverPid})", color = AdminColors.TextSecondary, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }

            1 -> {
                val filteredTxns = sellerTxns.filter { it.currency == SellerCurrency.COIN }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (canManageCoinSellers) {
                        item {
                            Button(
                                onClick = { registerCoinCurrency = true },
                                colors = ButtonDefaults.buttonColors(containerColor = AdminColors.GoldBright),
                                modifier = Modifier.fillMaxWidth().testTag("register_coin_seller_btn")
                            ) {
                                Text("+ Register Verified Coin Seller", color = Color.Black, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                    items(coinSellers, key = { it.sellerUid }) { seller ->
                        SellerCard(
                            seller = seller,
                            canAllocate = currentRole == AdminRole.OWNER,
                            nf = nf,
                            onAllocate = { allocateSeller = seller },
                            onTransfer = { transferSeller = seller }
                        )
                    }
                    item {
                        Text("COIN TRANSFER LEDGER (${filteredTxns.size})", color = AdminColors.Gold, fontSize = 12.sp, fontWeight = FontWeight.Black)
                    }
                    items(filteredTxns, key = { it.transactionId }) { txn ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, AdminColors.SurfaceBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("${txn.type} • 🪙 ${nf.format(txn.amount)}", color = AdminColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                Text("From: ${txn.sellerName} -> To: ${txn.receiverName} (${txn.receiverPid})", color = AdminColors.TextSecondary, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }

            else -> {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(payments, key = { it.paymentId }) { pay ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, AdminColors.SurfaceBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${pay.paymentId} • ${pay.targetName}", color = AdminColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text("${pay.amount} ${pay.currency} • ${pay.method} • ${pay.status}", color = AdminColors.TextSecondary, fontSize = 11.sp)
                                }
                                if (canReversePayments && pay.status == "SUCCESSFUL") {
                                    OutlinedButton(onClick = { viewModel.reversePayment(pay.paymentId, "Owner reversal") }) {
                                        Text("Reverse", color = AdminColors.CoralRed, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Owner / Authorized Staff: Direct Sell / Send Diamonds to any User ID
    if (showDirectSellDialog) {
        var userId by remember { mutableStateOf("") }
        var amountStr by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("Owner diamond sale") }
        AlertDialog(
            onDismissRequest = { showDirectSellDialog = false },
            containerColor = Color.White,
            title = { Text("Sell Diamond to User", color = AdminColors.Cyan, fontWeight = FontWeight.Black) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = userId,
                        onValueChange = { userId = it },
                        label = { Text("Recipient User ID") },
                        singleLine = true,
                        colors = adminOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("sell_diamond_uid_input")
                    )
                    OutlinedTextField(
                        value = amountStr,
                        onValueChange = { amountStr = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Diamond Amount") },
                        singleLine = true,
                        colors = adminOutlinedTextFieldColors(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().testTag("sell_diamond_amount_input")
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Note") },
                        singleLine = true,
                        colors = adminOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amountStr.toLongOrNull() ?: 0L
                        if (userId.isNotBlank() && amt > 0L) {
                            viewModel.ownerSendDiamondsToUser(userId.trim(), amt, note)
                            showDirectSellDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AdminColors.Cyan),
                    modifier = Modifier.testTag("sell_diamond_confirm_btn")
                ) { Text("Send", color = Color.White, fontWeight = FontWeight.Black) }
            },
            dismissButton = { TextButton(onClick = { showDirectSellDialog = false }) { Text("Cancel") } }
        )
    }

    // Owner: Create Diamond Seller with User ID, Name, Email, Password (+ optional initial stock)
    if (showCreateSellerDialog) {
        var sellerUid by remember { mutableStateOf("") }
        var sellerName by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        var password by remember { mutableStateOf("") }
        var showPwd by remember { mutableStateOf(false) }
        var initialStockStr by remember { mutableStateOf("0") }
        AlertDialog(
            onDismissRequest = { showCreateSellerDialog = false },
            containerColor = Color.White,
            title = { Text("Create Diamond Seller", color = AdminColors.Gold, fontWeight = FontWeight.Black) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = sellerUid,
                        onValueChange = { sellerUid = it },
                        label = { Text("User ID Number") },
                        singleLine = true,
                        colors = adminOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("create_seller_uid_input")
                    )
                    OutlinedTextField(
                        value = sellerName,
                        onValueChange = { sellerName = it },
                        label = { Text("Seller Name") },
                        singleLine = true,
                        colors = adminOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("create_seller_name_input")
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Seller Email (for Panel Login)") },
                        singleLine = true,
                        colors = adminOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("create_seller_email_input")
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        singleLine = true,
                        colors = adminOutlinedTextFieldColors(),
                        visualTransformation = if (showPwd) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showPwd = !showPwd }) {
                                Icon(if (showPwd) Icons.Default.VisibilityOff else Icons.Default.Visibility, contentDescription = null)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("create_seller_pwd_input")
                    )
                    OutlinedTextField(
                        value = initialStockStr,
                        onValueChange = { initialStockStr = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Initial Diamond Stock (Optional)") },
                        singleLine = true,
                        colors = adminOutlinedTextFieldColors(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.createDiamondSellerWithCredentials(
                            sellerUid = sellerUid,
                            name = sellerName,
                            email = email,
                            password = password,
                            initialStock = initialStockStr.toLongOrNull() ?: 0L
                        )
                        showCreateSellerDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AdminColors.GoldBright),
                    modifier = Modifier.testTag("create_seller_submit_btn")
                ) { Text("Create", color = Color.Black, fontWeight = FontWeight.Black) }
            },
            dismissButton = { TextButton(onClick = { showCreateSellerDialog = false }) { Text("Cancel") } }
        )
    }

    if (registerCoinCurrency) {
        var uid by remember { mutableStateOf("") }
        var name by remember { mutableStateOf("") }
        var country by remember { mutableStateOf("Bangladesh") }
        AlertDialog(
            onDismissRequest = { registerCoinCurrency = false },
            containerColor = Color.White,
            title = { Text("Register Coin Seller", color = AdminColors.Gold, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = uid, onValueChange = { uid = it }, label = { Text("Seller User ID / UID") }, colors = adminOutlinedTextFieldColors())
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Display Name") }, colors = adminOutlinedTextFieldColors())
                    OutlinedTextField(value = country, onValueChange = { country = it }, label = { Text("Country") }, colors = adminOutlinedTextFieldColors())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (uid.isNotBlank()) viewModel.registerSeller(uid, uid, name, SellerCurrency.COIN, country)
                    registerCoinCurrency = false
                }) { Text("Register") }
            },
            dismissButton = { TextButton(onClick = { registerCoinCurrency = false }) { Text("Cancel") } }
        )
    }

    allocateSeller?.let { seller ->
        var amt by remember { mutableStateOf("50000") }
        var reason by remember { mutableStateOf("Owner stock issue") }
        AlertDialog(
            onDismissRequest = { allocateSeller = null },
            containerColor = Color.White,
            title = { Text("Allocate ${seller.currency.name} Stock", color = AdminColors.Gold, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = amt, onValueChange = { amt = it.filter { c -> c.isDigit() } }, label = { Text("Amount") }, colors = adminOutlinedTextFieldColors())
                    OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Reason") }, colors = adminOutlinedTextFieldColors())
                }
            },
            confirmButton = {
                Button(onClick = {
                    val v = amt.toLongOrNull() ?: 0L
                    if (v > 0) viewModel.allocateSellerStock(seller.sellerUid, seller.currency, v, reason)
                    allocateSeller = null
                }) { Text("Allocate") }
            },
            dismissButton = { TextButton(onClick = { allocateSeller = null }) { Text("Cancel") } }
        )
    }

    transferSeller?.let { seller ->
        var targetUid by remember { mutableStateOf("") }
        var amt by remember { mutableStateOf("") }
        var reason by remember { mutableStateOf("Official top-up") }
        AlertDialog(
            onDismissRequest = { transferSeller = null },
            containerColor = Color.White,
            title = { Text("Send ${seller.currency.name}S from ${seller.displayName}", color = AdminColors.Emerald, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Available: ${nf.format(seller.remainingBalance)} ${seller.currency.name}", color = AdminColors.Cyan, fontSize = 12.sp)
                    OutlinedTextField(value = targetUid, onValueChange = { targetUid = it }, label = { Text("Verified Recipient User ID") }, colors = adminOutlinedTextFieldColors())
                    OutlinedTextField(value = amt, onValueChange = { amt = it.filter { c -> c.isDigit() } }, label = { Text("Amount") }, colors = adminOutlinedTextFieldColors())
                    OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Note") }, colors = adminOutlinedTextFieldColors())
                }
            },
            confirmButton = {
                Button(onClick = {
                    val v = amt.toLongOrNull() ?: 0L
                    if (v > 0 && targetUid.isNotBlank()) viewModel.transferSellerToUser(seller.sellerUid, targetUid, seller.currency, v, reason)
                    transferSeller = null
                }) { Text("Send") }
            },
            dismissButton = { TextButton(onClick = { transferSeller = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun SellerCard(
    seller: SellerAccount,
    canAllocate: Boolean,
    nf: NumberFormat,
    onAllocate: () -> Unit,
    onTransfer: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        border = BorderStroke(1.dp, AdminColors.SurfaceBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("${seller.displayName} (ID: ${seller.sellerPid})", color = AdminColors.TextPrimary, fontWeight = FontWeight.Bold)
            Text(
                "Received: ${nf.format(seller.receivedTotal)} • Sold: ${nf.format(seller.distributedTotal)} • Remaining: ${nf.format(seller.remainingBalance)} ${seller.currency.name}",
                color = AdminColors.Cyan,
                fontSize = 11.5.sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (canAllocate) {
                    OutlinedButton(onClick = onAllocate) {
                        Text("+ Add Stock", color = AdminColors.Gold, fontSize = 11.sp)
                    }
                }
                OutlinedButton(onClick = onTransfer) {
                    Text("Send to User ID", color = AdminColors.Emerald, fontSize = 11.sp)
                }
            }
        }
    }
}
