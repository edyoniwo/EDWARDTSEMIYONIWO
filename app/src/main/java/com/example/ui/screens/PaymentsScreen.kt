package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.InvoiceCategory
import com.example.model.InvoiceStatus
import com.example.model.PaymentChannel
import com.example.model.StudentRecord
import com.example.model.TuitionInvoice
import com.example.model.formatCurrencyCents
import com.example.model.parseEnumOrDefault
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MonoLabelStyle
import com.example.ui.theme.TealLuminous

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PaymentsScreen(
    invoices: List<TuitionInvoice>,
    students: List<StudentRecord>,
    isWideLayout: Boolean,
    onCreateInvoice: (String, StudentRecord, InvoiceCategory, Long, String, String) -> Unit,
    onRecordPayment: (TuitionInvoice, Long, PaymentChannel) -> Unit,
    onVoidInvoice: (TuitionInvoice) -> Unit
) {
    var filterStatus by remember { mutableStateOf<InvoiceStatus?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var paymentTarget by remember { mutableStateOf<TuitionInvoice?>(null) }

    val totalBilled = invoices.sumOf { it.amountCents }
    val totalPaid = invoices.sumOf { it.paidCents }
    val collectionRatio = if (totalBilled > 0L) (totalPaid.toFloat() / totalBilled.toFloat()).coerceIn(0f, 1f) else 0f

    val filteredInvoices = remember(invoices, filterStatus) {
        if (filterStatus == null) invoices else invoices.filter { it.status == filterStatus!!.name }
    }

    if (isWideLayout) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            LazyColumn(
                modifier = Modifier.weight(0.85f).fillMaxHeight(),
                contentPadding = PaddingValues(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    LedgerSummaryCard(
                        studentsEmpty = students.isEmpty(),
                        invoiceCount = invoices.size,
                        totalPaid = totalPaid,
                        totalBilled = totalBilled,
                        collectionRatio = collectionRatio,
                        onOpenCreate = { showCreateDialog = true }
                    )
                }
                item {
                    FilterChipsRow(
                        filterStatus = filterStatus,
                        onSelectStatus = { filterStatus = it }
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1.15f).fillMaxHeight(),
                contentPadding = PaddingValues(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (filteredInvoices.isEmpty()) {
                    item { EmptyInvoicesCard(studentsEmpty = students.isEmpty()) }
                } else {
                    items(filteredInvoices, key = { it.id }) { invoice ->
                        InvoiceCard(
                            invoice = invoice,
                            onRecordPayment = { paymentTarget = invoice },
                            onVoid = { onVoidInvoice(invoice) }
                        )
                    }
                }
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                LedgerSummaryCard(
                    studentsEmpty = students.isEmpty(),
                    invoiceCount = invoices.size,
                    totalPaid = totalPaid,
                    totalBilled = totalBilled,
                    collectionRatio = collectionRatio,
                    onOpenCreate = { showCreateDialog = true }
                )
            }

            item {
                FilterChipsRow(
                    filterStatus = filterStatus,
                    onSelectStatus = { filterStatus = it }
                )
            }

            if (filteredInvoices.isEmpty()) {
                item { EmptyInvoicesCard(studentsEmpty = students.isEmpty()) }
            } else {
                items(filteredInvoices, key = { it.id }) { invoice ->
                    InvoiceCard(
                        invoice = invoice,
                        onRecordPayment = { paymentTarget = invoice },
                        onVoid = { onVoidInvoice(invoice) }
                    )
                }
            }
        }
    }

    if (showCreateDialog && students.isNotEmpty()) {
        CreateInvoiceDialog(
            students = students,
            onDismiss = { showCreateDialog = false },
            onConfirm = { invNum, stu, cat, amountCents, curr, due ->
                onCreateInvoice(invNum, stu, cat, amountCents, curr, due)
                showCreateDialog = false
            }
        )
    }

    paymentTarget?.let { target ->
        RecordPaymentDialog(
            invoice = target,
            onDismiss = { paymentTarget = null },
            onConfirm = { payCents, channel ->
                onRecordPayment(target, payCents, channel)
                paymentTarget = null
            }
        )
    }
}

@Composable
private fun LedgerSummaryCard(
    studentsEmpty: Boolean,
    invoiceCount: Int,
    totalPaid: Long,
    totalBilled: Long,
    collectionRatio: Float,
    onOpenCreate: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Institutional Fee & Tuition Ledger",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "HMAC-SHA256 Signed Receipts  •  Immutable PAID State",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onOpenCreate,
                    enabled = !studentsEmpty,
                    modifier = Modifier.testTag("create_invoice_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Invoice")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Collected", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = formatCurrencyCents(totalPaid),
                        style = MaterialTheme.typography.headlineSmall,
                        color = EmeraldSuccess
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Outstanding", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = formatCurrencyCents((totalBilled - totalPaid).coerceAtLeast(0L)),
                        style = MaterialTheme.typography.headlineSmall,
                        color = GoldAccent
                    )
                }
            }

            val trackColor = MaterialTheme.colorScheme.surfaceVariant
            Canvas(modifier = Modifier.fillMaxWidth().height(12.dp)) {
                drawRoundRect(
                    color = trackColor,
                    cornerRadius = CornerRadius(12f, 12f),
                    size = size
                )
                drawRoundRect(
                    color = TealLuminous,
                    cornerRadius = CornerRadius(12f, 12f),
                    size = Size(width = size.width * collectionRatio, height = size.height)
                )
            }
            Text(
                text = "${(collectionRatio * 100).toInt()}% settled across $invoiceCount ledger entries",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterChipsRow(
    filterStatus: InvoiceStatus?,
    onSelectStatus: (InvoiceStatus?) -> Unit
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        FilterChip(
            selected = filterStatus == null,
            onClick = { onSelectStatus(null) },
            label = { Text("All") }
        )
        InvoiceStatus.entries.forEach { st ->
            FilterChip(
                selected = filterStatus == st,
                onClick = { onSelectStatus(if (filterStatus == st) null else st) },
                label = { Text(st.label) }
            )
        }
    }
}

@Composable
private fun EmptyInvoicesCard(studentsEmpty: Boolean) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(36.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (studentsEmpty) "Enroll a student first to issue tuition invoices." else "No invoices in this filter.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InvoiceCard(
    invoice: TuitionInvoice,
    onRecordPayment: () -> Unit,
    onVoid: () -> Unit
) {
    val status = parseEnumOrDefault(invoice.status, InvoiceStatus.PENDING)
    val category = parseEnumOrDefault(invoice.category, InvoiceCategory.TUITION)
    val channel = parseEnumOrDefault(invoice.paymentChannel, PaymentChannel.PORTAL_CHECKOUT)
    val isLocked = status == InvoiceStatus.PAID || status == InvoiceStatus.VOID

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${invoice.studentName}  •  ${category.label}",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "${invoice.invoiceNumber}  •  Due ${invoice.dueDateLabel}",
                        style = MonoLabelStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = when (status) {
                        InvoiceStatus.PAID -> EmeraldSuccess.copy(alpha = 0.16f)
                        InvoiceStatus.PARTIAL -> GoldAccent.copy(alpha = 0.16f)
                        InvoiceStatus.VOID -> MaterialTheme.colorScheme.errorContainer
                        else -> MaterialTheme.colorScheme.primaryContainer
                    }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        if (isLocked) {
                            Icon(
                                Icons.Rounded.Lock,
                                contentDescription = null,
                                modifier = Modifier.size(12.dp),
                                tint = if (status == InvoiceStatus.PAID) EmeraldSuccess else MaterialTheme.colorScheme.error
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Text(
                            text = status.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = when (status) {
                                InvoiceStatus.PAID -> EmeraldSuccess
                                InvoiceStatus.VOID -> MaterialTheme.colorScheme.error
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Paid ${formatCurrencyCents(invoice.paidCents, invoice.currency)} / ${formatCurrencyCents(invoice.amountCents, invoice.currency)}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Text(
                        text = "HMAC: ${invoice.receiptSignature.take(18)}... (${channel.label})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (!isLocked) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = onVoid) {
                            Text("Void")
                        }
                        Button(
                            onClick = onRecordPayment,
                            modifier = Modifier.testTag("record_payment_${invoice.invoiceNumber}")
                        ) {
                            Text("Pay")
                        }
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Verified,
                            contentDescription = "Verified Receipt",
                            tint = if (status == InvoiceStatus.PAID) EmeraldSuccess else MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (status == InvoiceStatus.PAID) "Settled" else "Voided",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (status == InvoiceStatus.PAID) EmeraldSuccess else MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateInvoiceDialog(
    students: List<StudentRecord>,
    onDismiss: () -> Unit,
    onConfirm: (String, StudentRecord, InvoiceCategory, Long, String, String) -> Unit
) {
    var selectedStudent by remember { mutableStateOf(students.first()) }
    var invNumber by remember { mutableStateOf("INV-2026-${(1000..9999).random()}") }
    var category by remember { mutableStateOf(InvoiceCategory.TUITION) }
    var amountDollars by remember { mutableStateOf("1250") }
    var dueLabel by remember { mutableStateOf("2026-11-30") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Issue Tuition Invoice") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = invNumber, onValueChange = { invNumber = it }, label = { Text("Invoice #") }, singleLine = true)
                Text("Student: ${selectedStudent.fullName}", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    students.forEach { stu ->
                        FilterChip(
                            selected = selectedStudent.id == stu.id,
                            onClick = { selectedStudent = stu },
                            label = { Text(stu.fullName.substringBefore(" ")) }
                        )
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(InvoiceCategory.TUITION, InvoiceCategory.LAB_FEE, InvoiceCategory.HOSTEL).forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label.substringBefore(" ")) }
                        )
                    }
                }
                OutlinedTextField(value = amountDollars, onValueChange = { amountDollars = it }, label = { Text("Amount (USD)") }, singleLine = true)
                OutlinedTextField(value = dueLabel, onValueChange = { dueLabel = it }, label = { Text("Due Date") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cents = ((amountDollars.toDoubleOrNull() ?: 500.0) * 100).toLong().coerceIn(100L, 100_000_000L)
                    onConfirm(invNumber, selectedStudent, category, cents, "USD", dueLabel)
                },
                enabled = invNumber.trim().length >= 3
            ) {
                Text("Issue")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecordPaymentDialog(
    invoice: TuitionInvoice,
    onDismiss: () -> Unit,
    onConfirm: (Long, PaymentChannel) -> Unit
) {
    val remainingDollars = (invoice.balanceCents / 100.0)
    var payDollarsText by remember { mutableStateOf("%.2f".format(remainingDollars)) }
    var channel by remember { mutableStateOf(PaymentChannel.CARD_TOKEN) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Settle ${invoice.invoiceNumber}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Remaining balance: ${formatCurrencyCents(invoice.balanceCents, invoice.currency)}",
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = payDollarsText,
                    onValueChange = { payDollarsText = it },
                    label = { Text("Payment Amount (${invoice.currency})") },
                    singleLine = true
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(PaymentChannel.CARD_TOKEN, PaymentChannel.ACH_EXTERNAL, PaymentChannel.BURSAR_RECEIPT).forEach { ch ->
                        FilterChip(
                            selected = channel == ch,
                            onClick = { channel = ch },
                            label = { Text(ch.label.substringBefore(" ")) }
                        )
                    }
                }
                Text(
                    text = "A hardware-backed HMAC-SHA256 signature will seal this payment record.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cents = ((payDollarsText.toDoubleOrNull() ?: 0.0) * 100).toLong()
                        .coerceIn(1L, invoice.balanceCents.coerceAtLeast(1L))
                    onConfirm(cents, channel)
                }
            ) {
                Text("Sign & Record")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
