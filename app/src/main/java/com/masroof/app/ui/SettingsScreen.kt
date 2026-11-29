@file:OptIn(ExperimentalMaterial3Api::class)

package com.masroof.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.masroof.app.MainViewModel
import com.masroof.app.data.AppSettings
import com.masroof.app.data.BudgetMode
import com.masroof.app.data.CategoryEntity
import com.masroof.app.data.Summary
import com.masroof.app.data.formatMinutesOfDay
import com.masroof.app.data.formatMoney
import java.time.LocalDate

@Composable
fun SettingsScreen(
    vm: MainViewModel,
    settings: AppSettings,
    summary: Summary,
    categories: List<CategoryEntity>,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onEditBudget: () -> Unit
) {
    val context = LocalContext.current
    var showCurrency by remember { mutableStateOf(false) }
    var showNewPeriod by remember { mutableStateOf(false) }
    var showAddCategory by remember { mutableStateOf(false) }
    var showErase by remember { mutableStateOf(false) }
    var pendingRestore by remember { mutableStateOf<Uri?>(null) }

    val jsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) vm.exportJson(uri)
    }
    val csvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) vm.exportCsv(uri)
    }
    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) pendingRestore = uri
    }
    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted: Boolean ->
        if (granted) {
            vm.setReminder(true, settings.reminderMinutes)
        } else {
            vm.toast("اسمح بالإشعارات من إعدادات الهاتف عشان التذكير يشتغل")
        }
    }

    fun toggleReminder(on: Boolean) {
        if (!on) {
            vm.setReminder(false, settings.reminderMinutes)
            return
        }
        val needsPermission = Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            vm.setReminder(true, settings.reminderMinutes)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("الإعدادات") },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "رجوع"
                        )
                    }
                }
            )
        }
    ) { inner ->
        ContentWidth(modifier = Modifier.padding(inner)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(PaddingValues(horizontal = 16.dp, vertical = 8.dp)),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SectionCard(title = "الميزانية") {
                    val modeName = when (settings.mode) {
                        BudgetMode.BALANCE -> "رصيد كلي"
                        BudgetMode.WEEKLY -> "ميزانية أسبوعية"
                        BudgetMode.MONTHLY -> "ميزانية شهرية"
                    }
                    Text(
                        text = modeName + ": " + formatMoney(settings.budgetMinor) + " " + settings.currency,
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (settings.carryMinor != 0L) {
                        Text(
                            text = "مرحّل من الفترة السابقة: " +
                                formatMoney(settings.carryMinor) + " " + settings.currency,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = onEditBudget, modifier = Modifier.weight(1f)) {
                            Text("تعديل")
                        }
                        FilledTonalButton(
                            onClick = { showNewPeriod = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("فترة جديدة")
                        }
                    }
                }

                SectionCard(title = "المظهر والعملة") {
                    SwitchRow(
                        label = "الوضع الليلي",
                        checked = settings.darkMode,
                        onChange = { vm.setDarkMode(it) }
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "العملة: " + settings.currency,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { showCurrency = true }) { Text("تغيير") }
                    }
                }

                SectionCard(title = "تذكير نهاية اليوم") {
                    SwitchRow(
                        label = "ذكّرني أراجع مصاريفي",
                        checked = settings.reminderEnabled,
                        onChange = { toggleReminder(it) }
                    )
                    if (settings.reminderEnabled) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "وقت التذكير",
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = {
                                    vm.setReminder(true, (settings.reminderMinutes + 1440 - 30) % 1440)
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp)
                            ) {
                                Text("−")
                            }
                            Text(
                                text = formatMinutesOfDay(settings.reminderMinutes),
                                style = MaterialTheme.typography.titleMedium
                            )
                            OutlinedButton(
                                onClick = {
                                    vm.setReminder(true, (settings.reminderMinutes + 30) % 1440)
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp)
                            ) {
                                Text("+")
                            }
                        }
                    }
                    Text(
                        text = "إشعار هادي بدون صوت. على هواوي وشاومي: فعّل التشغيل التلقائي " +
                            "واستثنِ التطبيق من توفير الطاقة عشان التذكير يوصل في معاده.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                SectionCard(title = "التصنيفات") {
                    categories.forEach { c ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = c.emoji + "  " + c.name,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { vm.deleteCategory(c) }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "حذف التصنيف"
                                )
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = { showAddCategory = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("＋ تصنيف جديد")
                    }
                }

                SectionCard(title = "البيانات") {
                    OutlinedButton(
                        onClick = { jsonLauncher.launch("masroof-backup-" + LocalDate.now() + ".json") },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("نسخ احتياطي (JSON)")
                    }
                    OutlinedButton(
                        onClick = {
                            restoreLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("استرجاع من نسخة احتياطية")
                    }
                    OutlinedButton(
                        onClick = { csvLauncher.launch("masroof-" + LocalDate.now() + ".csv") },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("تصدير لـ Excel (CSV)")
                    }
                    TextButton(
                        onClick = { showErase = true },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("مسح كل العمليات")
                    }
                }

                Text(
                    text = "مصروفي • الإصدار 1.0 • بياناتك محفوظة على جهازك فقط ومفيش إنترنت مطلوب.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
        }
    }

    if (showCurrency) {
        CurrencyDialog(
            current = settings.currency,
            onSave = {
                vm.setCurrency(it)
                showCurrency = false
            },
            onDismiss = { showCurrency = false }
        )
    }
    if (showNewPeriod) {
        NewPeriodDialog(
            settings = settings,
            summary = summary,
            onConfirm = { carry ->
                vm.startNewPeriod(carry)
                showNewPeriod = false
            },
            onDismiss = { showNewPeriod = false }
        )
    }
    if (showAddCategory) {
        AddCategoryDialog(
            onDismiss = { showAddCategory = false },
            onAdd = { name, emoji ->
                vm.addCategory(name, emoji)
                showAddCategory = false
            }
        )
    }
    if (showErase) {
        ConfirmDialog(
            title = "مسح كل العمليات؟",
            text = "هيتم حذف كل العمليات نهائياً (الميزانية والإعدادات هتفضل). اعمل نسخة احتياطية الأول لو محتاجها.",
            confirmLabel = "امسح",
            onConfirm = {
                vm.eraseAllTransactions()
                showErase = false
            },
            onDismiss = { showErase = false }
        )
    }
    val restoreUri = pendingRestore
    if (restoreUri != null) {
        ConfirmDialog(
            title = "استرجاع نسخة احتياطية؟",
            text = "هيتم استبدال كل بياناتك الحالية بمحتوى النسخة.",
            confirmLabel = "استرجاع",
            onConfirm = {
                vm.restoreFrom(restoreUri)
                pendingRestore = null
            },
            onDismiss = { pendingRestore = null }
        )
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            content()
        }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
