package com.example.admin.ui.tabs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.admin.model.AdminPermission
import com.example.admin.model.SupportTicket
import com.example.admin.ui.AdminColors
import com.example.admin.ui.adminFilterChipColors
import com.example.admin.ui.adminOutlinedTextFieldColors
import com.example.admin.viewmodel.AdminViewModel
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun SupportCommsTab(viewModel: AdminViewModel) {
    val tickets by viewModel.supportTickets.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val canManageSupport = viewModel.hasPermission(AdminPermission.MANAGE_SUPPORT)
    val canSendPush = viewModel.hasPermission(AdminPermission.SEND_NOTIFICATIONS)

    var subTab by remember { mutableIntStateOf(0) }
    var statusFilter by remember { mutableStateOf("ALL") }
    var replyingTicket by remember { mutableStateOf<SupportTicket?>(null) }

    var pushTitle by remember { mutableStateOf("") }
    var pushBody by remember { mutableStateOf("") }
    var pushAudience by remember { mutableStateOf("ALL_USERS") }
    var pushCountry by remember { mutableStateOf("ALL") }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp).testTag("support_comms_tab")) {
        TabRow(selectedTabIndex = subTab, containerColor = Color.White, contentColor = AdminColors.Purple) {
            Tab(selected = subTab == 0, onClick = { subTab = 0 }, text = { Text("CS Tickets (${tickets.size})") })
            Tab(selected = subTab == 1, onClick = { subTab = 1 }, text = { Text("Push Broadcasts (${notifications.size})") })
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (subTab == 0) {
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("ALL", "OPEN", "ESCALATED", "RESOLVED").forEach { st ->
                    FilterChip(
                        selected = statusFilter == st,
                        onClick = { statusFilter = st },
                        colors = adminFilterChipColors(),
                        label = { Text(st, fontSize = 10.sp) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            val visibleTickets = tickets.filter { statusFilter == "ALL" || it.status.equals(statusFilter, true) }
            if (visibleTickets.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AdminColors.SurfaceCard,
                    border = BorderStroke(1.dp, AdminColors.SurfaceBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("No support tickets in this queue.", color = AdminColors.TextSecondary, fontSize = 12.sp, modifier = Modifier.padding(16.dp))
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(visibleTickets, key = { it.ticketId }) { ticket ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, AdminColors.SurfaceBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${ticket.subject} (${ticket.country})", color = AdminColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                    Text(
                                        ticket.status,
                                        color = if (ticket.status == "RESOLVED") AdminColors.Emerald else AdminColors.WarningAmber,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                                Text("From: ${ticket.userName} (${ticket.userUid})", color = AdminColors.Cyan, fontSize = 11.sp)
                                Text(ticket.message, color = AdminColors.TextSecondary, fontSize = 12.sp)
                                if (ticket.reply.isNotBlank()) {
                                    Text("Reply: ${ticket.reply}", color = AdminColors.Emerald, fontSize = 11.sp)
                                }
                                if (canManageSupport) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedButton(onClick = { replyingTicket = ticket }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                                            Text("Reply / Update", color = AdminColors.TextPrimary, fontSize = 11.sp)
                                        }
                                        OutlinedButton(
                                            onClick = { viewModel.resolveSupportTicket(ticket.ticketId, ticket.reply.ifBlank { "Resolved by CS team" }, "RESOLVED") },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text("Mark Resolved", color = AdminColors.Emerald, fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (canSendPush) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, AdminColors.SurfaceBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("SEND TARGETED NOTIFICATION", color = AdminColors.Gold, fontSize = 12.sp, fontWeight = FontWeight.Black)
                                OutlinedTextField(value = pushTitle, onValueChange = { pushTitle = it }, label = { Text("Title") }, colors = adminOutlinedTextFieldColors(), modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = pushBody, onValueChange = { pushBody = it }, label = { Text("Message Body") }, colors = adminOutlinedTextFieldColors(), modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = pushAudience, onValueChange = { pushAudience = it }, label = { Text("Audience (ALL_USERS / HOSTS / AGENCIES / SELLERS)") }, colors = adminOutlinedTextFieldColors(), modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = pushCountry, onValueChange = { pushCountry = it }, label = { Text("Country Scope (ALL or country name)") }, colors = adminOutlinedTextFieldColors(), modifier = Modifier.fillMaxWidth())
                                Button(
                                    onClick = {
                                        if (pushTitle.isNotBlank() && pushBody.isNotBlank()) {
                                            viewModel.sendNotification(pushTitle.trim(), pushBody.trim(), pushAudience.trim(), pushCountry.trim())
                                            pushTitle = ""
                                            pushBody = ""
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = AdminColors.GoldBright),
                                    modifier = Modifier.fillMaxWidth().testTag("send_push_notification_btn")
                                ) {
                                    Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Queue Push Broadcast", color = Color.Black, fontWeight = FontWeight.Black)
                                }
                            }
                        }
                    }
                }

                items(notifications, key = { it.notifId }) { n ->
                    val timeStr = remember(n.timestamp) { SimpleDateFormat("dd MMM HH:mm", Locale.US).format(Date(n.timestamp)) }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, AdminColors.SurfaceBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(n.title, color = AdminColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(timeStr, color = AdminColors.TextMuted, fontSize = 10.sp)
                            }
                            Text(n.body, color = AdminColors.TextSecondary, fontSize = 12.sp)
                            Text("Target: ${n.targetAudience} • Country: ${n.countryScope}", color = AdminColors.Cyan, fontSize = 10.5.sp)
                        }
                    }
                }
            }
        }
    }

    replyingTicket?.let { t ->
        var reply by remember { mutableStateOf(t.reply) }
        var status by remember { mutableStateOf(t.status) }
        AlertDialog(
            onDismissRequest = { replyingTicket = null },
            containerColor = Color.White,
            title = { Text("Ticket ${t.ticketId}", color = AdminColors.TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = reply, onValueChange = { reply = it }, label = { Text("Official Reply") }, colors = adminOutlinedTextFieldColors())
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("IN_PROGRESS", "ESCALATED", "RESOLVED").forEach { st ->
                            FilterChip(selected = status == st, onClick = { status = st }, colors = adminFilterChipColors(), label = { Text(st, fontSize = 10.sp) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.resolveSupportTicket(t.ticketId, reply.trim(), status)
                        replyingTicket = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AdminColors.GoldBright)
                ) { Text("Update Ticket", color = Color.Black, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { replyingTicket = null }) { Text("Cancel") } }
        )
    }
}
