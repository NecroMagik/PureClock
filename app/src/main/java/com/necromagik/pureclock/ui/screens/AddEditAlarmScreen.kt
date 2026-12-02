package com.necromagik.pureclock.ui.screens

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.automirrored.filled.EventNote
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.necromagik.pureclock.data.SettingsManager
import com.necromagik.pureclock.ui.animation.bounceClick
import com.necromagik.pureclock.ui.components.AlarmCalendarView
import com.necromagik.pureclock.ui.components.PureSwitch
import com.necromagik.pureclock.ui.components.TwentyFourHourDial
import com.necromagik.pureclock.ui.theme.LocalPureClockConfig
import com.necromagik.pureclock.ui.theme.pure3DEffect
import com.necromagik.pureclock.ui.theme.pureAnimatedBorder
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle as JavaTextStyle
import java.util.Locale

private val RU_LOCALE = Locale.forLanguageTag("ru")

private fun getPluralDays(count: Int, isExcluded: Boolean = false): String {
    val mod10 = count % 10
    val mod100 = count % 100
    val word = when {
        mod100 in 11..19 -> "дат"
        mod10 == 1 -> "дата"
        mod10 in 2..4 -> "даты"
        else -> "дат"
    }
    return if (isExcluded) "$count искл. $word" else "$count $word"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditAlarmScreen(
    editingAlarmId: Long? = null,
    initialHour: Int = LocalTime.now().plusMinutes(1).hour,
    initialMinute: Int = LocalTime.now().plusMinutes(1).minute,
    initialLabel: String = "Будильник",
    initialRingtoneUri: String? = null,
    initialDaysOfWeek: Int = 0,
    initialExtraDates: Set<LocalDate> = emptySet(),
    initialExcludedDates: Set<LocalDate> = emptySet(),
    onSave: (
        hour: Int,
        minute: Int,
        selectedDays: Set<DayOfWeek>,
        extraDates: Set<LocalDate>,
        excludedDates: Set<LocalDate>,
        label: String,
        ringtoneUri: String?,
        isVibrate: Boolean
    ) -> Unit,
    onBack: () -> Unit
) {
    val themeConfig = LocalPureClockConfig.current
    val accentColor = themeConfig.accentColor
    val context = LocalContext.current
    val settingsManager = remember { SettingsManager.getInstance(context) }
    val alarmPickerStyle by settingsManager.alarmPickerStyleFlow.collectAsState()

    val cardShape = remember(themeConfig.cardCornerRadius) {
        RoundedCornerShape(themeConfig.cardCornerRadius)
    }

    var selectedHour by remember { mutableIntStateOf(initialHour) }
    var selectedMinute by remember { mutableIntStateOf(initialMinute) }

    var daysMask by remember { mutableIntStateOf(initialDaysOfWeek) }
    var extraDates by remember { mutableStateOf(initialExtraDates) }
    var excludedDates by remember { mutableStateOf(initialExcludedDates) }

    val isTodaySelectable by remember(selectedHour, selectedMinute) {
        derivedStateOf {
            val nowPlusOne = LocalTime.now().plusMinutes(1)
            val selectedTime = LocalTime.of(selectedHour, selectedMinute)
            !selectedTime.isBefore(nowPlusOne)
        }
    }

    LaunchedEffect(isTodaySelectable) {
        if (!isTodaySelectable) {
            val today = LocalDate.now()
            if (extraDates.contains(today)) {
                extraDates = extraDates - today
            }
        }
    }

    var showCalendarModal by remember { mutableStateOf(false) }

    var label by remember { mutableStateOf(initialLabel) }
    var isVibrate by remember { mutableStateOf(true) }
    var ringtoneUriString by remember { mutableStateOf(initialRingtoneUri) }
    var ringtoneTitle by remember { mutableStateOf("По умолчанию") }
    var showLabelDialog by remember { mutableStateOf(false) }
    var isDatesListExpanded by remember { mutableStateOf(false) }
    val sortedUpcomingExtra by remember(extraDates, selectedHour, selectedMinute) {
        derivedStateOf {
            val now = LocalDateTime.now()
            val alarmTime = LocalTime.of(selectedHour, selectedMinute)
            extraDates
                .filter { LocalDateTime.of(it, alarmTime).isAfter(now) }
                .sorted()
        }
    }

    val sortedActiveExcluded by remember(excludedDates) {
        derivedStateOf {
            val today = LocalDate.now()
            excludedDates.filter { !it.isBefore(today) }.sorted()
        }
    }

    val repeatSubtitle by remember(sortedUpcomingExtra, sortedActiveExcluded, daysMask) {
        derivedStateOf {
            val today = LocalDate.now()

            fun formatToken(d: LocalDate, isFirst: Boolean): String {
                val diff = java.time.temporal.ChronoUnit.DAYS.between(today, d)
                return when {
                    diff == 0L -> if (isFirst) "Сегодня" else "сегодня"
                    diff == 1L -> if (isFirst) "Завтра" else "завтра"
                    diff in 2L..7L -> d.dayOfWeek.getDisplayName(JavaTextStyle.SHORT, RU_LOCALE).trimEnd('.').replaceFirstChar { it.uppercase() }
                    else -> d.format(DateTimeFormatter.ofPattern("d MMM", RU_LOCALE)).trimEnd('.')
                }
            }

            fun formatNearest(dates: List<LocalDate>, isFirst: Boolean): String {
                val first = formatToken(dates.first(), isFirst)
                return if (dates.size > 1) "$first (+${dates.size - 1})" else first
            }

            val baseDays = when (daysMask) {
                127 -> "Каждый день"
                31 -> "Будни"
                96 -> "Выходные"
                0 -> null
                else -> DayOfWeek.entries
                    .filter { (daysMask and (1 shl (it.value - 1))) != 0 }
                    .joinToString(", ") {
                        it.getDisplayName(JavaTextStyle.SHORT, RU_LOCALE).trimEnd('.').replaceFirstChar { c -> c.uppercase() }
                    }
            }

            when {
                baseDays != null && sortedUpcomingExtra.isNotEmpty() && sortedActiveExcluded.isNotEmpty() ->
                    "$baseDays (+${formatNearest(sortedUpcomingExtra, false)}, ${sortedActiveExcluded.size} искл.)"
                baseDays != null && sortedUpcomingExtra.isNotEmpty() ->
                    "$baseDays, +${formatNearest(sortedUpcomingExtra, false)}"
                baseDays != null ->
                    if (sortedActiveExcluded.isNotEmpty()) "$baseDays (${sortedActiveExcluded.size} искл.)" else baseDays
                sortedUpcomingExtra.isNotEmpty() ->
                    formatNearest(sortedUpcomingExtra, true)
                else -> "Однократный"
            }
        }
    }

    val ringtonePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            ringtoneUriString = uri?.toString()
            ringtoneTitle = uri?.let { RingtoneManager.getRingtone(context, it)?.getTitle(context) } ?: "Без звука"
        }
    }

    BackHandler(enabled = showCalendarModal || showLabelDialog) {
        if (showCalendarModal) {
            showCalendarModal = false
        } else if (showLabelDialog) {
            showLabelDialog = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (editingAlarmId == null) "Новый будильник" else "Настройка будильника",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.bounceClick()) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            val daysSet = mutableSetOf<DayOfWeek>()
                            val daysList = listOf(
                                DayOfWeek.MONDAY to 1,
                                DayOfWeek.TUESDAY to 2,
                                DayOfWeek.WEDNESDAY to 4,
                                DayOfWeek.THURSDAY to 8,
                                DayOfWeek.FRIDAY to 16,
                                DayOfWeek.SATURDAY to 32,
                                DayOfWeek.SUNDAY to 64
                            )
                            daysList.forEach { (day, bit) ->
                                if ((daysMask and bit) != 0) daysSet.add(day)
                            }

                            onSave(
                                selectedHour,
                                selectedMinute,
                                daysSet,
                                extraDates,
                                excludedDates,
                                label,
                                ringtoneUriString,
                                isVibrate
                            )
                        },
                        modifier = Modifier.bounceClick()
                    ) {
                        Icon(Icons.Default.Check, contentDescription = "Сохранить", tint = accentColor)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            TwentyFourHourDial(
                selectedHour = selectedHour,
                selectedMinute = selectedMinute,
                pickerStyle = alarmPickerStyle,
                onHourSelected = { selectedHour = it },
                onMinuteSelected = { selectedMinute = it }
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Блок Повторов и Календаря
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .pure3DEffect(
                        shape = cardShape,
                        accentColor = accentColor,
                        depthDp = themeConfig.depthIntensityDp,
                        is3dEnabled = themeConfig.is3dEnabled,
                        isGlowEnabled = themeConfig.isGlowEnabled,
                        surfaceColor = MaterialTheme.colorScheme.surface
                    )
                    .border(
                        width = 1.2.dp,
                        color = if (daysMask != 0 || extraDates.isNotEmpty()) accentColor.copy(alpha = 0.6f) else Color.Gray.copy(alpha = 0.15f),
                        shape = cardShape
                    )
                    .padding(18.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showCalendarModal = true },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Повтор",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = repeatSubtitle,
                                fontSize = 12.sp,
                                color = if (extraDates.isNotEmpty() || excludedDates.isNotEmpty() || daysMask != 0) {
                                    accentColor
                                } else {
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(accentColor.copy(alpha = 0.15f))
                                .clickable { showCalendarModal = true }
                                .bounceClick(),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = "Календарь дат",
                                tint = accentColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Дни недели
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val days = listOf(
                            DayOfWeek.MONDAY to 1,
                            DayOfWeek.TUESDAY to 2,
                            DayOfWeek.WEDNESDAY to 4,
                            DayOfWeek.THURSDAY to 8,
                            DayOfWeek.FRIDAY to 16,
                            DayOfWeek.SATURDAY to 32,
                            DayOfWeek.SUNDAY to 64
                        )

                        days.forEach { (dayOfWeek, bit) ->
                            val isSelected = (daysMask and bit) != 0

                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .bounceClick()
                                    .clip(CircleShape)
                                    .background(if (isSelected) accentColor else MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable {
                                        excludedDates = excludedDates.filterTo(mutableSetOf()) { it.dayOfWeek != dayOfWeek }
                                        extraDates = extraDates.filterTo(mutableSetOf()) { it.dayOfWeek != dayOfWeek }

                                        daysMask = if (isSelected) {
                                            daysMask and bit.inv()
                                        } else {
                                            daysMask or bit
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = dayOfWeek.getDisplayName(JavaTextStyle.SHORT, RU_LOCALE)
                                        .take(2)
                                        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(RU_LOCALE) else it.toString() },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color.Black else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Отдельный блок просмотра всех выбранных и исключённых дат
            AnimatedVisibility(
                visible = sortedUpcomingExtra.isNotEmpty() || sortedActiveExcluded.isNotEmpty(),
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column {
                    Spacer(modifier = Modifier.height(16.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pure3DEffect(
                                shape = cardShape,
                                accentColor = accentColor,
                                depthDp = themeConfig.depthIntensityDp,
                                is3dEnabled = themeConfig.is3dEnabled,
                                isGlowEnabled = themeConfig.isGlowEnabled,
                                surfaceColor = MaterialTheme.colorScheme.surface
                            )
                            .padding(18.dp)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { isDatesListExpanded = !isDatesListExpanded }
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(accentColor.copy(alpha = 0.15f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.EventNote, contentDescription = null, tint = accentColor)
                                    }
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column {
                                        Text(
                                            text = "Выбранные даты",
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 15.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        val summaryParts = buildList {
                                            if (sortedUpcomingExtra.isNotEmpty()) add("Добавлено: ${sortedUpcomingExtra.size}")
                                            if (sortedActiveExcluded.isNotEmpty()) add("Исключено: ${sortedActiveExcluded.size}")
                                        }
                                        Text(
                                            text = summaryParts.joinToString(" • "),
                                            color = Color.Gray,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = if (isDatesListExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = if (isDatesListExpanded) "Свернуть" else "Развернуть",
                                    tint = Color.Gray
                                )
                            }

                            AnimatedVisibility(
                                visible = isDatesListExpanded,
                                enter = fadeIn() + expandVertically(),
                                exit = fadeOut() + shrinkVertically()
                            ) {
                                val chipFormatter = remember { DateTimeFormatter.ofPattern("d MMM, EEE", RU_LOCALE) }

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    if (sortedUpcomingExtra.isNotEmpty()) {
                                        Text(
                                            text = "Грядущие срабатывания",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = accentColor
                                        )
                                        LazyRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            items(sortedUpcomingExtra, key = { "extra_$it" }) { date ->
                                                InputChip(
                                                    selected = true,
                                                    onClick = { extraDates = extraDates - date },
                                                    label = {
                                                        Text(
                                                            text = date.format(chipFormatter).trimEnd('.'),
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.Medium
                                                        )
                                                    },
                                                    trailingIcon = {
                                                        Icon(
                                                            imageVector = Icons.Default.Close,
                                                            contentDescription = "Удалить дату",
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    },
                                                    colors = InputChipDefaults.inputChipColors(
                                                        selectedContainerColor = accentColor.copy(alpha = 0.16f),
                                                        selectedLabelColor = MaterialTheme.colorScheme.onSurface,
                                                        selectedTrailingIconColor = accentColor
                                                    ),
                                                    border = null,
                                                    shape = RoundedCornerShape(12.dp)
                                                )
                                            }
                                        }
                                    }

                                    if (sortedActiveExcluded.isNotEmpty()) {
                                        Text(
                                            text = "Исключённые дни",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                        LazyRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            items(sortedActiveExcluded, key = { "excl_$it" }) { date ->
                                                InputChip(
                                                    selected = true,
                                                    onClick = { excludedDates = excludedDates - date },
                                                    label = {
                                                        Text(
                                                            text = date.format(chipFormatter).trimEnd('.'),
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.Medium
                                                        )
                                                    },
                                                    trailingIcon = {
                                                        Icon(
                                                            imageVector = Icons.Default.Close,
                                                            contentDescription = "Убрать исключение",
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    },
                                                    colors = InputChipDefaults.inputChipColors(
                                                        selectedContainerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                                                        selectedLabelColor = MaterialTheme.colorScheme.onSurface,
                                                        selectedTrailingIconColor = MaterialTheme.colorScheme.error
                                                    ),
                                                    border = null,
                                                    shape = RoundedCornerShape(12.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Блок мелодии, названия и вибрации
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .pure3DEffect(
                        shape = cardShape,
                        accentColor = accentColor,
                        depthDp = themeConfig.depthIntensityDp,
                        is3dEnabled = themeConfig.is3dEnabled,
                        isGlowEnabled = themeConfig.isGlowEnabled,
                        surfaceColor = MaterialTheme.colorScheme.surface
                    )
                    .pureAnimatedBorder(
                        shape = cardShape,
                        accentColor = accentColor,
                        enabled = false
                    )
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    // Название
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showLabelDialog = true }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(accentColor.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Label, contentDescription = null, tint = accentColor)
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text("Название", fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface)
                                Text(if (label.isEmpty()) "Не задано" else label, color = Color.Gray, fontSize = 12.sp)
                            }
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color.Gray)
                    }

                    HorizontalDivider(color = Color.Gray.copy(alpha = 0.15f))

                    // Звук будильника
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Выберите мелодию")
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, ringtoneUriString?.let { Uri.parse(it) })
                                }
                                ringtonePickerLauncher.launch(intent)
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(accentColor.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.MusicNote, contentDescription = null, tint = accentColor)
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text("Звук будильника", fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface)
                                Text(ringtoneTitle, color = Color.Gray, fontSize = 12.sp)
                            }
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color.Gray)
                    }

                    HorizontalDivider(color = Color.Gray.copy(alpha = 0.15f))

                    // Вибрация
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(accentColor.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Vibration, contentDescription = null, tint = accentColor)
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text("Вибрация", fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface)
                                Text(if (isVibrate) "Включена" else "Выключена", color = Color.Gray, fontSize = 12.sp)
                            }
                        }
                        PureSwitch(
                            checked = isVibrate,
                            onCheckedChange = { isVibrate = it }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))
        }
    }

    // Модальное окно календаря со свайпами и пейджером
    if (showCalendarModal) {
        AlertDialog(
            onDismissRequest = { showCalendarModal = false },
            confirmButton = {
                Button(
                    onClick = { showCalendarModal = false },
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = Color.Black),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.bounceClick()
                ) {
                    Text("Готово", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                AlarmCalendarView(
                    selectedHour = selectedHour,
                    selectedMinute = selectedMinute,
                    daysMask = daysMask,
                    extraDates = extraDates,
                    excludedDates = excludedDates,
                    onDateToggled = { date ->
                        val today = LocalDate.now()
                        if (date == today && !isTodaySelectable) return@AlarmCalendarView

                        val dayBit = 1 shl (date.dayOfWeek.value - 1)
                        val isRecurringDay = (daysMask and dayBit) != 0

                        if (isRecurringDay) {
                            excludedDates = if (excludedDates.contains(date)) {
                                excludedDates - date
                            } else {
                                excludedDates + date
                            }
                        } else {
                            extraDates = if (extraDates.contains(date)) {
                                extraDates - date
                            } else {
                                extraDates + date
                            }
                        }
                    },
                    accentColor = accentColor
                )
            },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(28.dp)
        )
    }

    if (showLabelDialog) {
        var tempLabel by remember { mutableStateOf(label) }

        AlertDialog(
            onDismissRequest = { showLabelDialog = false },
            title = { Text("Название будильника", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = tempLabel,
                    onValueChange = { tempLabel = it },
                    singleLine = true,
                    label = { Text("Введите текст") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        label = tempLabel
                        showLabelDialog = false
                    },
                    modifier = Modifier.bounceClick(),
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = Color.Black)
                ) {
                    Text("ОК", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showLabelDialog = false },
                    modifier = Modifier.bounceClick()
                ) {
                    Text("Отмена", color = Color.Gray)
                }
            },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(24.dp)
        )
    }
}