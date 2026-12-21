package com.lifequest.app.ui

import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lifequest.app.data.FinanceBudgetEntity
import com.lifequest.app.data.FinanceDao
import com.lifequest.app.data.FinanceDebtEntity
import com.lifequest.app.data.FinanceTransactionEntity
import com.lifequest.app.domain.FinanceVoiceParser
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val Ink = Color(0xFF1E2D32)
private val Muted = Color(0xFF5F6C66)
private val Canvas = Color(0xFFF4F3EE)
private val Paper = Color(0xFFFFFEFA)
private val Green = Color(0xFF236E55)
private val GreenPale = Color(0xFFE2F0E9)
private val Red = Color(0xFFA94E43)
private val RedPale = Color(0xFFF8E8E3)
private val Line = Color(0xFFE8E7DF)
private val categories = listOf("Продукты", "Кафе и еда", "Жильё", "Транспорт", "Связь", "Здоровье", "Одежда", "Долги", "Подписки", "Развлечения", "Другое")
private val incomeCategories = listOf("Зарплата", "Подработка", "Подарок", "Другой доход")
private val navItems = listOf("home" to "Главная", "history" to "Операции", "plan" to "План", "assistant" to "Помощник")

@Composable
fun FinanceTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Green, onPrimary = Color.White, secondary = Color(0xFFB98257),
            background = Canvas, onBackground = Ink, surface = Paper, onSurface = Ink,
            surfaceVariant = Color(0xFFECEDE6), onSurfaceVariant = Muted,
            error = Red, outline = Line
        ),
        typography = Typography(
            headlineLarge = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
            titleLarge = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            titleMedium = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            bodyMedium = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp)
        ),
        content = content
    )
}

@Composable
fun FinanceScreen(dao: FinanceDao) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val transactions by dao.observeTransactions().collectAsState(initial = emptyList())
    val month = LocalDate.now().toString().take(7)
    val budgets by dao.observeBudgets(month).collectAsState(initial = emptyList())
    val debts by dao.observeDebts().collectAsState(initial = emptyList())
    var tab by remember { mutableStateOf("home") }
    var showTransaction by remember { mutableStateOf(false) }
    var showBudget by remember { mutableStateOf(false) }
    var showDebt by remember { mutableStateOf(false) }
    var voiceDraft by remember { mutableStateOf<Triple<String, String, String>?>(null) }
    var voiceTitle by remember { mutableStateOf("") }
    var payingDebt by remember { mutableStateOf<FinanceDebtEntity?>(null) }
    var deletingDebt by remember { mutableStateOf<FinanceDebtEntity?>(null) }
    var toast by remember { mutableStateOf("") }

    val voiceLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val phrase = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!phrase.isNullOrBlank()) {
            val parsed = FinanceVoiceParser.parse(phrase)
            if (parsed != null) {
                voiceDraft = Triple(parsed.type, parsed.amount.toString(), parsed.category)
                voiceTitle = parsed.title
                showTransaction = true
                toast = "Проверьте распознанную запись перед сохранением"
            } else {
                toast = "Не удалось найти сумму. Попробуйте сказать: «Потратил 450 рублей на продукты»"
            }
        }
    }

    fun startVoice() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ru-RU")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Например: потратил 450 рублей на продукты")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }
        try { voiceLauncher.launch(intent) } catch (_: Exception) { toast = "На устройстве не найден сервис распознавания речи" }
    }

    val monthTransactions = transactions.filter { it.date.startsWith(month) }
    val monthIncome = monthTransactions.filter { it.type == "INCOME" }.sumOf { it.amount }
    val monthExpense = monthTransactions.filter { it.type == "EXPENSE" }.sumOf { it.amount }
    val monthResult = monthIncome - monthExpense
    val totalDebt = debts.sumOf { it.remainingAmount }
    LaunchedEffect(Unit) {
        val prefs = context.getSharedPreferences("finance_setup", android.content.Context.MODE_PRIVATE)
        if (!prefs.getBoolean("starter_debts_created", false)) {
            if (dao.debtCount() == 0) {
                dao.insertDebt(FinanceDebtEntity(creditor = "Коллекторы — проверить расчёт", kind = "МФО / коллекторы", initialAmount = 30000, remainingAmount = 30000, note = "Оценка по текущим данным"))
                dao.insertDebt(FinanceDebtEntity(creditor = "Другие кредиторы", kind = "Другое", initialAmount = 5000, remainingAmount = 5000))
                dao.insertDebt(FinanceDebtEntity(creditor = "Долги знакомым", kind = "Люди", initialAmount = 5000, remainingAmount = 5000))
            }
            prefs.edit().putBoolean("starter_debts_created", true).apply()
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(Canvas)) {
        val wide = maxWidth >= 760.dp
        Row(Modifier.fillMaxSize()) {
            if (wide) {
                Column(
                    Modifier.width(218.dp).fillMaxHeight().background(Paper).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Brand()
                    Spacer(Modifier.height(18.dp))
                    navItems.forEach { (id, label) -> NavButton(id, label, tab == id) { tab = id } }
                    Spacer(Modifier.weight(1f))
                    Text("Твои деньги. Твои решения.", color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
                    Text("ДАННЫЕ ХРАНЯТСЯ НА УСТРОЙСТВЕ", color = Muted, fontSize = 9.sp, letterSpacing = 1.sp)
                }
            }
            Column(Modifier.weight(1f).fillMaxHeight()) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = if (wide) 32.dp else 20.dp, vertical = 18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale("ru"))).replaceFirstChar { it.uppercase() }, color = Muted, fontSize = 12.sp)
                        Text(when (tab) { "history" -> "История операций"; "plan" -> "Твой финансовый план"; "assistant" -> "Финансовый помощник"; else -> "Деньги под контролем" }, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Ink)
                    }
                    if (!wide) Surface(shape = CircleShape, color = GreenPale) {
                        Text("₽", Modifier.padding(horizontal = 13.dp, vertical = 9.dp), color = Green, fontWeight = FontWeight.Bold)
                    }
                }
                when (tab) {
                    "history" -> HistoryPage(transactions, monthTransactions, onDelete = { scope.launch { dao.deleteTransaction(it) } }, onAdd = { showTransaction = true }, modifier = Modifier.weight(1f))
                    "plan" -> PlanPage(budgets, monthTransactions, debts, totalDebt, onAddBudget = { showBudget = true }, onAddDebt = { showDebt = true }, onPayDebt = { payingDebt = it }, onDeleteDebt = { deletingDebt = it }, modifier = Modifier.weight(1f))
                    "assistant" -> AssistantPage(monthIncome, monthExpense, monthResult, totalDebt, budgets, monthTransactions, modifier = Modifier.weight(1f))
                    else -> HomePage(
                        monthIncome, monthExpense, monthResult, totalDebt, transactions, budgets,
                        onAddExpense = { voiceDraft = Triple("EXPENSE", "", "Продукты"); voiceTitle = ""; showTransaction = true },
                        onAddIncome = { voiceDraft = Triple("INCOME", "", "Зарплата"); voiceTitle = ""; showTransaction = true },
                        onVoice = ::startVoice,
                        onHistory = { tab = "history" },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (!wide) {
                    NavigationBar(containerColor = Paper, tonalElevation = 0.dp) {
                        navItems.forEach { (id, label) ->
                            NavigationBarItem(
                                selected = tab == id,
                                onClick = { tab = id },
                                icon = { Text(when (id) { "home" -> "⌂"; "history" -> "↕"; "plan" -> "▤"; else -> "✦" }, fontSize = 20.sp) },
                                label = { Text(label, fontSize = 10.sp) },
                                colors = NavigationBarItemDefaults.colors(selectedIconColor = Green, selectedTextColor = Green, indicatorColor = GreenPale, unselectedIconColor = Muted, unselectedTextColor = Muted)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showTransaction) {
        TransactionDialog(
            initial = voiceDraft,
            initialTitle = voiceTitle,
            onDismiss = { showTransaction = false; voiceDraft = null; voiceTitle = "" },
            onSave = { type, category, title, amount ->
                scope.launch {
                    dao.insertTransaction(FinanceTransactionEntity(type = type, category = category, title = title, amount = amount, date = LocalDate.now().toString()))
                    showTransaction = false
                    voiceDraft = null
                    voiceTitle = ""
                    toast = "Запись добавлена"
                }
            }
        )
    }
    if (showBudget) BudgetDialog(
        onDismiss = { showBudget = false },
        onSave = { category, amount ->
            scope.launch {
                dao.saveBudget(FinanceBudgetEntity(category = category, month = month, limitAmount = amount))
                showBudget = false
                toast = "Лимит сохранён"
            }
        }
    )
    if (showDebt) DebtDialog(
        onDismiss = { showDebt = false },
        onSave = { creditor, kind, amount, rate, note ->
            scope.launch {
                dao.insertDebt(FinanceDebtEntity(creditor = creditor, kind = kind, initialAmount = amount, remainingAmount = amount, interestRate = rate, note = note))
                showDebt = false
                toast = "Долг добавлен"
            }
        }
    )
    deletingDebt?.let { debt ->
        AlertDialog(
            onDismissRequest = { deletingDebt = null },
            title = { Text("Удалить долг?") },
            text = { Text("Запись «${debt.creditor}» будет удалена из списка долгов. История уже записанных платежей останется.") },
            confirmButton = { Button(onClick = { scope.launch { dao.deleteDebt(debt.id); deletingDebt = null; toast = "Долг удалён" } }, colors = ButtonDefaults.buttonColors(containerColor = Red)) { Text("Удалить") } },
            dismissButton = { TextButton(onClick = { deletingDebt = null }) { Text("Отмена") } },
            containerColor = Paper
        )
    }
    payingDebt?.let { debt ->
        DebtPaymentDialog(debt, onDismiss = { payingDebt = null }) { amount ->
            scope.launch {
                val remaining = (debt.remainingAmount - amount).coerceAtLeast(0)
                dao.recordDebtPayment(debt.id, remaining, FinanceTransactionEntity(type = "EXPENSE", category = "Долги", title = "Платёж: ${debt.creditor}", amount = amount, date = LocalDate.now().toString()))
                payingDebt = null
                toast = "Платёж записан"
            }
        }
    }
    if (toast.isNotBlank()) {
        LaunchedEffect(toast) {
            Toast.makeText(context, toast, Toast.LENGTH_LONG).show()
            kotlinx.coroutines.delay(2400)
            toast = ""
        }
    }
}

@Composable
private fun Brand() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(shape = RoundedCornerShape(13.dp), color = Green) { Text("₽", Modifier.padding(horizontal = 13.dp, vertical = 9.dp), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 19.sp) }
        Column {
            Text("ПУЛЬС", fontSize = 15.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp, color = Ink)
            Text("ЛИЧНЫЕ ФИНАНСЫ", fontSize = 9.sp, letterSpacing = 1.sp, color = Muted)
        }
    }
}

@Composable
private fun NavButton(id: String, label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(onClick = onClick, color = if (selected) GreenPale else Color.Transparent, shape = RoundedCornerShape(13.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(when (id) { "home" -> "⌂"; "history" -> "↕"; "plan" -> "▤"; else -> "✦" }, color = if (selected) Green else Muted, fontSize = 18.sp)
            Text(label, color = if (selected) Green else Ink, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, fontSize = 13.sp)
        }
    }
}

@Composable
private fun HomePage(
    income: Long, expense: Long, result: Long, debt: Long,
    transactions: List<FinanceTransactionEntity>, budgets: List<FinanceBudgetEntity>,
    onAddExpense: () -> Unit, onAddIncome: () -> Unit, onVoice: () -> Unit, onHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Surface(color = Ink, shape = RoundedCornerShape(25.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(22.dp)) {
                Text("ИТОГ ТЕКУЩЕГО МЕСЯЦА", color = Color(0xFFB9C9C0), fontSize = 10.sp, letterSpacing = 1.5.sp)
                Text(money(result), color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
                Text(if (result >= 0) "Доходы пока превышают расходы" else "Расходы выше доходов — стоит проверить темп", color = Color(0xFFCED8D1), fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                Spacer(Modifier.height(18.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SummaryPill("Получено", income, GreenPale, Green, Modifier.weight(1f))
                    SummaryPill("Потрачено", expense, RedPale, Red, Modifier.weight(1f))
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            QuickAction("−", "Расход", RedPale, Red, onAddExpense, Modifier.weight(1f))
            QuickAction("+", "Доход", GreenPale, Green, onAddIncome, Modifier.weight(1f))
            QuickAction("🎙", "Голосом", Color(0xFFEAECE5), Ink, onVoice, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            MetricCard("Долги", money(debt), "Остаток к возврату", Modifier.weight(1f))
            MetricCard("Операции", transactions.size.toString(), "Всего записей", Modifier.weight(1f))
        }
        SectionHeader("Последние операции", "Все", onHistory)
        if (transactions.isEmpty()) EmptyCard("Здесь появятся твои доходы и расходы", "Добавь первую операцию — это займёт несколько секунд.")
        else transactions.take(5).forEach { TransactionRow(it) }
        if (budgets.isNotEmpty()) {
            SectionHeader("Лимиты на месяц")
            budgets.take(3).forEach { BudgetRow(it, transactions) }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun SummaryPill(label: String, amount: Long, background: Color, foreground: Color, modifier: Modifier = Modifier) {
    Surface(modifier, color = Color.White.copy(alpha = 0.10f), shape = RoundedCornerShape(15.dp)) {
        Column(Modifier.padding(12.dp)) {
            Text(label, color = Color(0xFFCBD5CF), fontSize = 11.sp)
            Text(money(amount), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = Modifier.padding(top = 3.dp))
        }
    }
}

@Composable
private fun QuickAction(symbol: String, label: String, bg: Color, fg: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(onClick = onClick, modifier = modifier.height(76.dp), color = Paper, shape = RoundedCornerShape(17.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Line)) {
        Column(Modifier.fillMaxSize().padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Surface(color = bg, shape = CircleShape) { Text(symbol, Modifier.padding(horizontal = 10.dp, vertical = 4.dp), color = fg, fontWeight = FontWeight.Bold, fontSize = 16.sp) }
            Text(label, color = Ink, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 5.dp))
        }
    }
}

@Composable
private fun MetricCard(title: String, value: String, caption: String, modifier: Modifier = Modifier) {
    Surface(modifier, color = Paper, shape = RoundedCornerShape(17.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Line)) {
        Column(Modifier.padding(15.dp)) {
            Text(title, color = Muted, fontSize = 11.sp)
            Text(value, color = Ink, fontWeight = FontWeight.Bold, fontSize = 20.sp, modifier = Modifier.padding(top = 7.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(caption, color = Muted, fontSize = 10.sp, modifier = Modifier.padding(top = 3.dp))
        }
    }
}

@Composable
private fun HistoryPage(
    all: List<FinanceTransactionEntity>, currentMonth: List<FinanceTransactionEntity>,
    onDelete: (Long) -> Unit, onAdd: () -> Unit, modifier: Modifier = Modifier
) {
    var filter by remember { mutableStateOf("ALL") }
    val list = all.filter { filter == "ALL" || it.type == filter }
    Column(modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Все записи сохраняются на устройстве", color = Muted, fontSize = 11.sp)
            Button(onClick = onAdd, colors = ButtonDefaults.buttonColors(containerColor = Green), contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)) { Text("＋ Добавить", fontSize = 12.sp) }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("ALL" to "Все", "INCOME" to "Доходы", "EXPENSE" to "Расходы").forEach { (id, label) ->
                FilterChip(selected = filter == id, onClick = { filter = id }, label = { Text(label) })
            }
        }
        if (list.isEmpty()) EmptyCard("Пока нет операций", "Добавляй траты и поступления вручную или голосом.")
        else LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
            items(list, key = { it.id }) { item ->
                TransactionRow(item, onDelete = { onDelete(item.id) })
            }
        }
    }
}

@Composable
private fun PlanPage(
    budgets: List<FinanceBudgetEntity>, transactions: List<FinanceTransactionEntity>,
    debts: List<FinanceDebtEntity>, totalDebt: Long, onAddBudget: () -> Unit, onAddDebt: () -> Unit,
    onPayDebt: (FinanceDebtEntity) -> Unit, onDeleteDebt: (FinanceDebtEntity) -> Unit, modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Surface(color = GreenPale, shape = RoundedCornerShape(20.dp)) {
            Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("ОБЩИЙ ОСТАТОК ДОЛГОВ", color = Green, fontSize = 10.sp, letterSpacing = 1.sp)
                    Text(money(totalDebt), color = Ink, fontSize = 25.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 5.dp))
                }
                Text("↘", color = Green, fontSize = 30.sp)
            }
        }
        SectionHeader("Бюджеты", "＋ Лимит", onAddBudget)
        if (budgets.isEmpty()) EmptyCard("Лимитов пока нет", "Добавь лимит на продукты, транспорт или другую категорию.")
        else budgets.forEach { BudgetRow(it, transactions) }
        SectionHeader("Мои долги", "＋ Добавить", onAddDebt)
        if (debts.isEmpty()) EmptyCard("Долги не добавлены", "Добавь кредиторов и остатки, чтобы видеть общую картину.")
        else debts.forEach { debt ->
            Surface(color = Paper, shape = RoundedCornerShape(17.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Line)) {
                Column(Modifier.fillMaxWidth().padding(15.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.weight(1f)) {
                            Text(debt.creditor, color = Ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(debt.kind + if (debt.interestRate > 0) " · ${debt.interestRate}% годовых" else "", color = Muted, fontSize = 10.sp)
                        }
                        Text(money(debt.remainingAmount), color = Red, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                    if (debt.note.isNotBlank()) Text(debt.note, color = Muted, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp))
                    Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { onDeleteDebt(debt) }) { Text("Удалить", color = Red, fontSize = 11.sp) }
                        TextButton(onClick = { onPayDebt(debt) }) { Text("Записать платёж", color = Green, fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun BudgetRow(budget: FinanceBudgetEntity, transactions: List<FinanceTransactionEntity>) {
    val spent = transactions.filter { it.type == "EXPENSE" && it.category == budget.category && it.date.startsWith(budget.month) }.sumOf { it.amount }
    val fraction = if (budget.limitAmount > 0) (spent.toFloat() / budget.limitAmount).coerceIn(0f, 1f) else 0f
    Surface(color = Paper, shape = RoundedCornerShape(16.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Line)) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(budget.category, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Text("${money(spent)} / ${money(budget.limitAmount)}", color = if (spent > budget.limitAmount) Red else Muted, fontSize = 11.sp)
            }
            LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(7.dp), color = if (spent > budget.limitAmount) Red else Green, trackColor = Line)
            Text(if (spent > budget.limitAmount) "Лимит превышен на ${money(spent - budget.limitAmount)}" else "Осталось ${money(budget.limitAmount - spent)}", color = if (spent > budget.limitAmount) Red else Muted, fontSize = 10.sp, modifier = Modifier.padding(top = 6.dp))
        }
    }
}

@Composable
private fun AssistantPage(
    income: Long, expense: Long, result: Long, debt: Long, budgets: List<FinanceBudgetEntity>,
    transactions: List<FinanceTransactionEntity>, modifier: Modifier = Modifier
) {
    var question by remember { mutableStateOf("") }
    var answer by remember(income, expense, result, debt, budgets.size, transactions.size) { mutableStateOf(makeInsight(income, expense, result, debt, budgets, transactions)) }
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Surface(color = Ink, shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.fillMaxWidth().padding(20.dp)) {
                Text("✦ УМНЫЙ ФИНАНСОВЫЙ ПОМОЩНИК", color = Color(0xFFA8D4BD), fontSize = 10.sp, letterSpacing = 1.sp)
                Text("Помогу увидеть, что происходит с деньгами.", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 21.sp, modifier = Modifier.padding(top = 10.dp))
                Text("Анализ работает прямо на устройстве. Твои операции никуда не отправляются.", color = Color(0xFFCAD4CE), fontSize = 12.sp, modifier = Modifier.padding(top = 7.dp), lineHeight = 18.sp)
            }
        }
        Surface(color = Paper, shape = RoundedCornerShape(18.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Line)) {
            Column(Modifier.fillMaxWidth().padding(17.dp)) {
                Text("МОЙ ВЫВОД", color = Green, fontSize = 10.sp, letterSpacing = 1.sp, fontWeight = FontWeight.Bold)
                Text(answer, color = Ink, fontSize = 14.sp, lineHeight = 22.sp, modifier = Modifier.padding(top = 9.dp))
            }
        }
        Text("Спроси о своих финансах", color = Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        OutlinedTextField(
            value = question, onValueChange = { question = it }, modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Например: сколько я потратил?") }, shape = RoundedCornerShape(14.dp), minLines = 2
        )
        Button(onClick = { if (question.isNotBlank()) { answer = answerQuestion(question, income, expense, result, debt, budgets, transactions); question = "" } }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Green)) { Text("Получить ответ") }
        Text("Помощник даёт расчётные подсказки, а не профессиональные финансовые или юридические рекомендации.", color = Muted, fontSize = 10.sp, lineHeight = 15.sp)
    }
}

private fun makeInsight(income: Long, expense: Long, result: Long, debt: Long, budgets: List<FinanceBudgetEntity>, transactions: List<FinanceTransactionEntity>): String {
    if (transactions.isEmpty()) return "Пока у меня мало данных. Добавь первые доходы и расходы — я начну показывать баланс, темп трат и превышения лимитов. Начни с аренды, продуктов и транспорта."
    val over = budgets.mapNotNull { b ->
        val spent = transactions.filter { it.type == "EXPENSE" && it.category == b.category && it.date.startsWith(b.month) }.sumOf { it.amount }
        if (spent > b.limitAmount) b.category to (spent - b.limitAmount) else null
    }
    return when {
        income > 0 && expense > income -> "В этом месяце расходы превышают доходы на ${money(expense - income)}. Пока не увеличивай выплаты по долгам: сначала проверь обязательные расходы и оставь деньги на жизнь."
        over.isNotEmpty() -> "Есть превышение лимита: ${over.joinToString { it.first + " +" + money(it.second) }}. Посмотри последние операции в этих категориях и реши, что можно сократить."
        income > 0 && expense.toDouble() / income > 0.8 -> "Уже потрачено ${(expense.toDouble() / income * 100).toInt()}% дохода месяца. Проверь оставшиеся обязательные платежи, прежде чем планировать покупки."
        debt > 0 -> "Сейчас учтено долгов на ${money(debt)}. Веди остаток каждого долга отдельно и записывай платежи — так будет видно реальное уменьшение задолженности."
        result >= 0 -> "Пока доходы выше расходов на ${money(result)}. Часть положительного остатка можно направить в небольшой резерв, не забывая о предстоящих обязательных платежах."
        else -> "Продолжай записывать операции. Чем полнее данные, тем точнее будут подсказки."
    }
}

private fun answerQuestion(q: String, income: Long, expense: Long, result: Long, debt: Long, budgets: List<FinanceBudgetEntity>, transactions: List<FinanceTransactionEntity>): String {
    val s = q.lowercase()
    return when {
        listOf("долг", "долгов", "задолж").any { s.contains(it) } -> "В приложении учтено ${money(debt)} непогашенных долгов. Платежи уменьшают остаток долга и одновременно записываются как расход в истории."
        listOf("доход", "заработ", "получ").any { s.contains(it) } -> "Доход за текущий месяц: ${money(income)}. Расходы: ${money(expense)}. Разница: ${money(result)}."
        listOf("лимит", "бюджет").any { s.contains(it) } -> if (budgets.isEmpty()) "Пока нет лимитов. Добавь их на вкладке «План», например для продуктов и транспорта." else makeInsight(income, expense, result, debt, budgets, transactions)
        listOf("сократ", "эконом", "лишн").any { s.contains(it) } -> {
            val biggest = transactions.filter { it.type == "EXPENSE" && it.date.startsWith(LocalDate.now().toString().take(7)) }.groupBy { it.category }.mapValues { e -> e.value.sumOf { it.amount } }.maxByOrNull { it.value }
            if (biggest == null) "Пока недостаточно расходов для анализа." else "Самая крупная категория расходов в этом месяце — ${biggest.key}: ${money(biggest.value)}. Начни с проверки этой категории, не урезая необходимые расходы."
        }
        listOf("потрат", "расход").any { s.contains(it) } -> "Расходы за текущий месяц: ${money(expense)}. Доходы: ${money(income)}. Итог: ${money(result)}."
        else -> makeInsight(income, expense, result, debt, budgets, transactions) + "\n\nЯ пока умею отвечать по операциям, доходам, расходам, лимитам и долгам."
    }
}

@Composable
private fun TransactionRow(item: FinanceTransactionEntity, onDelete: (() -> Unit)? = null) {
    val isIncome = item.type == "INCOME"
    Surface(color = Paper, shape = RoundedCornerShape(15.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Line)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(color = if (isIncome) GreenPale else RedPale, shape = RoundedCornerShape(12.dp)) {
                Text(if (isIncome) "+" else "−", Modifier.padding(horizontal = 12.dp, vertical = 8.dp), color = if (isIncome) Green else Red, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            }
            Column(Modifier.weight(1f).padding(start = 11.dp)) {
                Text(item.title.ifBlank { item.category }, color = Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${item.category} · ${formatDate(item.date)}", color = Muted, fontSize = 10.sp, modifier = Modifier.padding(top = 3.dp))
            }
            Text((if (isIncome) "+" else "−") + money(item.amount), color = if (isIncome) Green else Ink, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            if (onDelete != null) TextButton(onClick = onDelete, contentPadding = PaddingValues(start = 4.dp, end = 0.dp)) { Text("×", color = Muted, fontSize = 20.sp) }
        }
    }
}

@Composable
private fun SectionHeader(title: String, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(title, color = Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        if (action != null && onAction != null) TextButton(onClick = onAction, contentPadding = PaddingValues(0.dp)) { Text(action, color = Green, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
    }
}

@Composable
private fun EmptyCard(title: String, caption: String) {
    Surface(color = Paper, shape = RoundedCornerShape(16.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Line)) {
        Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("＋", color = Green, fontSize = 24.sp)
            Text(title, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
            Text(caption, color = Muted, fontSize = 11.sp, lineHeight = 17.sp, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

@Composable
private fun TransactionDialog(
    initial: Triple<String, String, String>?,
    initialTitle: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Long) -> Unit
) {
    var type by remember { mutableStateOf(initial?.first ?: "EXPENSE") }
    var amount by remember { mutableStateOf(initial?.second ?: "") }
    var category by remember { mutableStateOf(initial?.third ?: "Продукты") }
    var title by remember { mutableStateOf(initialTitle) }
    val options = if (type == "INCOME") incomeCategories else categories
    LaunchedEffect(type) { if (category !in options) category = options.first() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Новая операция", fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 540.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = type == "EXPENSE", onClick = { type = "EXPENSE" }, label = { Text("Расход") })
                    FilterChip(selected = type == "INCOME", onClick = { type = "INCOME" }, label = { Text("Доход") })
                }
                OutlinedTextField(value = amount, onValueChange = { amount = it.filter(Char::isDigit) }, label = { Text("Сумма, ₽") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = title, onValueChange = { title = it.take(80) }, label = { Text("За что? (необязательно)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Text("Категория", color = Muted, fontSize = 11.sp)
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    options.chunked(3).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            row.forEach { option -> FilterChip(selected = category == option, onClick = { category = option }, label = { Text(option, fontSize = 10.sp) }) }
                        }
                    }
                }
            }
        },
        confirmButton = { Button(onClick = { val n = amount.toLongOrNull() ?: 0L; if (n > 0) onSave(type, category, title.ifBlank { category }, n) }, enabled = (amount.toLongOrNull() ?: 0L) > 0, colors = ButtonDefaults.buttonColors(containerColor = Green)) { Text("Сохранить") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
        containerColor = Paper
    )
}

@Composable
private fun BudgetDialog(onDismiss: () -> Unit, onSave: (String, Long) -> Unit) {
    var category by remember { mutableStateOf(categories.first()) }
    var amount by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Лимит на месяц") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Категория", color = Muted, fontSize = 11.sp)
                Column {
                    categories.chunked(3).forEach { row -> Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { row.forEach { c -> FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c, fontSize = 10.sp) }) } } }
                }
                OutlinedTextField(value = amount, onValueChange = { amount = it.filter(Char::isDigit) }, label = { Text("Лимит, ₽") }, singleLine = true)
            }
        },
        confirmButton = { Button(onClick = { amount.toLongOrNull()?.takeIf { it > 0 }?.let { onSave(category, it) } }, enabled = (amount.toLongOrNull() ?: 0) > 0, colors = ButtonDefaults.buttonColors(containerColor = Green)) { Text("Сохранить") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
        containerColor = Paper
    )
}

@Composable
private fun DebtDialog(onDismiss: () -> Unit, onSave: (String, String, Long, Double, String) -> Unit) {
    var creditor by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf("МФО / коллекторы") }
    var amount by remember { mutableStateOf("") }
    var rate by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Добавить долг") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                OutlinedTextField(value = creditor, onValueChange = { creditor = it.take(60) }, label = { Text("Кому должен") }, singleLine = true)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(listOf("Банк", "МФО / коллекторы"), listOf("Люди", "Другое")).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) { row.forEach { k -> FilterChip(selected = kind == k, onClick = { kind = k }, label = { Text(k, fontSize = 9.sp) }) } }
                    }
                }
                OutlinedTextField(value = amount, onValueChange = { amount = it.filter(Char::isDigit) }, label = { Text("Остаток долга, ₽") }, singleLine = true)
                OutlinedTextField(value = rate, onValueChange = { rate = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' } }, label = { Text("Ставка % (если известна)") }, singleLine = true)
                OutlinedTextField(value = note, onValueChange = { note = it.take(120) }, label = { Text("Примечание (необязательно)") }, minLines = 2)
            }
        },
        confirmButton = { Button(onClick = { amount.toLongOrNull()?.takeIf { it > 0 }?.let { onSave(creditor.trim(), kind, it, rate.replace(",", ".").toDoubleOrNull() ?: 0.0, note.trim()) } }, enabled = creditor.isNotBlank() && (amount.toLongOrNull() ?: 0) > 0, colors = ButtonDefaults.buttonColors(containerColor = Green)) { Text("Добавить") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
        containerColor = Paper
    )
}

@Composable
private fun DebtPaymentDialog(debt: FinanceDebtEntity, onDismiss: () -> Unit, onPay: (Long) -> Unit) {
    var amount by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Платёж по долгу") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${debt.creditor}: осталось ${money(debt.remainingAmount)}", color = Muted, fontSize = 12.sp)
                OutlinedTextField(value = amount, onValueChange = { amount = it.filter(Char::isDigit) }, label = { Text("Сумма платежа, ₽") }, singleLine = true)
            }
        },
        confirmButton = { Button(onClick = { amount.toLongOrNull()?.takeIf { it > 0 && it <= debt.remainingAmount }?.let(onPay) }, enabled = (amount.toLongOrNull() ?: 0) in 1..debt.remainingAmount, colors = ButtonDefaults.buttonColors(containerColor = Green)) { Text("Записать") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
        containerColor = Paper
    )
}

private fun money(amount: Long): String = NumberFormat.getIntegerInstance(Locale("ru", "RU")).format(amount) + " ₽"
private fun formatDate(value: String): String = try { LocalDate.parse(value).format(DateTimeFormatter.ofPattern("d MMM", Locale("ru"))) } catch (_: Exception) { value }
