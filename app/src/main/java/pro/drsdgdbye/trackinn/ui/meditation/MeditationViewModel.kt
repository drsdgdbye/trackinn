package pro.drsdgdbye.trackinn.ui.meditation

import android.app.Application
import android.media.MediaPlayer
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import pro.drsdgdbye.trackinn.domain.meditation.usecase.CalculateMeditationHistoryUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import pro.drsdgdbye.trackinn.R
import pro.drsdgdbye.trackinn.di.appContainer
import pro.drsdgdbye.trackinn.domain.meditation.model.DashboardStats
import pro.drsdgdbye.trackinn.domain.meditation.model.MeditationStats
import pro.drsdgdbye.trackinn.domain.meditation.model.SavedTimer
import pro.drsdgdbye.trackinn.domain.meditation.usecase.CreateTimerUseCase
import pro.drsdgdbye.trackinn.domain.meditation.usecase.DeleteTimerUseCase
import pro.drsdgdbye.trackinn.domain.meditation.usecase.GetTimerUseCase
import pro.drsdgdbye.trackinn.domain.meditation.usecase.ObserveSessionsUseCase
import pro.drsdgdbye.trackinn.domain.meditation.usecase.ObserveTimersUseCase
import pro.drsdgdbye.trackinn.domain.meditation.usecase.RecordSessionUseCase
import pro.drsdgdbye.trackinn.domain.meditation.usecase.ReorderTimersUseCase
import pro.drsdgdbye.trackinn.domain.meditation.usecase.UpdateTimerUseCase
import pro.drsdgdbye.trackinn.domain.stats.StatsPeriod

enum class TimerState { IDLE, PREP, RUNNING, PAUSED, COMPLETED }

data class TimerUiState(
    val state: TimerState = TimerState.IDLE,
    val remainingSeconds: Int = 0,
    val totalSeconds: Int = 0,
    val prepRemaining: Int = 0,
    val currentCheckpointIndex: Int = -1,
    val timer: SavedTimer? = null
)

class MeditationViewModel(
    private val application: Application,
    observeTimers: ObserveTimersUseCase,
    private val getTimer: GetTimerUseCase,
    private val createTimerUseCase: CreateTimerUseCase,
    private val updateTimerUseCase: UpdateTimerUseCase,
    private val deleteTimerUseCase: DeleteTimerUseCase,
    observeSessions: ObserveSessionsUseCase,
    calculateHistory: CalculateMeditationHistoryUseCase,
    private val recordSession: RecordSessionUseCase,
    private val reorderTimers: ReorderTimersUseCase
) : ViewModel() {

    val timers = MutableStateFlow<List<SavedTimer>>(emptyList())
    private val sessions = observeSessions()
    private val _uiState = MutableStateFlow(TimerUiState())
    val uiState: StateFlow<TimerUiState> = _uiState.asStateFlow()

    private val selectedPeriod = MutableStateFlow(StatsPeriod.MONTH)
    private val filter = MutableStateFlow<Pair<Long?, Long?>>(null to null)
    val dateFilter = filter.asStateFlow()
    val dashboardStats = sessions.map { MeditationStats.computeDashboardStats(it, LocalDate.now(), ZoneId.systemDefault()) }
        .flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardStats())
    val history = combine(sessions, selectedPeriod, filter) { all, period, (start, end) ->
        calculateHistory(all, period, start, end)
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private var timerJob: Job? = null
    private var player: MediaPlayer? = null
    private var sessionStartTime: Long = 0L

    init {
        viewModelScope.launch {
            observeTimers().collect { timers.value = it }
        }
    }

    fun setPeriod(period: StatsPeriod) {
        selectedPeriod.value = period
    }

    fun setDateFilter(start: Long?, end: Long?) {
        filter.value = start to end
    }

    internal fun stopSound() {
        player?.release()
        player = null
    }

    internal fun playSound(soundName: String?) {
        stopSound()
        try {
            val audio = checkNotNull(MediaPlayer.create(application, MeditationSound.forKey(soundName).audio))
            player = audio
            audio.setOnCompletionListener { if (player === it) stopSound() }
            audio.setOnErrorListener { failed, what, extra ->
                Log.w("MeditationAudio", "Ошибка воспроизведения: $what/$extra")
                if (player === failed) stopSound()
                true
            }
            audio.start()
        } catch (e: RuntimeException) {
            stopSound()
            Log.w("MeditationAudio", "Не удалось запустить сигнал", e)
        }
    }

    fun startTimerById(id: Long) {
        viewModelScope.launch {
            val timer = getTimer(id)
            if (timer != null) {
                startTimer(timer)
            }
        }
    }

    fun startTimer(timer: SavedTimer) {
        stopSound()
        _uiState.value = TimerUiState(
            state = TimerState.PREP,
            prepRemaining = timer.prepSeconds,
            remainingSeconds = timer.totalSeconds,
            totalSeconds = timer.totalSeconds,
            timer = timer
        )
        sessionStartTime = System.currentTimeMillis()
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            if (timer.prepSeconds > 0) {
                for (i in timer.prepSeconds downTo 1) {
                    _uiState.value = _uiState.value.copy(prepRemaining = i)
                    delay(1000)
                }
            }
            playSound(timer.startSound)
            val totalSeconds = timer.totalSeconds
            val checkpoints = timer.checkpoints
            var checkpointIdx = 0
            _uiState.value = _uiState.value.copy(
                state = TimerState.RUNNING,
                remainingSeconds = totalSeconds,
                currentCheckpointIndex = -1
            )
            for (i in totalSeconds downTo 1) {
                if (_uiState.first { it.state != TimerState.PAUSED }.state != TimerState.RUNNING) return@launch
                _uiState.value = _uiState.value.copy(remainingSeconds = i)
                val elapsedMinutes = (totalSeconds - i) / 60
                if (checkpointIdx < checkpoints.size && elapsedMinutes >= checkpoints[checkpointIdx]) {
                    playSound(timer.checkpointSound)
                    _uiState.value = _uiState.value.copy(currentCheckpointIndex = checkpointIdx)
                    checkpointIdx++
                }
                delay(1000)
            }
            if (_uiState.first { it.state != TimerState.PAUSED }.state != TimerState.RUNNING) return@launch
            playSound(timer.endSound)
            _uiState.value = _uiState.value.copy(state = TimerState.COMPLETED, remainingSeconds = 0)
            saveSession(completed = true)
        }
    }

    fun pauseTimer() {
        _uiState.value = _uiState.value.copy(state = TimerState.PAUSED)
    }

    fun resumeTimer() {
        _uiState.value = _uiState.value.copy(state = TimerState.RUNNING)
    }

    fun stopTimer() {
        stopSound()
        timerJob?.cancel()
        saveSession(completed = false)
        _uiState.value = TimerUiState()
    }

    fun resetCompleted() {
        _uiState.value = TimerUiState()
    }

    fun createTimer(timer: SavedTimer) {
        viewModelScope.launch {
            createTimerUseCase(timer)
        }
    }

    fun updateTimer(timer: SavedTimer) {
        viewModelScope.launch {
            updateTimerUseCase(timer)
        }
    }

    fun deleteTimer(timer: SavedTimer) {
        viewModelScope.launch {
            deleteTimerUseCase(timer)
        }
    }

    fun updatePositions(timerList: List<SavedTimer>) {
        viewModelScope.launch {
            reorderTimers(timerList)
        }
    }

    private fun saveSession(completed: Boolean) {
        val state = _uiState.value
        val timer = state.timer ?: return
        val startedAt = sessionStartTime
        viewModelScope.launch {
            recordSession(timer, startedAt, state.remainingSeconds, completed)
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        stopSound()
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]
                    ?: error("MeditationViewModel requires an Application")
                val container = appContainer()
                MeditationViewModel(
                    app,
                    container.observeTimers,
                    container.getTimer,
                    container.createTimer,
                    container.updateTimer,
                    container.deleteTimer,
                    container.observeSessions,
                    container.calculateMeditationHistory,
                    container.recordSession,
                    container.reorderTimers
                )
            }
        }
    }
}
