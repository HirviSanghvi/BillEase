package com.billease.ui.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import java.math.BigDecimal
import com.billease.domain.calculator.SalesSummary
import com.billease.invoice.InvoiceShareHelper
import com.billease.ui.model.BillStatus
import com.billease.ui.model.PaymentMethod
import com.billease.ui.model.PaymentStatus
import com.billease.ui.screens.bill.BillHistoryScreen
import com.billease.ui.screens.bill.BillPreviewScreen
import com.billease.ui.screens.bill.CreateBillScreen
import com.billease.ui.screens.dashboard.DashboardScreen
import com.billease.ui.screens.reports.SalesReportsScreen
import com.billease.ui.screens.settings.MoreScreen
import com.billease.ui.screens.settings.SettingsScreen
import com.billease.ui.screens.setup.ShopSetupScreen
import com.billease.ui.state.BillEaseViewModel

private sealed class BottomTab(val route: String, val label: String, val icon: ImageVector) {
    data object Dashboard : BottomTab("dashboard", "Dashboard", Icons.Default.Home)
    data object NewBill : BottomTab("new_bill", "New Bill", Icons.Default.AddCircle)
    data object History : BottomTab("history", "History", Icons.Default.History)
    data object Reports : BottomTab("reports", "Reports", Icons.Default.Assessment)
}

@Composable
fun BillEaseNavGraph(
    viewModel: BillEaseViewModel = viewModel(),
    onLogout: () -> Unit = {}
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val shopProfile by viewModel.shopProfile.collectAsState()
    val bills by viewModel.bills.collectAsState()
    val backupState by viewModel.backupState.collectAsState()

    val tabs = listOf(BottomTab.Dashboard, BottomTab.NewBill, BottomTab.History, BottomTab.Reports)
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val showBottomBar = tabs.any { it.route == currentDestination?.route }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    tabs.forEach { tab ->
                        val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        inclusive = false
                                    }
                                    launchSingleTop = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = BottomTab.Dashboard.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(BottomTab.Dashboard.route) {
                DashboardScreen(
                    shopProfile = shopProfile,
                    bills = bills,
                    onCreateBill = { navController.navigate(BottomTab.NewBill.route) },
                    onOpenShopSetup = { navController.navigate("shop_setup") },
                    onOpenBillPreview = { billId -> navController.navigate("bill_preview/$billId") },
                    onOpenReports = { navController.navigate(BottomTab.Reports.route) },
                    onOpenHistory = { navController.navigate(BottomTab.History.route) },
                    onOpenSettings = { navController.navigate("settings") },
                    onOpenMore = { navController.navigate("more") }
                )
            }

            composable(BottomTab.NewBill.route) {
                CreateBillScreen(
                    shopProfile = shopProfile,
                    savedCustomers = viewModel.getSavedCustomers(),
                    onSaveBill = { items, name, mobile, email, address, gstin, overallDisc, method, status, paidPaise ->
                        val saved = viewModel.createBill(
                            items = items,
                            customerName = name,
                            customerMobile = mobile,
                            customerEmail = email,
                            customerAddress = address,
                            customerGstin = gstin,
                            overallDiscountPercent = overallDisc,
                            paymentMethod = method,
                            paymentStatus = status,
                            paidAmountPaise = paidPaise
                        )
                        navController.navigate("bill_preview/${saved.billId}") {
                            popUpTo(BottomTab.Dashboard.route)
                        }
                    }
                )
            }

            composable(BottomTab.History.route) {
                BillHistoryScreen(
                    bills = bills,
                    onOpenBillPreview = { billId -> navController.navigate("bill_preview/$billId") }
                )
            }

            composable(BottomTab.Reports.route) {
                val activeBills = bills.filter { it.status == BillStatus.ACTIVE }
                val cancelledCount = bills.count { it.status == BillStatus.CANCELLED }
                val cashTotal = activeBills
                    .filter { it.paymentStatus == PaymentStatus.PAID && it.paymentMethod == PaymentMethod.CASH }
                    .sumOf { it.grandTotalPaise }
                val upiTotal = activeBills
                    .filter { it.paymentStatus == PaymentStatus.PAID && it.paymentMethod == PaymentMethod.UPI }
                    .sumOf { it.grandTotalPaise }
                val unpaidTotal = activeBills
                    .filter { it.paymentStatus == PaymentStatus.UNPAID }
                    .sumOf { it.grandTotalPaise }

                val summary = SalesSummary(
                    totalCollectedSales = BigDecimal.valueOf(cashTotal + upiTotal, 2),
                    totalUnpaidAmount = BigDecimal.valueOf(unpaidTotal, 2),
                    cashTotal = BigDecimal.valueOf(cashTotal, 2),
                    upiTotal = BigDecimal.valueOf(upiTotal, 2),
                    activeBillCount = activeBills.size,
                    cancelledBillCount = cancelledCount
                )

                SalesReportsScreen(
                    todaySummary = summary,
                    monthlySummary = summary
                )
            }

            composable("shop_setup") {
                ShopSetupScreen(
                    currentProfile = shopProfile,
                    onSave = { updated ->
                        viewModel.updateShopProfile(updated)
                        navController.popBackStack()
                    },
                    onBack = { navController.popBackStack() },
                    onLogout = onLogout
                )
            }

            composable("settings") {
                SettingsScreen(
                    backupState = backupState,
                    onBack = { navController.popBackStack() },
                    onLogout = onLogout
                )
            }

            composable("more") {
                MoreScreen(
                    onBack = { navController.popBackStack() },
                    onNewBill = { navController.navigate(BottomTab.NewBill.route) },
                    onOpenHistory = { navController.navigate(BottomTab.History.route) },
                    onOpenReports = { navController.navigate(BottomTab.Reports.route) },
                    onOpenShopSetup = { navController.navigate("shop_setup") },
                    onOpenSettings = { navController.navigate("settings") },
                    onExportCsv = {
                        runCatching {
                            val csvFile = com.billease.utils.SalesCsvExporter.exportToCsv(context, bills)
                            val uri = androidx.core.content.FileProvider.getUriForFile(
                                context,
                                "${context.packageName}.fileprovider",
                                csvFile
                            )
                            val share = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                type = "text/csv"
                                putExtra(android.content.Intent.EXTRA_STREAM, uri)
                                addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(android.content.Intent.createChooser(share, "Export Sales CSV"))
                        }.onFailure {
                            android.widget.Toast.makeText(
                                context,
                                "Unable to export CSV: ${it.message}",
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                )
            }

            composable(
                route = "bill_preview/{billId}",
                arguments = listOf(navArgument("billId") { type = NavType.StringType })
            ) { backStackEntry ->
                val billId = backStackEntry.arguments?.getString("billId").orEmpty()
                val bill = bills.firstOrNull { it.billId == billId } ?: viewModel.getBillById(billId)
                if (bill != null) {
                    BillPreviewScreen(
                        bill = bill,
                        shopProfile = shopProfile,
                        onBack = { navController.popBackStack() },
                        onCancelBill = { id -> viewModel.cancelBill(id) },
                        onRefundBill = { id -> viewModel.refundBill(id) },
                        onRecordPayment = { id, paise -> viewModel.recordPayment(id, paise) },
                        onSharePdf = { target ->
                            InvoiceShareHelper.shareInvoicePdf(context, shopProfile, target)
                        },
                        onShareWhatsAppDirect = { target ->
                            InvoiceShareHelper.shareInvoiceDirectlyToWhatsApp(context, shopProfile, target)
                        },
                        onSendPaymentReminder = { target ->
                            InvoiceShareHelper.sendPaymentReminderOnWhatsApp(context, shopProfile, target)
                        }
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Loading bill preview...",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        }
    }
}
