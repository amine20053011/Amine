package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppSettings
import com.example.data.Prediction
import com.example.data.PredictionInput
import com.example.data.PredictionStatus
import com.example.data.TipsRepository
import com.example.data.UiState
import com.example.data.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class TipsViewModel(
    private val currentUserId: String,
    private val repository: TipsRepository
) : ViewModel() {

    val isAdmin: Boolean = repository.isCurrentUserAdmin()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId)
            .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
            .catch { error -> emit(unwrapFirestoreError(error, "تعذر تحميل بيانات الحساب")) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val isVipEnabled: StateFlow<Boolean> = userProfileState
        .map { state ->
            isAdmin || (state is UiState.Success && state.data?.vipEnabled == true)
        }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = isAdmin
        )

    val publicPredictionsState: StateFlow<UiState<List<Prediction>>> =
        repository.observePublicPredictions()
            .map<List<Prediction>, UiState<List<Prediction>>> { UiState.Success(it) }
            .catch { error -> emit(unwrapFirestoreError(error, "تعذر تحميل توقعات اليوم")) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val vipPredictionsState: StateFlow<UiState<List<Prediction>>> =
        isVipEnabled
            .flatMapLatest { allowed ->
                if (!allowed) {
                    flowOf<UiState<List<Prediction>>>(UiState.Success(emptyList()))
                } else {
                    repository.observeVipPredictions()
                        .map<List<Prediction>, UiState<List<Prediction>>> { UiState.Success(it) }
                        .catch { error ->
                            emit(unwrapFirestoreError(error, "تعذر تحميل توقعات VIP"))
                        }
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val allUsersState: StateFlow<UiState<List<UserProfile>>> =
        if (!isAdmin) {
            MutableStateFlow<UiState<List<UserProfile>>>(UiState.Success(emptyList())).asStateFlow()
        } else {
            repository.observeAllUsers()
                .map<List<UserProfile>, UiState<List<UserProfile>>> { UiState.Success(it) }
                .catch { error -> emit(unwrapFirestoreError(error, "تعذر تحميل قائمة المتابعين")) }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5000L),
                    initialValue = UiState.Loading
                )
        }

    val settingsState: StateFlow<UiState<AppSettings?>> =
        repository.observeSettings()
            .map<AppSettings?, UiState<AppSettings?>> { UiState.Success(it) }
            .catch { error -> emit(unwrapFirestoreError(error, "تعذر تحميل إعدادات التطبيق")) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    init {
        viewModelScope.launch {
            repository.ensureUserProfile()
        }
    }

    fun submitPrediction(input: PredictionInput, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = if (input.existingId == null) {
                repository.publishPrediction(input)
            } else {
                repository.updatePrediction(
                    predictionId = input.existingId,
                    isVipCollection = input.category.isVipTier,
                    input = input
                )
            }
            _isBusy.value = false
            result
                .onSuccess {
                    val msg = if (input.existingId == null) "تم نشر التوقع بنجاح ✓" else "تم تحديث التوقع بنجاح ✓"
                    _events.tryEmit(msg)
                    onSuccess()
                }
                .onFailure { e ->
                    _events.tryEmit(e.message ?: "تعذر حفظ التوقع")
                }
        }
    }

    fun updateStatus(prediction: Prediction, newStatus: PredictionStatus) {
        viewModelScope.launch {
            val result = repository.updatePredictionStatus(
                predictionId = prediction.id,
                isVipCollection = prediction.isVipCollection,
                newStatus = newStatus
            )
            result
                .onSuccess {
                    _events.tryEmit("تم تحديث الحالة إلى: ${newStatus.labelAr}")
                }
                .onFailure { e ->
                    _events.tryEmit(e.message ?: "تعذر تحديث الحالة")
                }
        }
    }

    fun deletePrediction(prediction: Prediction) {
        viewModelScope.launch {
            val result = repository.deletePrediction(
                predictionId = prediction.id,
                isVipCollection = prediction.isVipCollection
            )
            result
                .onSuccess { _events.tryEmit("تم حذف التوقع") }
                .onFailure { e -> _events.tryEmit(e.message ?: "تعذر حذف التوقع") }
        }
    }

    fun toggleUserVip(user: UserProfile, enabled: Boolean) {
        viewModelScope.launch {
            val result = repository.setUserVip(user.userId, enabled)
            result
                .onSuccess {
                    val label = if (enabled) "تم تفعيل VIP لـ ${user.displayName}" else "تم إيقاف VIP لـ ${user.displayName}"
                    _events.tryEmit(label)
                }
                .onFailure { e ->
                    _events.tryEmit(e.message ?: "تعذر تحديث حالة VIP")
                }
        }
    }

    fun saveSettings(
        contactUrl: String,
        contactLabel: String,
        vipMessage: String,
        dailyBannerText: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.saveSettings(
                contactUrl = contactUrl,
                contactLabel = contactLabel,
                vipMessage = vipMessage,
                dailyBannerText = dailyBannerText
            )
            _isBusy.value = false
            result
                .onSuccess { _events.tryEmit("تم حفظ الإعدادات بنجاح ✓") }
                .onFailure { e -> _events.tryEmit(e.message ?: "تعذر حفظ الإعدادات") }
        }
    }

    fun emitMessage(message: String) {
        _events.tryEmit(message)
    }

    private fun unwrapFirestoreError(error: Throwable, fallback: String): UiState.Error {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        return UiState.Error(root.message?.takeIf { it.isNotBlank() } ?: fallback)
    }
}
