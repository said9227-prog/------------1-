package com.example.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.ActiveIngredientEntity
import com.example.data.local.AlertLevel
import com.example.data.local.CurrencyEntity
import com.example.data.local.DosageFormEntity
import com.example.data.local.ExpiryAlertSettingsEntity
import com.example.data.local.ExpiryBucket
import com.example.data.local.ExpiryEvaluator
import com.example.data.local.IngredientSuggestion
import com.example.data.local.MeasurementUnitEntity
import com.example.data.local.NotificationHistoryEntity
import com.example.data.local.ProductFormDraft
import com.example.data.local.ProductListItem
import com.example.data.local.SupplierEntity
import com.example.data.local.SupplierWithCount
import com.example.data.repository.NahbalRepository
import com.example.data.repository.RepoResult
import com.example.media.AudioPlayerController
import com.example.media.AudioPlayerState
import com.example.media.MediaOpResult
import com.example.media.VoiceRecorderHelper
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class UiFeedback(val messageAr: String, val isError: Boolean = false)

data class ExpirySummaryCounts(
    val totalWithExpiry: Int = 0,
    val approachingCount: Int = 0,
    val urgentCount: Int = 0,
    val expiredCount: Int = 0,
    val validCount: Int = 0
)

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class NahbalViewModel(
    private val repository: NahbalRepository,
    private val voiceRecorder: VoiceRecorderHelper
) : ViewModel() {

    val audioPlayer = AudioPlayerController(viewModelScope)
    val audioPlayerState: StateFlow<AudioPlayerState> = audioPlayer.state

    private val _feedback = MutableSharedFlow<UiFeedback>(extraBufferCapacity = 8)
    val feedback: SharedFlow<UiFeedback> = _feedback.asSharedFlow()

    // Reference lists
    val units: StateFlow<List<MeasurementUnitEntity>> = repository.observeUnits()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dosageForms: StateFlow<List<DosageFormEntity>> = repository.observeDosageForms()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currencies: StateFlow<List<CurrencyEntity>> = repository.observeCurrencies()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val suppliersWithCount: StateFlow<List<SupplierWithCount>> = repository.observeSuppliersWithCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allSuppliers: StateFlow<List<SupplierEntity>> = repository.observeAllSuppliers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val alertSettings: StateFlow<ExpiryAlertSettingsEntity> = repository.observeSettings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ExpiryAlertSettingsEntity())

    val unreadNotificationCount: StateFlow<Int> = repository.observeUnreadNotificationCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _ingredientCount = MutableStateFlow(0)
    val ingredientCount: StateFlow<Int> = _ingredientCount.asStateFlow()

    // Inventory filters (compact top search + supplier filter)
    private val _inventorySupplierFilter = MutableStateFlow<Long?>(null)
    val inventorySupplierFilter: StateFlow<Long?> = _inventorySupplierFilter.asStateFlow()

    private val _inventorySearchQuery = MutableStateFlow("")
    val inventorySearchQuery: StateFlow<String> = _inventorySearchQuery.asStateFlow()

    val inventoryProducts: StateFlow<List<ProductListItem>> = combine(
        _inventorySupplierFilter,
        _inventorySearchQuery.debounce(180)
    ) { supplierId, query -> supplierId to query }
        .flatMapLatest { (supplierId, query) ->
            repository.observeProducts(supplierId, query)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // All products for expiry monitor
    private val _allProducts = repository.observeProducts(null, "")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val expirySummary: StateFlow<ExpirySummaryCounts> = combine(_allProducts, alertSettings) { items, settings ->
        var approaching = 0
        var urgent = 0
        var expired = 0
        var valid = 0
        var total = 0
        items.forEach { item ->
            val eval = ExpiryEvaluator.evaluate(item.product.expiryDateEpochDay, settings)
            if (item.product.expiryDateEpochDay != null) total++
            when (eval.bucket) {
                ExpiryBucket.APPROACHING -> approaching++
                ExpiryBucket.URGENT -> urgent++
                ExpiryBucket.EXPIRED -> expired++
                ExpiryBucket.VALID -> valid++
                else -> {}
            }
        }
        ExpirySummaryCounts(total, approaching, urgent, expired, valid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ExpirySummaryCounts())

    // Expiry monitor screen filters
    private val _expiryBucketFilter = MutableStateFlow(ExpiryBucket.APPROACHING)
    val expiryBucketFilter: StateFlow<ExpiryBucket> = _expiryBucketFilter.asStateFlow()

    private val _expirySupplierFilter = MutableStateFlow<Long?>(null)
    val expirySupplierFilter: StateFlow<Long?> = _expirySupplierFilter.asStateFlow()

    val filteredExpiryProducts: StateFlow<List<Pair<ProductListItem, com.example.data.local.ExpiryEvaluation>>> =
        combine(_allProducts, alertSettings, _expiryBucketFilter, _expirySupplierFilter) { items, settings, bucket, supplierId ->
            items.asSequence()
                .filter { supplierId == null || it.product.supplierId == supplierId }
                .map { it to ExpiryEvaluator.evaluate(it.product.expiryDateEpochDay, settings) }
                .filter { (_, eval) ->
                    when (bucket) {
                        ExpiryBucket.ALL -> eval.bucket != ExpiryBucket.NO_EXPIRY
                        else -> eval.bucket == bucket
                    }
                }
                .sortedBy { it.second.daysRemaining ?: Long.MAX_VALUE }
                .toList()
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Notification Center filters
    private val _notifUnreadOnly = MutableStateFlow(false)
    val notifUnreadOnly: StateFlow<Boolean> = _notifUnreadOnly.asStateFlow()

    private val _notifSupplierFilter = MutableStateFlow<Long?>(null)
    val notifSupplierFilter: StateFlow<Long?> = _notifSupplierFilter.asStateFlow()

    private val _notifLevelFilter = MutableStateFlow<AlertLevel?>(null)
    val notifLevelFilter: StateFlow<AlertLevel?> = _notifLevelFilter.asStateFlow()

    val notificationHistory: StateFlow<List<NotificationHistoryEntity>> = combine(
        _notifUnreadOnly,
        _notifSupplierFilter,
        _notifLevelFilter
    ) { unread, supplierId, level -> Triple(unread, supplierId, level) }
        .flatMapLatest { (unread, supplierId, level) ->
            repository.observeNotificationHistory(unread, supplierId, level?.name)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Product Form state
    private val _formDraft = MutableStateFlow(ProductFormDraft())
    val formDraft: StateFlow<ProductFormDraft> = _formDraft.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _isProcessingMedia = MutableStateFlow(false)
    val isProcessingMedia: StateFlow<Boolean> = _isProcessingMedia.asStateFlow()

    private val _isRecordingAudio = MutableStateFlow(false)
    val isRecordingAudio: StateFlow<Boolean> = _isRecordingAudio.asStateFlow()

    private val _recordingSeconds = MutableStateFlow(0)
    val recordingSeconds: StateFlow<Int> = _recordingSeconds.asStateFlow()

    // Active ingredient real-time autocomplete
    private val _ingredientSearchQuery = MutableStateFlow("")
    val ingredientSuggestions: StateFlow<List<IngredientSuggestion>> = _ingredientSearchQuery
        .debounce(120)
        .mapLatest { q ->
            if (q.trim().isEmpty()) emptyList() else repository.searchIngredients(q, limit = 20)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            _ingredientCount.value = repository.countActiveIngredients()
        }
    }

    fun refreshIngredientCount() {
        viewModelScope.launch {
            _ingredientCount.value = repository.countActiveIngredients()
        }
    }

    // Inventory filter actions
    fun setInventorySupplierFilter(supplierId: Long?) {
        _inventorySupplierFilter.value = supplierId
    }

    fun setInventorySearchQuery(query: String) {
        _inventorySearchQuery.value = query
    }

    // Expiry filter actions
    fun setExpiryBucketFilter(bucket: ExpiryBucket) {
        _expiryBucketFilter.value = bucket
    }

    fun setExpirySupplierFilter(supplierId: Long?) {
        _expirySupplierFilter.value = supplierId
    }

    // Notification filter actions
    fun setNotifUnreadOnly(unreadOnly: Boolean) {
        _notifUnreadOnly.value = unreadOnly
    }

    fun setNotifSupplierFilter(supplierId: Long?) {
        _notifSupplierFilter.value = supplierId
    }

    fun setNotifLevelFilter(level: AlertLevel?) {
        _notifLevelFilter.value = level
    }

    // Product detail observation
    fun observeProductDetail(productId: Long) = repository.observeProductById(productId)
    fun observeProductIngredients(productId: Long) = repository.observeProductIngredients(productId)

    // Form initialization
    fun startNewProduct(preselectedSupplierId: Long? = null) {
        stopRecordingIfActive()
        _ingredientSearchQuery.value = ""
        _formDraft.value = ProductFormDraft(
            supplierId = preselectedSupplierId ?: _inventorySupplierFilter.value,
            currencyCode = "YER",
            strengthUnit = "mg"
        )
    }

    fun loadProductForEdit(productId: Long) {
        stopRecordingIfActive()
        _ingredientSearchQuery.value = ""
        viewModelScope.launch {
            val loaded = repository.loadDraftForEdit(productId)
            if (loaded != null) {
                _formDraft.value = loaded
            } else {
                emitFeedback("تعذر العثور على بيانات الصنف.", isError = true)
            }
        }
    }

    fun updateDraft(transform: (ProductFormDraft) -> ProductFormDraft) {
        _formDraft.update(transform)
    }

    fun onIngredientSearchChanged(query: String) {
        _ingredientSearchQuery.value = query
    }

    fun clearIngredientSuggestions() {
        _ingredientSearchQuery.value = ""
    }

    fun selectIngredientSuggestion(suggestion: IngredientSuggestion) {
        _formDraft.update {
            it.copy(
                ingredientAr = suggestion.nameAr,
                ingredientEn = suggestion.nameEn,
                selectedIngredientIds = listOf(suggestion.id),
                isCompoundIngredient = suggestion.isCompound,
                compoundComponents = suggestion.componentsText
            )
        }
        _ingredientSearchQuery.value = ""
    }

    fun addCustomIngredient(
        nameAr: String,
        nameEn: String,
        isCompound: Boolean,
        components: String
    ) {
        viewModelScope.launch {
            when (val res = repository.addCustomIngredient(nameAr, nameEn, isCompound, components)) {
                is RepoResult.Success -> {
                    val entity = res.data
                    _formDraft.update {
                        it.copy(
                            ingredientAr = entity.nameAr,
                            ingredientEn = entity.nameEn,
                            selectedIngredientIds = listOf(entity.id),
                            isCompoundIngredient = entity.isCompound,
                            compoundComponents = entity.componentsText
                        )
                    }
                    _ingredientSearchQuery.value = ""
                    _ingredientCount.value = repository.countActiveIngredients()
                    emitFeedback("تمت إضافة المادة العلمية بنجاح.")
                }
                is RepoResult.Error -> emitFeedback(res.messageAr, isError = true)
            }
        }
    }

    fun addCustomUnit(symbol: String, nameAr: String, nameEn: String) {
        viewModelScope.launch {
            when (val res = repository.addCustomUnit(symbol, nameAr, nameEn)) {
                is RepoResult.Success -> {
                    _formDraft.update { it.copy(strengthUnit = res.data.symbol) }
                    emitFeedback("تمت إضافة وحدة القياس.")
                }
                is RepoResult.Error -> emitFeedback(res.messageAr, isError = true)
            }
        }
    }

    fun addCustomDosageForm(nameAr: String, nameEn: String) {
        viewModelScope.launch {
            when (val res = repository.addCustomDosageForm(nameAr, nameEn)) {
                is RepoResult.Success -> {
                    _formDraft.update {
                        it.copy(
                            dosageFormId = res.data.id,
                            dosageFormAr = res.data.nameAr,
                            dosageFormEn = res.data.nameEn
                        )
                    }
                    emitFeedback("تمت إضافة الشكل العلاجي.")
                }
                is RepoResult.Error -> emitFeedback(res.messageAr, isError = true)
            }
        }
    }

    // Media operations
    fun createTempCameraUri(): Pair<Uri, File> = repository.mediaStorage.createTempCameraUri()

    fun attachImageFromUri(uri: Uri, tempFileToClean: File? = null) {
        viewModelScope.launch {
            _isProcessingMedia.value = true
            when (val res = repository.mediaStorage.saveCompressedImageFromUri(uri)) {
                is MediaOpResult.Success -> {
                    _formDraft.update {
                        it.copy(
                            imagePath = res.data.imagePath,
                            thumbnailPath = res.data.thumbnailPath
                        )
                    }
                    emitFeedback("تم تجهيز صورة الصنف وحفظها داخليًا.")
                }
                is MediaOpResult.Error -> emitFeedback(res.messageAr, isError = true)
            }
            tempFileToClean?.delete()
            _isProcessingMedia.value = false
        }
    }

    fun removeDraftImage() {
        _formDraft.update { it.copy(imagePath = null, thumbnailPath = null) }
    }

    fun attachAudioFromUri(uri: Uri) {
        viewModelScope.launch {
            _isProcessingMedia.value = true
            val maxMb = alertSettings.value.maxAudioSizeMb
            when (val res = repository.mediaStorage.copyAudioFromUri(uri, maxMb)) {
                is MediaOpResult.Success -> {
                    audioPlayer.stop()
                    _formDraft.update {
                        it.copy(
                            audioPath = res.data.audioPath,
                            audioFileName = res.data.fileName,
                            audioMimeType = res.data.mimeType,
                            audioSizeBytes = res.data.sizeBytes,
                            audioDurationMs = res.data.durationMs
                        )
                    }
                    emitFeedback("تم إرفاق الملف الصوتي بنجاح.")
                }
                is MediaOpResult.Error -> emitFeedback(res.messageAr, isError = true)
            }
            _isProcessingMedia.value = false
        }
    }

    fun startAudioRecording() {
        audioPlayer.stop()
        val file = repository.mediaStorage.createNewRecordingFile()
        when (val res = voiceRecorder.startRecording(file)) {
            is MediaOpResult.Success -> {
                _isRecordingAudio.value = true
                _recordingSeconds.value = 0
                viewModelScope.launch {
                    while (_isRecordingAudio.value) {
                        kotlinx.coroutines.delay(1000)
                        if (_isRecordingAudio.value) {
                            _recordingSeconds.value += 1
                        }
                    }
                }
            }
            is MediaOpResult.Error -> emitFeedback(res.messageAr, isError = true)
        }
    }

    fun stopAudioRecordingAndSave() {
        if (!_isRecordingAudio.value) return
        _isRecordingAudio.value = false
        viewModelScope.launch {
            when (val res = voiceRecorder.stopRecording()) {
                is MediaOpResult.Success -> {
                    val info = repository.mediaStorage.inspectSavedAudioFile(
                        res.data,
                        displayName = "تسجيل صوتي (${_recordingSeconds.value} ث)"
                    )
                    _formDraft.update {
                        it.copy(
                            audioPath = info.audioPath,
                            audioFileName = info.fileName,
                            audioMimeType = info.mimeType,
                            audioSizeBytes = info.sizeBytes,
                            audioDurationMs = info.durationMs
                        )
                    }
                    emitFeedback("تم حفظ التسجيل الصوتي بنجاح.")
                }
                is MediaOpResult.Error -> emitFeedback(res.messageAr, isError = true)
            }
        }
    }

    private fun stopRecordingIfActive() {
        if (_isRecordingAudio.value) {
            _isRecordingAudio.value = false
            voiceRecorder.stopAndDiscard()
        }
    }

    fun removeDraftAudio() {
        audioPlayer.stop()
        _formDraft.update {
            it.copy(
                audioPath = null,
                audioFileName = null,
                audioMimeType = null,
                audioSizeBytes = null,
                audioDurationMs = null
            )
        }
    }

    // Save / Delete Product
    fun saveCurrentProduct(onSaved: (Long) -> Unit) {
        if (_isSaving.value) return
        stopRecordingIfActive()
        viewModelScope.launch {
            _isSaving.value = true
            when (val res = repository.saveProduct(_formDraft.value)) {
                is RepoResult.Success -> {
                    emitFeedback("تم حفظ الصنف بنجاح.")
                    onSaved(res.data)
                }
                is RepoResult.Error -> emitFeedback(res.messageAr, isError = true)
            }
            _isSaving.value = false
        }
    }

    fun deleteProduct(productId: Long, onDeleted: () -> Unit) {
        viewModelScope.launch {
            audioPlayer.stop()
            when (val res = repository.deleteProduct(productId)) {
                is RepoResult.Success -> {
                    emitFeedback("تم حذف الصنف وإلغاء تنبيهاته.")
                    onDeleted()
                }
                is RepoResult.Error -> emitFeedback(res.messageAr, isError = true)
            }
        }
    }

    // Suppliers CRUD
    fun saveSupplier(
        id: Long = 0L,
        name: String,
        phone: String = "",
        email: String = "",
        address: String = "",
        notes: String = "",
        selectInForm: Boolean = false,
        onSuccess: ((Long) -> Unit)? = null
    ) {
        viewModelScope.launch {
            when (val res = repository.saveSupplier(id, name, phone, email, address, notes)) {
                is RepoResult.Success -> {
                    if (selectInForm) {
                        _formDraft.update { it.copy(supplierId = res.data) }
                    }
                    emitFeedback(if (id == 0L) "تمت إضافة المورد بنجاح." else "تم تحديث بيانات المورد.")
                    onSuccess?.invoke(res.data)
                }
                is RepoResult.Error -> emitFeedback(res.messageAr, isError = true)
            }
        }
    }

    fun deleteSupplier(supplierId: Long, onRequireTransfer: (Int) -> Unit) {
        viewModelScope.launch {
            val linkedCount = repository.countProductsForSupplier(supplierId)
            if (linkedCount > 0) {
                onRequireTransfer(linkedCount)
                return@launch
            }
            when (val res = repository.deleteSupplier(supplierId)) {
                is RepoResult.Success -> emitFeedback("تم حذف المورد بنجاح.")
                is RepoResult.Error -> emitFeedback(res.messageAr, isError = true)
            }
        }
    }

    fun transferAndDeleteSupplier(fromSupplierId: Long, toSupplierId: Long, onDone: () -> Unit) {
        viewModelScope.launch {
            when (val res = repository.transferProductsAndDeleteSupplier(fromSupplierId, toSupplierId)) {
                is RepoResult.Success -> {
                    if (_inventorySupplierFilter.value == fromSupplierId) {
                        _inventorySupplierFilter.value = null
                    }
                    emitFeedback("تم نقل الأصناف وحذف المورد بنجاح.")
                    onDone()
                }
                is RepoResult.Error -> emitFeedback(res.messageAr, isError = true)
            }
        }
    }

    // Settings & Alerts
    fun updateSettings(settings: ExpiryAlertSettingsEntity) {
        viewModelScope.launch {
            repository.updateSettings(settings)
            emitFeedback("تم حفظ إعدادات مراقبة الصلاحية وإعادة جدولة التنبيهات.")
        }
    }

    fun runManualExpiryCheck() {
        viewModelScope.launch {
            val count = repository.runManualExpiryCheck()
            val msg = if (count > 0) {
                "اكتمل الفحص وتم تسجيل $count تنبيه جديد."
            } else {
                "اكتمل الفحص — لا توجد تنبيهات جديدة حاليًا."
            }
            emitFeedback(msg)
        }
    }

    fun markNotificationRead(id: Long) {
        viewModelScope.launch { repository.markNotificationRead(id) }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch {
            repository.markAllNotificationsRead()
            emitFeedback("تم تحديد جميع التنبيهات كمقروءة.")
        }
    }

    fun deleteNotification(id: Long) {
        viewModelScope.launch { repository.deleteNotification(id) }
    }

    fun clearReadNotifications() {
        viewModelScope.launch {
            repository.clearReadNotifications()
            emitFeedback("تم حذف التنبيهات المقروءة.")
        }
    }

    private fun emitFeedback(messageAr: String, isError: Boolean = false) {
        _feedback.tryEmit(UiFeedback(messageAr, isError))
    }

    override fun onCleared() {
        super.onCleared()
        stopRecordingIfActive()
        audioPlayer.releasePlayer()
    }

    class Factory(
        private val repository: NahbalRepository,
        private val voiceRecorder: VoiceRecorderHelper
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return NahbalViewModel(repository, voiceRecorder) as T
        }
    }
}
