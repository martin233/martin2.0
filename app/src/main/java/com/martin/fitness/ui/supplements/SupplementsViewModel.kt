package com.martin.fitness.ui.supplements

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.martin.fitness.data.local.SupplementItemEntity
import com.martin.fitness.data.repository.FitnessRepository
import com.martin.fitness.domain.SupplementAdherenceCalculator
import com.martin.fitness.domain.SupplementContextTag
import com.martin.fitness.domain.SupplementDailySummary
import com.martin.fitness.domain.SupplementDayAdherence
import com.martin.fitness.domain.SupplementDueStatus
import com.martin.fitness.domain.SupplementSchedule
import com.martin.fitness.domain.SupplementSlot
import com.martin.fitness.domain.TrainingCalculators
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class SupplementRowUi(
    val item: SupplementItemEntity,
    val isTaken: Boolean,
    val dueStatus: SupplementDueStatus,
    val isLowStock: Boolean
)

data class SupplementSlotGroupUi(
    val slot: SupplementSlot,
    val reminderConfig: SlotReminderConfig,
    val rows: List<SupplementRowUi>,
    val allRequiredTaken: Boolean,
    val requiredCount: Int,
    val takenRequiredCount: Int
)

data class SupplementsUiState(
    val selectedDayOffset: Int = 0, // 0 = Today, -1 = Yesterday
    val selectedDate: LocalDate = LocalDate.now(),
    val isSelectedDateTrainingDay: Boolean = true,
    val isDeloadWeek: Boolean = false,
    val dailySummary: SupplementDailySummary = SupplementDailySummary(
        takenRequiredCount = 0,
        totalRequiredCount = 0,
        hasUntakenDue = false,
        isComplete = false,
        lowStockItems = emptyList()
    ),
    val sevenDayStrip: List<SupplementDayAdherence> = emptyList(),
    val currentStreakDays: Int = 0,
    val slotGroups: List<SupplementSlotGroupUi> = emptyList(),
    val pausedItems: List<SupplementItemEntity> = emptyList(),
    val reminderSettings: SupplementReminderSettings = SupplementReminderSettings()
)

@HiltViewModel
class SupplementsViewModel @Inject constructor(
    private val repository: FitnessRepository,
    private val reminderPreferences: SupplementReminderPreferences,
    private val alarmScheduler: SupplementAlarmScheduler
) : ViewModel() {

    private val selectedDayOffsetFlow = MutableStateFlow(0)

    private val today: LocalDate
        get() = LocalDate.now()

    private val coreDataFlow = combine(
        repository.observeSupplements(),
        repository.observeSupplementLogs(
            startDateIso = LocalDate.now().minusDays(60).toString(),
            endDateIso = LocalDate.now().plusDays(1).toString()
        ),
        repository.observeActiveMesocycle(),
        repository.observeAllExercises()
    ) { items, logs, meso, exercises ->
        CoreSupplementBundle(items, logs, meso?.activeWeek ?: 1, exercises.filter { it.isActive }.map { it.dayOfWeek }.toSet())
    }

    val uiState: StateFlow<SupplementsUiState> = combine(
        coreDataFlow,
        reminderPreferences.settingsFlow,
        selectedDayOffsetFlow
    ) { core, reminderSettings, dayOffset ->
        val nowDate = today
        val selectedDate = nowDate.plusDays(dayOffset.toLong())
        val selectedDateIso = selectedDate.toString()
        val isDeload = TrainingCalculators.weekWaveSpec(core.activeWeek).isDeload
        val isTrainingDay = selectedDate.dayOfWeek.value in core.trainingDaysOfWeek

        val takenByDate: Map<String, Set<Long>> = core.logs
            .groupBy { it.dateIso }
            .mapValues { (_, list) -> list.map { it.supplementId }.toSet() }
        val takenSelected = takenByDate[selectedDateIso].orEmpty()

        val summary = SupplementAdherenceCalculator.computeDailySummary(
            items = core.items,
            takenIdsForDate = takenSelected,
            date = selectedDate,
            isTrainingDay = isTrainingDay,
            isDeloadWeek = isDeload
        )
        val strip = SupplementAdherenceCalculator.computeSevenDayStrip(
            items = core.items,
            takenIdsByDateIso = takenByDate,
            today = nowDate,
            trainingDaysOfWeek = core.trainingDaysOfWeek,
            isDeloadWeek = isDeload
        )
        val streak = SupplementAdherenceCalculator.computeCurrentStreak(
            items = core.items,
            takenIdsByDateIso = takenByDate,
            today = nowDate,
            trainingDaysOfWeek = core.trainingDaysOfWeek,
            isDeloadWeek = isDeload
        )

        val enabledItems = core.items.filter { it.isEnabled }
        val pausedItems = core.items.filter { !it.isEnabled }

        val slotGroups = SupplementSlot.entries.mapNotNull { slot ->
            val slotItems = enabledItems
                .filter { SupplementSlot.fromKey(it.slot) == slot }
                .sortedWith(compareBy<SupplementItemEntity>({ it.sortOrder }, { it.id }))
            if (slotItems.isEmpty()) return@mapNotNull null

            val rows = slotItems.map { item ->
                val due = SupplementAdherenceCalculator.dueStatusOnDate(
                    item = item,
                    date = selectedDate,
                    isTrainingDay = isTrainingDay,
                    isDeloadWeek = isDeload
                )
                SupplementRowUi(
                    item = item,
                    isTaken = item.id in takenSelected,
                    dueStatus = due,
                    isLowStock = SupplementAdherenceCalculator.isLowStock(item)
                )
            }
            val reqRows = rows.filter { it.dueStatus == SupplementDueStatus.REQUIRED }
            val takenReq = reqRows.count { it.isTaken }
            val allTaken = if (reqRows.isNotEmpty()) {
                takenReq >= reqRows.size
            } else {
                rows.all { it.isTaken }
            }

            SupplementSlotGroupUi(
                slot = slot,
                reminderConfig = reminderSettings.configFor(slot),
                rows = rows,
                allRequiredTaken = allTaken,
                requiredCount = reqRows.size,
                takenRequiredCount = takenReq
            )
        }

        SupplementsUiState(
            selectedDayOffset = dayOffset,
            selectedDate = selectedDate,
            isSelectedDateTrainingDay = isTrainingDay,
            isDeloadWeek = isDeload,
            dailySummary = summary,
            sevenDayStrip = strip,
            currentStreakDays = streak,
            slotGroups = slotGroups,
            pausedItems = pausedItems,
            reminderSettings = reminderSettings
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = SupplementsUiState()
    )

    fun selectDayOffset(offset: Int) {
        selectedDayOffsetFlow.value = offset.coerceIn(-1, 0)
    }

    fun toggleSupplementTaken(item: SupplementItemEntity) {
        val state = uiState.value
        val dateIso = state.selectedDate.toString()
        val slot = SupplementSlot.fromKey(item.slot)
        viewModelScope.launch {
            val nowTaken = repository.toggleSupplementTaken(dateIso = dateIso, supplementId = item.id)
            if (nowTaken && state.selectedDayOffset == 0) {
                val snapshot = repository.findSupplementSlotReminderSnapshot(slot = slot, date = state.selectedDate)
                if (snapshot.untakenDueItems.isEmpty()) {
                    alarmScheduler.cancelSlotNotificationAndFollowUp(slot)
                }
            }
        }
    }

    fun takeAllInSlot(group: SupplementSlotGroupUi) {
        val state = uiState.value
        val dateIso = state.selectedDate.toString()
        val dueUntaken = group.rows
            .filter { it.dueStatus == SupplementDueStatus.REQUIRED && !it.isTaken }
            .map { it.item.id }
        val fallbackUntaken = group.rows
            .filter { !it.isTaken }
            .map { it.item.id }
        val idsToMark = if (dueUntaken.isNotEmpty()) dueUntaken else fallbackUntaken
        if (idsToMark.isEmpty()) return

        viewModelScope.launch {
            repository.markSupplementsTaken(dateIso = dateIso, supplementIds = idsToMark)
            if (state.selectedDayOffset == 0) {
                alarmScheduler.cancelSlotNotificationAndFollowUp(group.slot)
            }
        }
    }

    fun saveSupplement(
        existing: SupplementItemEntity?,
        name: String,
        dosage: String,
        slot: SupplementSlot,
        schedule: SupplementSchedule,
        customDays: Set<Int>,
        contextTag: SupplementContextTag,
        pauseOnDeload: Boolean,
        notes: String,
        servingsRemaining: Int?,
        lowStockThreshold: Int,
        isEnabled: Boolean
    ) {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) return
        val currentState = uiState.value
        val wasSlotEmpty = currentState.slotGroups.none { it.slot == slot }

        viewModelScope.launch {
            val entity = (existing ?: SupplementItemEntity(
                name = trimmedName,
                dosage = dosage.trim(),
                slot = slot.key,
                schedule = schedule.key,
                sortOrder = (currentState.slotGroups.firstOrNull { it.slot == slot }?.rows?.size ?: 0) + 1
            )).copy(
                name = trimmedName,
                dosage = dosage.trim(),
                slot = slot.key,
                schedule = schedule.key,
                customDaysCsv = if (schedule == SupplementSchedule.CUSTOM_DAYS) {
                    SupplementAdherenceCalculator.formatCustomDaysCsv(customDays)
                } else {
                    ""
                },
                contextTag = contextTag.key,
                pauseOnDeload = pauseOnDeload,
                notes = notes.trim(),
                servingsRemaining = servingsRemaining?.coerceAtLeast(0),
                lowStockThreshold = lowStockThreshold.coerceIn(1, 90),
                isEnabled = isEnabled
            )
            repository.upsertSupplement(entity)

            // Safeguard #4: Auto-enable & schedule a slot's alarm when adding an enabled item
            // to a previously empty/disabled slot (e.g., EVENING or PRE_WORKOUT).
            if (existing == null && isEnabled && wasSlotEmpty) {
                val settings = reminderPreferences.settingsFlow.first()
                val slotCfg = settings.configFor(slot)
                if (!slotCfg.enabled) {
                    reminderPreferences.setSlotEnabled(slot, true)
                    alarmScheduler.scheduleSlotDaily(slot, slotCfg.hour, slotCfg.minute)
                }
            }
        }
    }

    fun deleteSupplement(supplementId: Long) {
        viewModelScope.launch {
            repository.deleteSupplement(supplementId)
        }
    }

    fun updateSlotReminder(
        slot: SupplementSlot,
        enabled: Boolean,
        hour: Int,
        minute: Int
    ) {
        viewModelScope.launch {
            reminderPreferences.updateSlotConfig(slot, enabled, hour, minute)
            if (enabled) {
                alarmScheduler.scheduleSlotDaily(slot, hour, minute)
            } else {
                alarmScheduler.cancelSlotDaily(slot)
                alarmScheduler.cancelSlotNotificationAndFollowUp(slot)
            }
        }
    }

    fun setFollowUpNudgeEnabled(enabled: Boolean) {
        viewModelScope.launch {
            reminderPreferences.setFollowUpNudgeEnabled(enabled)
        }
    }

    private data class CoreSupplementBundle(
        val items: List<SupplementItemEntity>,
        val logs: List<com.martin.fitness.data.local.SupplementLogEntity>,
        val activeWeek: Int,
        val trainingDaysOfWeek: Set<Int>
    )
}
