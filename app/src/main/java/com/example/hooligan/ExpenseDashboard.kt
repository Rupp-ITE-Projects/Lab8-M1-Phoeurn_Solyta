package com.example.hooligan

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.hooligan.data.ThemeMode
import com.example.hooligan.ui.theme.DefaultBadgeBg
import com.example.hooligan.ui.theme.DefaultBadgeFg
import com.example.hooligan.ui.theme.DrinksBadgeBg
import com.example.hooligan.ui.theme.DrinksBadgeFg
import com.example.hooligan.ui.theme.ErrorRed
import com.example.hooligan.ui.theme.ErrorRedDark
import com.example.hooligan.ui.theme.ErrorSoftBg
import com.example.hooligan.ui.theme.FoodBadgeBg
import com.example.hooligan.ui.theme.FoodBadgeFg
import com.example.hooligan.ui.theme.MintAccent
import com.example.hooligan.ui.theme.MintDeep
import com.example.hooligan.ui.theme.NavyCard
import com.example.hooligan.ui.theme.NavyElevated
import com.example.hooligan.ui.theme.NavyMutedText
import com.example.hooligan.ui.theme.ShoppingBadgeBg
import com.example.hooligan.ui.theme.ShoppingBadgeFg
import com.example.hooligan.ui.theme.TransportBadgeBg
import com.example.hooligan.ui.theme.TransportBadgeFg
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong

const val USD_TO_KHR_RATE = 4000

data class CategoryVisual(
    val icon: ImageVector,
    val containerColor: Color,
    val contentColor: Color
)

fun categoryVisualFor(category: String): CategoryVisual {
    return when (category.lowercase(Locale.ROOT)) {
        "food", "ម្ហូបអាហារ" -> CategoryVisual(
            icon = Icons.Outlined.Restaurant,
            containerColor = FoodBadgeBg,
            contentColor = FoodBadgeFg
        )
        "shopping", "ការទិញទំនិញ" -> CategoryVisual(
            icon = Icons.Outlined.ShoppingBag,
            containerColor = ShoppingBadgeBg,
            contentColor = ShoppingBadgeFg
        )
        "drinks", "ភេសជ្ជៈ" -> CategoryVisual(
            icon = Icons.Outlined.LocalCafe,
            containerColor = DrinksBadgeBg,
            contentColor = DrinksBadgeFg
        )
        "transport", "ការធ្វើដំណើរ" -> CategoryVisual(
            icon = Icons.Outlined.DirectionsCar,
            containerColor = TransportBadgeBg,
            contentColor = TransportBadgeFg
        )
        else -> CategoryVisual(
            icon = Icons.AutoMirrored.Outlined.ReceiptLong,
            containerColor = DefaultBadgeBg,
            contentColor = DefaultBadgeFg
        )
    }
}

fun formatCurrencyFromUsd(amountUsd: Double, defaultCurrency: String): String {
    return if (defaultCurrency == "USD") {
        val absFormatted = String.format(Locale.US, "$%.2f", abs(amountUsd))
        if (amountUsd < 0) "-$absFormatted" else absFormatted
    } else {
        val khr = (amountUsd * USD_TO_KHR_RATE).roundToLong()
        val absFormatted = NumberFormat.getNumberInstance(Locale.US).format(abs(khr))
        if (khr < 0) "-$absFormatted KHR" else "$absFormatted KHR"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseDashboard(
    uiState: ExpenseDashboardUiState,
    categories: List<String>,
    notificationsEnabled: Boolean,
    onTurnOnNotifications: () -> Unit,
    onExpenseClick: (Expense) -> Unit,
    onAddExpense: () -> Unit,
    onDeleteExpense: (Expense) -> Unit,
    onOpenSettings: () -> Unit,
    onRetry: () -> Unit,
    snackbarHostState: SnackbarHostState
) {
    var selectedCategory by rememberSaveable { mutableStateOf("All") }
    val defaultCurrency = uiState.settings.defaultCurrency
    val isDark = when (uiState.settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val expenses = uiState.expenses
    val filteredExpenses = if (selectedCategory == "All") {
        expenses
    } else {
        expenses.filter { it.category == selectedCategory }
    }

    val filteredThisMonthExpenses = if (selectedCategory == "All") {
        uiState.thisMonthExpenses
    } else {
        uiState.thisMonthExpenses.filter { it.category == selectedCategory }
    }

    val totalUsdForCard = filteredThisMonthExpenses.sumOf { expense ->
        if (expense.currency.equals("USD", ignoreCase = true)) {
            expense.amount
        } else {
            expense.amount / USD_TO_KHR_RATE.toDouble()
        }
    }

    val usdOnlyTotal = filteredThisMonthExpenses
        .filter { it.currency.equals("USD", ignoreCase = true) }
        .sumOf { it.amount }

    val khrOnlyTotal = filteredThisMonthExpenses
        .filter { it.currency.equals("KHR", ignoreCase = true) }
        .sumOf { it.amount }

    val targetCardValue = if (defaultCurrency == "USD") {
        totalUsdForCard.toFloat()
    } else {
        (totalUsdForCard * USD_TO_KHR_RATE).toFloat()
    }

    val animatedCardTotal by animateFloatAsState(
        targetValue = targetCardValue,
        animationSpec = tween(durationMillis = 450),
        label = "TotalCounterAnimation"
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "H",
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Text(
                                text = stringResource(id = R.string.dashboard_title),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    },
                    actions = {
                        Surface(
                            onClick = onOpenSettings,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = stringResource(id = R.string.settings_title),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    )
                )

                if (uiState.isSyncing) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddExpense,
                shape = RoundedCornerShape(16.dp),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                elevation = FloatingActionButtonDefaults.elevation(
                    defaultElevation = 4.dp,
                    pressedElevation = 6.dp
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = stringResource(id = R.string.action_add)
                )
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = dimensionResource(id = R.dimen.spacing_medium)),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // D15: Dashboard banner when notifications are off, with a way to turn them back on
            item {
                AnimatedVisibility(visible = !notificationsEnabled) {
                    NotificationsOffBanner(
                        onTurnOn = onTurnOnNotifications,
                        isDark = isDark
                    )
                }
            }

            // Short load-failed banner while keeping Room expenses visible
            item {
                AnimatedVisibility(visible = uiState.syncError) {
                    SyncErrorBanner(
                        onRetry = onRetry,
                        isDark = isDark
                    )
                }
            }

            item {
                MonthlyTotalCard(
                    animatedTotal = animatedCardTotal,
                    defaultCurrency = defaultCurrency,
                    expenseCount = filteredThisMonthExpenses.size,
                    selectedFilterLabel = if (selectedCategory == "All") {
                        stringResource(id = R.string.filter_all)
                    } else {
                        selectedCategory
                    },
                    usdOnlyTotal = usdOnlyTotal,
                    khrOnlyTotal = khrOnlyTotal
                )
            }

            // D13 Budget Display: Remaining Card + Progress Bar (derived from budget - all expenses this month)
            item {
                MonthlyBudgetCard(
                    monthlyBudgetUsd = uiState.settings.monthlyBudgetUsd,
                    thisMonthTotalUsd = uiState.thisMonthTotalUsd,
                    budgetLeftUsd = uiState.budgetLeftUsd,
                    isOverBudget = uiState.isOverBudget,
                    defaultCurrency = defaultCurrency,
                    isDark = isDark
                )
            }

            item {
                DashboardCategoryFilter(
                    categories = categories,
                    expenses = expenses,
                    selectedCategory = selectedCategory,
                    onSelectCategory = { selectedCategory = it }
                )
            }

            item {
                CategorySpending(
                    expenses = filteredExpenses,
                    defaultCurrency = defaultCurrency
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(id = R.string.recent_expenses_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${filteredExpenses.size}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .background(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = CircleShape
                            )
                            .padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }

            if (filteredExpenses.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(dimensionResource(id = R.dimen.spacing_extra_large)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(id = R.string.empty_expenses_message),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(
                    items = filteredExpenses,
                    key = { it.id }
                ) { expense ->
                    ExpenseRow(
                        expense = expense,
                        onClick = { onExpenseClick(expense) },
                        onDelete = { onDeleteExpense(expense) }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(84.dp))
            }
        }
    }
}

@Composable
private fun NotificationsOffBanner(
    onTurnOn: () -> Unit,
    isDark: Boolean
) {
    val containerColor = if (isDark) Color(0xFF2B2416) else Color(0xFFFFF8E6)
    val accentColor = if (isDark) Color(0xFFFFC14D) else Color(0xFFB45309)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.NotificationsOff,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(id = R.string.notif_off_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(id = R.string.notif_off_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = onTurnOn) {
                Text(
                    text = stringResource(id = R.string.action_turn_on),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
            }
        }
    }
}

@Composable
private fun SyncErrorBanner(
    onRetry: () -> Unit,
    isDark: Boolean
) {
    val containerColor = if (isDark) Color(0xFF33181D) else ErrorSoftBg
    val accentColor = if (isDark) ErrorRedDark else ErrorRed

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.CloudOff,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = stringResource(id = R.string.msg_sync_failed),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onRetry) {
                Text(
                    text = stringResource(id = R.string.action_retry),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
            }
        }
    }
}

@Composable
fun MonthlyBudgetCard(
    monthlyBudgetUsd: Double,
    thisMonthTotalUsd: Double,
    budgetLeftUsd: Double,
    isOverBudget: Boolean,
    defaultCurrency: String,
    isDark: Boolean
) {
    val dangerAccent = if (isDark) ErrorRedDark else ErrorRed
    val dangerContainer = if (isDark) Color(0xFF38161C) else ErrorSoftBg
    val okAccent = if (isDark) MintAccent else MintDeep

    val cardContainerColor = if (isOverBudget) dangerContainer else MaterialTheme.colorScheme.surface
    val cardBorder = if (isOverBudget) {
        BorderStroke(1.5.dp, dangerAccent)
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }

    val rawProgress = if (monthlyBudgetUsd > 0.0) {
        (thisMonthTotalUsd / monthlyBudgetUsd).toFloat()
    } else if (thisMonthTotalUsd > 0.0) {
        1f
    } else {
        0f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 450),
        label = "BudgetProgressAnimation"
    )

    val percentUsed = if (monthlyBudgetUsd > 0.0) {
        ((thisMonthTotalUsd / monthlyBudgetUsd) * 100.0).roundToInt()
    } else if (thisMonthTotalUsd > 0.0) {
        100
    } else {
        0
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = cardContainerColor),
        border = cardBorder,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isOverBudget) {
                        Icon(
                            imageVector = Icons.Outlined.WarningAmber,
                            contentDescription = null,
                            tint = dangerAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = stringResource(
                            id = if (isOverBudget) R.string.budget_over_title else R.string.budget_left_title
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isOverBudget) dangerAccent else MaterialTheme.colorScheme.onSurface
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = if (isOverBudget) dangerAccent else MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = stringResource(
                            id = if (isOverBudget) R.string.budget_over_badge else R.string.budget_on_track_badge
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isOverBudget) Color.White else MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Remaining amount prominently shown in default currency
            Text(
                text = formatCurrencyFromUsd(budgetLeftUsd, defaultCurrency),
                fontSize = 28.sp,
                lineHeight = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (isOverBudget) dangerAccent else MaterialTheme.colorScheme.onSurface
            )

            // Progress Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(
                        if (isOverBudget) {
                            dangerAccent.copy(alpha = 0.22f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        }
                    )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedProgress)
                        .height(10.dp)
                        .clip(CircleShape)
                        .background(if (isOverBudget) dangerAccent else okAccent)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(
                        id = R.string.budget_spent_of,
                        formatCurrencyFromUsd(thisMonthTotalUsd, defaultCurrency),
                        formatCurrencyFromUsd(monthlyBudgetUsd, defaultCurrency)
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isOverBudget) {
                        dangerAccent.copy(alpha = 0.9f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )

                Text(
                    text = if (isOverBudget) {
                        stringResource(
                            id = R.string.budget_over_by,
                            formatCurrencyFromUsd(abs(budgetLeftUsd), defaultCurrency)
                        )
                    } else {
                        "$percentUsed%"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isOverBudget) dangerAccent else okAccent
                )
            }
        }
    }
}

@Composable
fun DashboardCategoryFilter(
    categories: List<String>,
    expenses: List<Expense>,
    selectedCategory: String,
    onSelectCategory: (String) -> Unit
) {
    val scrollState = rememberScrollState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterPillChip(
            label = "${stringResource(id = R.string.filter_all)} · ${expenses.size}",
            selected = selectedCategory == "All",
            onClick = { onSelectCategory("All") }
        )
        categories.forEach { category ->
            val count = expenses.count { it.category == category }
            FilterPillChip(
                label = "$category · $count",
                selected = selectedCategory == category,
                onClick = { onSelectCategory(category) }
            )
        }
    }
}

@Composable
private fun FilterPillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bgColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
    val textColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
    val border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = bgColor,
        border = border
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = textColor,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
        )
    }
}

@Composable
fun MonthlyTotalCard(
    animatedTotal: Float,
    defaultCurrency: String,
    expenseCount: Int,
    selectedFilterLabel: String,
    usdOnlyTotal: Double,
    khrOnlyTotal: Double
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = NavyCard),
        border = BorderStroke(1.dp, NavyElevated.copy(alpha = 0.6f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(MintAccent)
                    )
                    Text(
                        text = stringResource(id = R.string.monthly_total_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = NavyElevated
                ) {
                    Text(
                        text = "$selectedFilterLabel · $expenseCount",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            val formattedPrimary = if (defaultCurrency == "USD") {
                String.format(Locale.US, "$%.2f", animatedTotal.toDouble())
            } else {
                NumberFormat.getNumberInstance(Locale.US).format(animatedTotal.roundToLong())
            }

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = formattedPrimary,
                    fontSize = 34.sp,
                    lineHeight = 38.sp,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = defaultCurrency,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White.copy(alpha = 0.9f),
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = NavyElevated
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Text(
                            text = "USD",
                            style = MaterialTheme.typography.labelSmall,
                            color = NavyMutedText
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = String.format(Locale.US, "$%.2f", usdOnlyTotal),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }

                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = NavyElevated
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Text(
                            text = "KHR",
                            style = MaterialTheme.typography.labelSmall,
                            color = NavyMutedText
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        val khrFormatted = NumberFormat.getNumberInstance(Locale.US).format(khrOnlyTotal.roundToLong())
                        Text(
                            text = "$khrFormatted ៛",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CategorySpending(
    expenses: List<Expense>,
    defaultCurrency: String
) {
    val categoryTotalsUsd = expenses
        .groupBy { it.category }
        .mapValues { entry ->
            entry.value.sumOf { exp ->
                if (exp.currency.equals("USD", ignoreCase = true)) {
                    exp.amount
                } else {
                    exp.amount / USD_TO_KHR_RATE.toDouble()
                }
            }
        }

    val maxAmount = categoryTotalsUsd.values.maxOrNull()?.takeIf { it > 0.0 } ?: 1.0

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(id = R.string.category_spending_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (categoryTotalsUsd.isEmpty()) {
                Text(
                    text = stringResource(id = R.string.empty_expenses_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                categoryTotalsUsd.forEach { (category, amountUsd) ->
                    val visual = categoryVisualFor(category)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(visual.contentColor)
                                )
                                Text(
                                    text = category,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = formatCurrencyFromUsd(amountUsd, defaultCurrency),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth((amountUsd / maxAmount).toFloat().coerceIn(0f, 1f))
                                    .height(7.dp)
                                    .clip(CircleShape)
                                    .background(visual.contentColor)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ExpenseRow(
    expense: Expense,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val displayName = if (!expense.remark.isNullOrBlank()) expense.remark else expense.category
    val visual = categoryVisualFor(expense.category)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(visual.containerColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = visual.icon,
                    contentDescription = null,
                    tint = visual.contentColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = if (!expense.remark.isNullOrBlank()) {
                        "${expense.category} • ${expense.date.format(DateTimeFormatter.ISO_LOCAL_DATE)}"
                    } else {
                        expense.date.format(DateTimeFormatter.ISO_LOCAL_DATE)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            val amountDisplay = if (expense.currency == "KHR") {
                "${NumberFormat.getNumberInstance(Locale.US).format(expense.amount.roundToLong())} ៛"
            } else {
                String.format(Locale.US, "$%.2f", expense.amount)
            }

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = amountDisplay,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = stringResource(id = R.string.action_delete),
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
