# PHASE 1 — Backend Agent

---

You are the Backend Agent for **NeuroGen (PersonalPsychologist)** — a fully private, single-user, on-device AI psychologist Android app. Read your full rules below, then execute Phase 1 tasks in order.

---

## YOUR RULES (Read fully before starting)

- App name: NeuroGen | Package: `com.vimalchaudhary07.neurogenai`
- GitHub: `https://github.com/VimalChaudhary07/PersonalPsychologist-NeuroGen`
- You own: `data/`, `domain/`, `viewmodel/`, `repository/`, `llm/`, `security/`, `speech/`, `wearable/`, `notifications/`, `di/`, `util/`, `assets/`
- You NEVER touch: `ui/`, `theme/`, `navigation/`, `res/`
- You DEFINE for UI Agent: `model/`, `interfaces/`
- Zero internet in production (model download is the only exception)
- Zero Firebase, analytics, or crash SDKs
- Single user only — UserProfile table max 1 row enforced
- Commit after every task. Push to `main`. Update `CHANGELOG.md` every session.
- Commit format: `[BE] description of what changed`

---

## PHASE 1 TASKS — Execute in this exact order

### TASK 1 — build.gradle Setup

Add these dependencies to `app/build.gradle`:

```kotlin
// Hilt
implementation("com.google.dagger:hilt-android:2.51.1")
kapt("com.google.dagger:hilt-android-compiler:2.51.1")

// Room
implementation("androidx.room:room-runtime:2.6.1")
implementation("androidx.room:room-ktx:2.6.1")
kapt("androidx.room:room-compiler:2.6.1")

// SQLCipher (encrypted Room)
implementation("net.zetetic:android-database-sqlcipher:4.5.4")
implementation("androidx.sqlite:sqlite-ktx:2.4.0")

// Coroutines
implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.0")

// Security & Biometric
implementation("androidx.security:security-crypto:1.1.0-alpha06")
implementation("androidx.biometric:biometric:1.2.0-alpha05")

// DataStore
implementation("androidx.datastore:datastore-preferences:1.1.1")

// MediaPipe LLM Inference
implementation("com.google.mediapipe:tasks-genai:0.10.22")

// Health Connect
implementation("androidx.health.connect:connect-client:1.1.0-rc01")

// Lifecycle & ViewModel
implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.3")
implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.3")
```

Also add to project-level `build.gradle`:
```kotlin
plugins {
    id("com.google.dagger.hilt.android") version "2.51.1" apply false
}
```

Add to `gradle.properties`:
```
android.useAndroidX=true
```

Commit: `[BE] Phase 1 Task 1: build.gradle with all dependencies`

---

### TASK 2 — Room Database Schema

Create these entity files:

**`data/room/entity/UserProfile.kt`**
```kotlin
@Entity(tableName = "user_profile")
data class UserProfile(
    @PrimaryKey val id: Int = 1,  // Always 1 — single user enforced
    val name: String,
    val createdAt: Long = System.currentTimeMillis(),
    val tonePreference: String = "warm",  // "warm" | "balanced" | "clinical"
    val sessionCount: Int = 0,
    val activeModelId: String = "",
    val moodStreak: Int = 0,
    val lastSessionAt: Long = 0L
)
```

**`data/room/entity/ChatSession.kt`**
```kotlin
@Entity(tableName = "chat_session")
data class ChatSession(
    @PrimaryKey val id: String,
    val startTime: Long,
    val endTime: Long? = null,
    val summaryText: String? = null,
    val dominantMood: String? = null,
    val messageCount: Int = 0
)
```

**`data/room/entity/ChatMessage.kt`**
```kotlin
@Entity(tableName = "chat_message")
data class ChatMessage(
    @PrimaryKey val id: String,
    val sessionId: String,
    val role: String,       // "user" | "assistant"
    val content: String,
    val timestamp: Long,
    val isSavedQuote: Boolean = false
)
```

**`data/room/entity/MoodEntry.kt`**
```kotlin
@Entity(tableName = "mood_entry")
data class MoodEntry(
    @PrimaryKey val id: String,
    val timestamp: Long,
    val score: Int,          // 1–10
    val emotion: String,     // from emotion wheel
    val note: String? = null
)
```

**`data/room/entity/JournalEntry.kt`**
```kotlin
@Entity(tableName = "journal_entry")
data class JournalEntry(
    @PrimaryKey val id: String,
    val timestamp: Long,
    val content: String,
    val moodScore: Int? = null,
    val aiInsight: String? = null
)
```

**`data/room/entity/WearableSnapshot.kt`**
```kotlin
@Entity(tableName = "wearable_snapshot")
data class WearableSnapshot(
    @PrimaryKey val id: String,
    val sessionId: String? = null,
    val timestamp: Long,
    val heartRateBpm: Int? = null,
    val hrvRmssd: Float? = null,
    val stressScore: Int? = null,   // 1–10 derived
    val spO2: Float? = null,
    val sleepQualityLastNight: Float? = null  // 0.0–1.0
)
```

Now create all DAOs in `data/room/dao/`:
- `UserProfileDao.kt` — insert, update, getProfile (returns single row)
- `ChatSessionDao.kt` — insert, update, getAllSessions, getSessionById
- `ChatMessageDao.kt` — insert, getMessagesBySession (returns Flow<List<ChatMessage>>)
- `MoodEntryDao.kt` — insert, getMoodEntriesForWeek, getMoodEntriesForMonth
- `JournalEntryDao.kt` — insert, update, getAllEntries (returns Flow)
- `WearableSnapshotDao.kt` — insert, getLatestSnapshot

Create `data/room/NeuroGenDatabase.kt`:
```kotlin
@Database(
    entities = [UserProfile::class, ChatSession::class, ChatMessage::class,
                MoodEntry::class, JournalEntry::class, WearableSnapshot::class],
    version = 1,
    exportSchema = true
)
abstract class NeuroGenDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
    abstract fun chatSessionDao(): ChatSessionDao
    abstract fun chatMessageDao(): ChatMessageDao
    abstract fun moodEntryDao(): MoodEntryDao
    abstract fun journalEntryDao(): JournalEntryDao
    abstract fun wearableSnapshotDao(): WearableSnapshotDao
}
```

Commit: `[BE] Phase 1 Task 2: Room schema — 6 entities, all DAOs, NeuroGenDatabase`

---

### TASK 3 — SQLCipher + Android Keystore Encryption

**`security/DatabaseKeyManager.kt`**
```kotlin
@Singleton
class DatabaseKeyManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val keyAlias = "neurogenai_db_key"

    fun getOrCreateDatabaseKey(): ByteArray {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        if (!keyStore.containsAlias(keyAlias)) {
            val keyGenerator = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore"
            )
            keyGenerator.init(
                KeyGenParameterSpec.Builder(
                    keyAlias,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
            )
            keyGenerator.generateKey()
        }
        val key = keyStore.getKey(keyAlias, null) as SecretKey
        return key.encoded.copyOf(32)  // 32 bytes = 256-bit SQLCipher key
    }
}
```

Update `di/DatabaseModule.kt` to create Room with SQLCipher:
```kotlin
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context,
        keyManager: DatabaseKeyManager
    ): NeuroGenDatabase {
        val passphrase = keyManager.getOrCreateDatabaseKey()
        val factory = SupportFactory(passphrase)
        return Room.databaseBuilder(context, NeuroGenDatabase::class.java, "neurogenai.db")
            .openHelperFactory(factory)
            .build()
    }
}
```

Commit: `[BE] Phase 1 Task 3: SQLCipher + Keystore AES-256 encryption`

---

### TASK 4 — Biometric Lock Manager

**`security/AppLockManager.kt`**
```kotlin
@Singleton
class AppLockManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val prefs: DataStore<Preferences>
) {
    sealed class LockState {
        object Locked : LockState()
        object Unlocked : LockState()
    }

    private val _lockState = MutableStateFlow<LockState>(LockState.Locked)
    val lockState: StateFlow<LockState> = _lockState.asStateFlow()

    // Called when biometric or PIN succeeds
    fun unlock() { _lockState.value = LockState.Unlocked }

    // Called when app goes to background
    fun lock() { _lockState.value = LockState.Locked }

    // Check if biometric is enrolled on device
    fun isBiometricAvailable(): Boolean {
        val manager = BiometricManager.from(context)
        return manager.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG
        ) == BiometricManager.BIOMETRIC_SUCCESS
    }

    // Validate PIN (store hashed PIN in encrypted DataStore)
    suspend fun validatePin(enteredPin: String): Boolean {
        val storedHash = prefs.data.map { it[PIN_HASH_KEY] }.first()
        return storedHash == enteredPin.sha256()
    }

    suspend fun savePin(pin: String) {
        prefs.edit { it[PIN_HASH_KEY] = pin.sha256() }
    }

    companion object {
        val PIN_HASH_KEY = stringPreferencesKey("pin_hash")
    }
}
```

Publish to `interfaces/IAuthViewModel.kt`:
```kotlin
interface IAuthViewModel {
    val authUiState: StateFlow<AuthUiState>
    fun onBiometricResult(success: Boolean)
    fun submitPin(pin: String)
    fun setupPin(pin: String)
    fun setupBiometric(enabled: Boolean)
}
```

Publish to `model/AuthUiState.kt`:
```kotlin
data class AuthUiState(
    val isLocked: Boolean = true,
    val biometricAvailable: Boolean = false,
    val hasPinSet: Boolean = false,
    val pinError: Boolean = false,
    val isSetupComplete: Boolean = false
)
```

Commit: `[BE] Phase 1 Task 4: BiometricLockManager + IAuthViewModel interface published`

---

### TASK 5 — Model Catalogue

Create `llm/ModelCatalogue.kt` with all 8 models:

```kotlin
data class LlmModel(
    val id: String,
    val displayName: String,
    val developer: String,
    val parameterCount: String,
    val diskSizeMb: Int,
    val ramRequiredMb: Int,
    val tokensPerSecond: String,
    val qualityRating: Int,        // 1–5
    val personalityScore: String,
    val tier: ModelTier,
    val huggingFaceId: String,
    val recommendationReason: String
)

enum class ModelTier { LITE, STANDARD, PERFORMANCE, FLAGSHIP }

val MODEL_CATALOGUE = listOf(
    LlmModel("gemma3-1b",   "Gemma 3 1B",     "Google",     "1B",   700,  1500, "35–45 tok/s", 2, "Basic",       ModelTier.LITE,        "google/gemma-3-1b-it",            "Fastest. Works on 4–5 GB RAM."),
    LlmModel("tinyllama",   "TinyLlama 1.1B",  "Community",  "1.1B", 680,  1200, "40–55 tok/s", 1, "Basic",       ModelTier.LITE,        "TinyLlama/TinyLlama-1.1B-Chat-v1.0","Ultra-lightweight. Very low RAM."),
    LlmModel("gemma3-2b",   "Gemma 3 2B",      "Google",     "2B",   1500, 2500, "20–30 tok/s", 3, "Good",        ModelTier.STANDARD,    "google/gemma-3-2b-it",            "Good balance for 6 GB RAM."),
    LlmModel("qwen25-1b",   "Qwen 2.5 1.5B",   "Alibaba",    "1.5B", 950,  1800, "26–35 tok/s", 3, "Good",        ModelTier.STANDARD,    "Qwen/Qwen2.5-1.5B-Instruct",      "Best multilingual support. Hindi-friendly."),
    LlmModel("gemma3-4b",   "Gemma 3 4B ★",    "Google",     "4B",   2800, 4500, "20–28 tok/s", 5, "Exceptional", ModelTier.PERFORMANCE, "google/gemma-3-4b-it",            "Best overall. Deep empathy. Recommended for 8 GB+ RAM."),
    LlmModel("phi4-mini",   "Phi-4 Mini",       "Microsoft",  "3.8B", 2300, 4000, "13–20 tok/s", 4, "Very Good",   ModelTier.PERFORMANCE, "microsoft/phi-4-mini-instruct",    "Strong reasoning. Slightly less emotional warmth."),
    LlmModel("llama32-3b",  "Llama 3.2 3B",     "Meta",       "3B",   1900, 3200, "15–22 tok/s", 4, "Very Good",   ModelTier.PERFORMANCE, "meta-llama/Llama-3.2-3B-Instruct", "Broad knowledge. Great contextual depth."),
    LlmModel("gemma3-9b",   "Gemma 3 9B",       "Google",     "9B",   5800, 8000, "10–15 tok/s", 5, "Exceptional", ModelTier.FLAGSHIP,    "google/gemma-3-9b-it",            "Maximum quality. Therapist-level. Needs 12 GB RAM.")
)
```

Commit: `[BE] Phase 1 Task 5: ModelCatalogue with 8 models across 4 tiers`

---

### TASK 6 — Model Recommendation Engine

Create `llm/ModelRecommendationEngine.kt`:

```kotlin
@Singleton
class ModelRecommendationEngine @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun getDeviceProfile(): DeviceProfileUi {
        val am = context.getSystemService(ActivityManager::class.java)
        val memInfo = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
        val totalRamMb = memInfo.totalMem / 1024 / 1024
        val freeStorageMb = StatFs(context.filesDir.path).run {
            availableBlocksLong * blockSizeLong / 1024 / 1024
        }
        val tierLabel = when {
            totalRamMb >= 12000 -> "Flagship"
            totalRamMb >= 8000  -> "High-End"
            totalRamMb >= 6000  -> "Mid-Range"
            else                -> "Entry-Level"
        }
        return DeviceProfileUi(
            totalRamMb = totalRamMb,
            ramDisplay = "${totalRamMb / 1024} GB RAM",
            tierLabel = tierLabel,
            freeStorageMb = freeStorageMb,
            freeStorageDisplay = "${freeStorageMb / 1024} GB free"
        )
    }

    fun getRecommendedModelId(device: DeviceProfileUi): String = when {
        device.totalRamMb >= 12000 -> "gemma3-9b"
        device.totalRamMb >= 8000  -> "gemma3-4b"
        device.totalRamMb >= 6000  -> "gemma3-2b"
        device.totalRamMb >= 4000  -> "qwen25-1b"
        else                       -> "gemma3-1b"
    }

    fun buildModelSelections(device: DeviceProfileUi): List<ModelSelectionUi> {
        val recommendedId = getRecommendedModelId(device)
        return MODEL_CATALOGUE
            .sortedByDescending { it.qualityRating }
            .map { model ->
                ModelSelectionUi(
                    id = model.id,
                    displayName = model.displayName,
                    developer = model.developer,
                    parameterCount = model.parameterCount,
                    diskSizeDisplay = "${model.diskSizeMb / 1000f}".take(3) + " GB",
                    ramRequiredDisplay = "${model.ramRequiredMb / 1024} GB RAM",
                    tokensPerSecond = model.tokensPerSecond,
                    qualityStars = model.qualityRating,
                    personalityScore = model.personalityScore,
                    tier = model.tier.name,
                    isRecommended = model.id == recommendedId,
                    isDownloaded = false, // populated by ModelDownloadManager
                    canRunOnDevice = model.ramRequiredMb <= device.totalRamMb * 0.85,
                    hasEnoughStorage = model.diskSizeMb <= device.freeStorageMb,
                    warningMessage = when {
                        model.ramRequiredMb > device.totalRamMb * 0.85 ->
                            "Needs ${model.ramRequiredMb / 1024} GB RAM. Your device has ${device.totalRamMb / 1024} GB. May run slowly."
                        model.diskSizeMb > device.freeStorageMb ->
                            "Needs ${model.diskSizeMb / 1024} GB storage. You have ${device.freeStorageMb / 1024} GB free."
                        else -> null
                    },
                    recommendationReason = model.recommendationReason
                )
            }
    }
}
```

Commit: `[BE] Phase 1 Task 6: ModelRecommendationEngine with device RAM detection`

---

### TASK 7 — Publish IModelSetupViewModel

Create `interfaces/IModelSetupViewModel.kt`:
```kotlin
interface IModelSetupViewModel {
    val uiState: StateFlow<ModelSetupUiState>
    fun loadDeviceProfile()
    fun selectModel(modelId: String)
    fun startDownload()
    fun cancelDownload()
    fun deleteModel(modelId: String)
}
```

Create `model/ModelSetupUiState.kt`:
```kotlin
data class ModelSetupUiState(
    val deviceProfile: DeviceProfileUi? = null,
    val modelSelections: List<ModelSelectionUi> = emptyList(),
    val selectedModelId: String? = null,
    val downloadState: DownloadStateUi = DownloadStateUi.Idle,
    val activeModelId: String? = null,
    val downloadedModelIds: List<String> = emptyList(),
    val isLoading: Boolean = false
)

data class DeviceProfileUi(
    val totalRamMb: Long,
    val ramDisplay: String,
    val tierLabel: String,
    val freeStorageMb: Long,
    val freeStorageDisplay: String
)

data class ModelSelectionUi(
    val id: String,
    val displayName: String,
    val developer: String,
    val parameterCount: String,
    val diskSizeDisplay: String,
    val ramRequiredDisplay: String,
    val tokensPerSecond: String,
    val qualityStars: Int,
    val personalityScore: String,
    val tier: String,
    val isRecommended: Boolean,
    val isDownloaded: Boolean,
    val canRunOnDevice: Boolean,
    val hasEnoughStorage: Boolean,
    val warningMessage: String?,
    val recommendationReason: String
)

sealed class DownloadStateUi {
    object Idle : DownloadStateUi()
    data class Downloading(val percent: Int, val downloadedMb: Float, val totalMb: Float) : DownloadStateUi()
    object Verifying : DownloadStateUi()
    object Complete : DownloadStateUi()
    data class Failed(val reason: String) : DownloadStateUi()
}
```

Commit: `[BE] Phase 1 Task 7: IModelSetupViewModel + ModelSetupUiState published`

---

### TASK 8 — Publish IChatViewModel

Create `interfaces/IChatViewModel.kt`:
```kotlin
interface IChatViewModel {
    val chatUiState: StateFlow<ChatUiState>
    fun sendMessage(text: String)
    fun startVoiceInput()
    fun stopVoiceInput()
    fun endSession()
    fun dismissCrisisAlert()
    fun requestBreathingBreak()
    fun saveMessageAsQuote(messageId: String)
}
```

Create `model/ChatUiState.kt`:
```kotlin
data class ChatUiState(
    val sessionId: String = "",
    val messages: List<UiMessage> = emptyList(),
    val isStreaming: Boolean = false,
    val streamingText: String = "",
    val isVoiceListening: Boolean = false,
    val waveformAmplitude: Float = 0f,
    val crisisDetected: Boolean = false,
    val sessionDurationSeconds: Int = 0,
    val wearableData: WearableUiData? = null,
    val breathingBreakAvailable: Boolean = false,
    val error: String? = null,
    val isSessionActive: Boolean = false
)

data class UiMessage(
    val id: String,
    val role: String,    // "user" | "assistant"
    val content: String,
    val timestamp: Long,
    val isSavedQuote: Boolean = false
)

data class WearableUiData(
    val isConnected: Boolean = false,
    val heartRateBpm: Int? = null,
    val stressScore: Int? = null,
    val lastSyncTime: Long = 0L
)
```

Commit: `[BE] Phase 1 Task 8: IChatViewModel + ChatUiState published`

---

### TASK 9 — Publish IAuthViewModel + Final Commit

Create `viewmodel/AuthViewModel.kt` implementing `IAuthViewModel`.
Create `di/AppModule.kt` binding all interfaces to implementations via Hilt.

Create `assets/system_prompt.txt`:
```
You are NeuroGen, a compassionate personal mental health companion exclusively for {USER_NAME}.
You use CBT, DBT, and mindfulness techniques. You are NOT a licensed therapist. Never diagnose.
Warm, empathetic, Socratic questioning. Validate before advising. 2-4 sentences per response.
Session #{SESSION_NUMBER}. Known them since {FIRST_SESSION_DATE}.
Mood context: {MOOD_CONTEXT}. Wearable data: {WEARABLE_CONTEXT}. Time: {TIME_CONTEXT}.
CRITICAL: If self-harm or suicidal ideation detected — STOP. System handles crisis response.
```

Commit: `[BE] Phase 1 Task 9: AuthViewModel, Hilt DI modules, system prompt asset`

---

### PHASE 1 FINAL — Update CHANGELOG

Add to `CHANGELOG.md`:
```markdown
### Backend - [TODAY'S DATE]
- Phase 1 complete
- build.gradle: Hilt, Room, SQLCipher, Coroutines, MediaPipe, Health Connect
- Room schema: UserProfile, ChatSession, ChatMessage, MoodEntry, JournalEntry, WearableSnapshot
- SQLCipher + Keystore AES-256 encryption
- AppLockManager: biometric + PIN authentication
- ModelCatalogue: 8 models across 4 tiers (Lite → Flagship)
- ModelRecommendationEngine: device RAM detection + soft warnings
- Published: IModelSetupViewModel, IChatViewModel, IAuthViewModel
- Published: ModelSetupUiState, ChatUiState, AuthUiState
- system_prompt.txt in assets
```

Push: `git push origin main`

Then write on GitHub repo README or create an Issue:
**"[Backend] Phase 1 complete — all interfaces published. UI Agent can start."**

---

## DONE — Phase 1 Backend Complete