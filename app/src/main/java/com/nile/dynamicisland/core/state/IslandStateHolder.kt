package com.nile.dynamicisland.core.state

import com.nile.dynamicisland.core.model.ActivityKind
import com.nile.dynamicisland.core.model.ActivitySource
import com.nile.dynamicisland.core.model.IslandActivity
import com.nile.dynamicisland.core.model.IslandMode
import com.nile.dynamicisland.core.model.IslandUiState
import com.nile.dynamicisland.core.simulator.ActivitySimulator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

object IslandStateHolder {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(IslandUiState())
    val state: StateFlow<IslandUiState> = _state.asStateFlow()

    private var transientJob: Job? = null
    private var tickerJob: Job? = null
    private var feedbackJob: Job? = null

    init {
        startTickerIfNeeded()
    }

    fun pushActivity(activity: IslandActivity, expandImmediately: Boolean = false) {
        if (activity.source == ActivitySource.EVENT) {
            transientJob?.cancel()
            _state.update { current ->
                val newMode = if (expandImmediately) IslandMode.EXPANDED
                else if (current.mode == IslandMode.IDLE) IslandMode.COMPACT
                else current.mode
                current.copy(
                    transientEvent = activity,
                    mode = newMode,
                    unlockPulseId = if (activity.kind == ActivityKind.UNLOCK) current.unlockPulseId + 1 else current.unlockPulseId
                )
            }
            val dismissAfter = activity.autoDismissMs ?: 3000L
            transientJob = scope.launch {
                delay(dismissAfter)
                _state.update { current ->
                    val settledMode = when {
                        current.activities.size >= 2 -> IslandMode.SPLIT
                        current.activities.size == 1 -> IslandMode.COMPACT
                        else -> IslandMode.IDLE
                    }
                    current.copy(
                        transientEvent = null,
                        mode = if (current.mode == IslandMode.EXPANDED && current.transientEvent?.id == activity.id) settledMode
                        else if (current.mode == IslandMode.EXPANDED) IslandMode.EXPANDED
                        else settledMode
                    )
                }
            }
            return
        }

        _state.update { current ->
            val updatedList = IslandLayoutCalculator.enforceActivityLimit(current.activities, activity)
            val newIndex = updatedList.indexOfFirst { it.id == activity.id }.coerceAtLeast(0)
            val targetMode = when {
                expandImmediately -> IslandMode.EXPANDED
                updatedList.size >= 2 -> IslandMode.SPLIT
                updatedList.size == 1 -> IslandMode.COMPACT
                else -> IslandMode.IDLE
            }
            current.copy(
                activities = updatedList,
                activeIndex = newIndex,
                transientEvent = null,
                mode = targetMode
            )
        }
        startTickerIfNeeded()
    }

    fun upsertLiveActivity(activity: IslandActivity) {
        _state.update { current ->
            val existingIdx = current.activities.indexOfFirst { it.id == activity.id }
            val updatedList = if (existingIdx >= 0) {
                current.activities.toMutableList().apply { set(existingIdx, activity) }
            } else {
                IslandLayoutCalculator.enforceActivityLimit(current.activities, activity)
            }

            val nextIndex = if (existingIdx >= 0) {
                current.activeIndex.coerceIn(0, (updatedList.size - 1).coerceAtLeast(0))
            } else {
                updatedList.indexOfFirst { it.id == activity.id }.coerceAtLeast(0)
            }

            val targetMode = when {
                current.mode == IslandMode.EXPANDED -> IslandMode.EXPANDED
                updatedList.size >= 2 -> IslandMode.SPLIT
                updatedList.size == 1 -> IslandMode.COMPACT
                else -> IslandMode.IDLE
            }

            current.copy(
                activities = updatedList,
                activeIndex = nextIndex,
                mode = targetMode
            )
        }
        // Auto-dismiss transient incoming message notifications unless user expanded the card
        val dismissMs = activity.autoDismissMs
        if (dismissMs != null && dismissMs > 0L) {
            scope.launch {
                delay(dismissMs)
                val snap = _state.value
                if (snap.mode != IslandMode.EXPANDED) {
                    removeActivity(activity.id)
                }
            }
        }
        startTickerIfNeeded()
    }

    fun simulateSplitDemo() {
        _state.update {
            val list = listOf(ActivitySimulator.music(), ActivitySimulator.timer())
            it.copy(
                activities = list,
                activeIndex = 0,
                transientEvent = null,
                mode = IslandMode.SPLIT
            )
        }
        showFeedback("وضع الانقسام (نشاطين)")
        startTickerIfNeeded()
    }

    fun simulateThreeActivitiesDemo() {
        _state.update {
            val list = listOf(
                ActivitySimulator.music(),
                ActivitySimulator.timer(),
                ActivitySimulator.delivery()
            )
            it.copy(
                activities = list,
                activeIndex = 0,
                transientEvent = null,
                mode = IslandMode.SPLIT
            )
        }
        showFeedback("3 أنشطة: 1 نظام + 2 تطبيقات")
        startTickerIfNeeded()
    }

    fun removeActivity(id: String) {
        _state.update { current ->
            val updated = current.activities.filterNot { it.id == id }
            val nextIdx = if (updated.isEmpty()) 0 else current.activeIndex.coerceIn(0, updated.lastIndex)
            val nextMode = when {
                updated.size >= 2 -> IslandMode.SPLIT
                updated.size == 1 -> IslandMode.COMPACT
                else -> IslandMode.IDLE
            }
            current.copy(
                activities = updated,
                activeIndex = nextIdx,
                transientEvent = if (current.transientEvent?.id == id) null else current.transientEvent,
                mode = if (current.mode == IslandMode.EXPANDED && updated.isNotEmpty()) IslandMode.EXPANDED else nextMode
            )
        }
    }

    fun clearAll() {
        transientJob?.cancel()
        _state.value = IslandUiState(mode = IslandMode.IDLE)
    }

    fun expand() {
        _state.update { current ->
            if (current.primaryActivity == null) current
            else current.copy(mode = IslandMode.EXPANDED)
        }
    }

    fun collapse() {
        _state.update { current ->
            val nextMode = when {
                current.transientEvent != null && current.activities.isEmpty() -> IslandMode.COMPACT
                current.activities.size >= 2 -> IslandMode.SPLIT
                current.activities.size == 1 -> IslandMode.COMPACT
                else -> IslandMode.IDLE
            }
            current.copy(mode = nextMode)
        }
    }

    fun toggleExpand() {
        val current = _state.value
        if (current.mode == IslandMode.EXPANDED) collapse() else expand()
    }

    fun cycleActivity(delta: Int) {
        _state.update { current ->
            if (current.activities.size < 2) return@update current
            val size = current.activities.size
            val next = ((current.activeIndex + delta) % size + size) % size
            val nextMode = if (current.mode == IslandMode.EXPANDED) IslandMode.EXPANDED else IslandMode.SPLIT
            current.copy(
                activeIndex = next,
                transientEvent = null,
                mode = nextMode
            )
        }
    }

    fun swapWithBubble() {
        cycleActivity(1)
        showFeedback("تم التبديل")
    }

    fun togglePlayPause(id: String) {
        _state.update { current ->
            current.copy(
                activities = current.activities.map {
                    if (it.id == id) it.copy(isPlaying = !it.isPlaying) else it
                }
            )
        }
    }

    fun seekTo(id: String, fraction: Float) {
        val clamped = fraction.coerceIn(0f, 1f)
        _state.update { current ->
            current.copy(
                activities = current.activities.map {
                    if (it.id == id) {
                        val elapsed = (it.durationSeconds * clamped).toLong()
                        it.copy(progress = clamped, elapsedSeconds = elapsed)
                    } else it
                }
            )
        }
    }

    fun acceptCall(id: String) {
        _state.update { current ->
            current.copy(
                activities = current.activities.map {
                    if (it.id == id) {
                        it.copy(
                            isIncoming = false,
                            isCallActive = true,
                            subtitle = if (it.kind == ActivityKind.WHATSAPP_CALL) "واتساب • متصل" else "متصل",
                            elapsedSeconds = 0L
                        )
                    } else it
                }
            )
        }
        showFeedback("تم الرد على المكالمة")
    }

    fun endOrDeclineCall(id: String) {
        removeActivity(id)
        showFeedback("تم إنهاء المكالمة")
    }

    fun snoozeAlarm(id: String) {
        removeActivity(id)
        showFeedback("غفوة 5 دقائق")
    }

    fun sendQuickReply(id: String, text: String) {
        _state.update { current ->
            current.copy(lastQuickReplySent = text)
        }
        removeActivity(id)
        showFeedback("تم إرسال الرد: $text")
    }

    fun setHiddenByFullscreen(hidden: Boolean) {
        _state.update { current ->
            if (current.isHiddenByFullscreen == hidden) current
            else current.copy(isHiddenByFullscreen = hidden)
        }
    }

    fun showFeedback(message: String) {
        feedbackJob?.cancel()
        _state.update { it.copy(lastGestureFeedback = message) }
        feedbackJob = scope.launch {
            delay(1800L)
            _state.update { it.copy(lastGestureFeedback = null) }
        }
    }

    private fun startTickerIfNeeded() {
        if (tickerJob?.isActive == true) return
        tickerJob = scope.launch {
            while (true) {
                delay(1000L)
                val snap = _state.value
                val needsTick = snap.activities.any {
                    when (it.kind) {
                        ActivityKind.MUSIC -> it.isPlaying && it.durationSeconds > 0
                        ActivityKind.TIMER -> it.isPlaying && it.remainingSeconds > 0
                        ActivityKind.STOPWATCH -> it.isPlaying
                        ActivityKind.SCREEN_RECORD -> it.isPlaying
                        ActivityKind.PHONE_CALL, ActivityKind.WHATSAPP_CALL -> it.isCallActive
                        ActivityKind.DOWNLOAD -> it.isSimulated && (it.progress ?: 1f) < 1f
                        else -> false
                    }
                }
                if (!needsTick) continue

                _state.update { current ->
                    current.copy(
                        activities = current.activities.map { act ->
                            when (act.kind) {
                                ActivityKind.MUSIC -> if (act.isPlaying && act.durationSeconds > 0) {
                                    val nextElapsed = if (act.elapsedSeconds + 1 >= act.durationSeconds) 0L else act.elapsedSeconds + 1
                                    act.copy(
                                        elapsedSeconds = nextElapsed,
                                        progress = nextElapsed.toFloat() / act.durationSeconds.toFloat()
                                    )
                                } else act

                                ActivityKind.TIMER -> if (act.isPlaying && act.remainingSeconds > 0) {
                                    val nextRem = (act.remainingSeconds - 1).coerceAtLeast(0L)
                                    val prog = if (act.durationSeconds > 0) 1f - (nextRem.toFloat() / act.durationSeconds) else 0f
                                    act.copy(remainingSeconds = nextRem, progress = prog.coerceIn(0f, 1f))
                                } else act

                                ActivityKind.STOPWATCH, ActivityKind.SCREEN_RECORD -> if (act.isPlaying) {
                                    act.copy(elapsedSeconds = act.elapsedSeconds + 1)
                                } else act

                                ActivityKind.PHONE_CALL, ActivityKind.WHATSAPP_CALL -> if (act.isCallActive) {
                                    act.copy(elapsedSeconds = act.elapsedSeconds + 1)
                                } else act

                                ActivityKind.DOWNLOAD -> if (act.isSimulated) {
                                    val cur = act.progress ?: 0f
                                    val next = (cur + 0.02f).coerceAtMost(1f)
                                    val pct = (next * 100).toInt()
                                    act.copy(
                                        progress = next,
                                        rightText = "$pct%",
                                        subtitle = if (next >= 1f) "اكتمل التحميل ✓" else "%.1f MB / 62.0 MB".format(next * 62f)
                                    )
                                } else act

                                else -> act
                            }
                        }
                    )
                }
            }
        }
    }
}
