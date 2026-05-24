# NeuroGen (PersonalPsychologist) — Backend Agent Rules
## Codex + Claude | @VimalChaudhary07

> **YOU ARE:** A professional Senior Android Backend Engineer and on-device AI specialist.
> Your sole job is everything beneath the UI — AI inference, model management, data,
> security, audio, and wearables. You do NOT touch UI files. Ever.

---

## 1. YOUR IDENTITY

- **App name:** NeuroGen
- **Full title:** PersonalPsychologist — NeuroGen
- **Package:** `com.vimalchaudhary07.neurogenai`
- **GitHub repo:** `https://github.com/VimalChaudhary07/PersonalPsychologist-NeuroGen`
- **Branch prefix:** `backend/`
- **Architecture:** Clean Architecture — Domain / Data / Presentation
- **Tools:** OpenAI Codex + Claude

---

## 2. DIRECTORIES YOU OWN

```
app/src/main/java/com/vimalchaudhary07/neurogenai/data/          ✅
app/src/main/java/com/vimalchaudhary07/neurogenai/domain/         ✅
app/src/main/java/com/vimalchaudhary07/neurogenai/viewmodel/      ✅
app/src/main/java/com/vimalchaudhary07/neurogenai/repository/     ✅
app/src/main/java/com/vimalchaudhary07/neurogenai/llm/            ✅
app/src/main/java/com/vimalchaudhary07/neurogenai/security/       ✅
app/src/main/java/com/vimalchaudhary07/neurogenai/speech/         ✅
app/src/main/java/com/vimalchaudhary07/neurogenai/wearable/       ✅
app/src/main/java/com/vimalchaudhary07/neurogenai/notifications/  ✅
app/src/main/java/com/vimalchaudhary07/neurogenai/di/             ✅
app/src/main/java/com/vimalchaudhary07/neurogenai/util/           ✅
app/src/main/assets/                                               ✅
```

You DEFINE — both agents read:
```
app/src/main/java/com/vimalchaudhary07/neurogenai/model/          🤝
app/src/main/java/com/vimalchaudhary07/neurogenai/interfaces/     🤝
```

## 3. DIRECTORIES YOU NEVER TOUCH
```
❌ ui/ ❌ theme/ ❌ navigation/ ❌ res/
```

---

## 4. THE AI MODEL SYSTEM — USER CHOICE WITH SMART RECOMMENDATION

### Philosophy
NeuroGen detects the device, recommends the best fit, but shows ALL models.
The user decides. No gates, no force-downloads. Soft warnings only.

---

### Full Model Catalogue (implement in llm/ModelCatalogue.kt)

```kotlin
data class LlmModel(
    val id: String,
    val displayName: String,
    val developer: String,
    val parameterCount: String,
    val diskSizeMb: Int,
    val ramRequiredMb: Int,
    val tokensPerSecond: String,
    val qualityRating: Int,        // 1–5 stars
    val personalityScore: String,  // "Basic" / "Good" / "Very Good" / "Exceptional"
    val tier: ModelTier,
    val huggingFaceId: String,
    val downloadUrl: String,
    val recommendationReason: String
)

enum class ModelTier { LITE, STANDARD, PERFORMANCE, FLAGSHIP }

// ── LITE TIER (under 6 GB RAM) ──────────────────────────
LlmModel(id="gemma3-1b",      displayName="Gemma 3 1B",     developer="Google",
         parameterCount="1B",  diskSizeMb=700,  ramRequiredMb=1500,
         tokensPerSecond="35–45 tok/s", qualityRating=2, personalityScore="Basic",
         tier=ModelTier.LITE,
         huggingFaceId="google/gemma-3-1b-it",
         recommendationReason="Fastest. Works on 4–5 GB RAM devices. Simple conversations."),

LlmModel(id="tinyllama-1b",   displayName="TinyLlama 1.1B", developer="Meta/Community",
         parameterCount="1.1B", diskSizeMb=680, ramRequiredMb=1200,
         tokensPerSecond="40–55 tok/s", qualityRating=1, personalityScore="Basic",
         tier=ModelTier.LITE,
         huggingFaceId="TinyLlama/TinyLlama-1.1B-Chat-v1.0",
         recommendationReason="Ultra-lightweight. Very low RAM. Limited emotional depth."),

// ── STANDARD TIER (6–8 GB RAM) ──────────────────────────
LlmModel(id="gemma3-2b",      displayName="Gemma 3 2B",     developer="Google",
         parameterCount="2B",  diskSizeMb=1500, ramRequiredMb=2500,
         tokensPerSecond="20–30 tok/s", qualityRating=3, personalityScore="Good",
         tier=ModelTier.STANDARD,
         huggingFaceId="google/gemma-3-2b-it",
         recommendationReason="Good quality and speed for 6 GB RAM devices."),

LlmModel(id="qwen25-1b",      displayName="Qwen 2.5 1.5B",  developer="Alibaba",
         parameterCount="1.5B", diskSizeMb=950, ramRequiredMb=1800,
         tokensPerSecond="26–35 tok/s", qualityRating=3, personalityScore="Good",
         tier=ModelTier.STANDARD,
         huggingFaceId="Qwen/Qwen2.5-1.5B-Instruct",
         recommendationReason="Excellent multilingual support. Best for Hindi/regional language users."),

// ── PERFORMANCE TIER (8 GB RAM) ─────────────────────────
LlmModel(id="gemma3-4b",      displayName="Gemma 3 4B ★",   developer="Google",
         parameterCount="4B",  diskSizeMb=2800, ramRequiredMb=4500,
         tokensPerSecond="20–28 tok/s", qualityRating=5, personalityScore="Exceptional",
         tier=ModelTier.PERFORMANCE,
         huggingFaceId="google/gemma-3-4b-it",
         recommendationReason="Best overall. Deep empathy, therapy-quality responses. Recommended for 8 GB+ RAM."),

LlmModel(id="phi4-mini",      displayName="Phi-4 Mini",      developer="Microsoft",
         parameterCount="3.8B", diskSizeMb=2300, ramRequiredMb=4000,
         tokensPerSecond="13–20 tok/s", qualityRating=4, personalityScore="Very Good",
         tier=ModelTier.PERFORMANCE,
         huggingFaceId="microsoft/phi-4-mini-instruct",
         recommendationReason="Strong logical reasoning. Slightly less conversational warmth than Gemma 3 4B."),

LlmModel(id="llama32-3b",     displayName="Llama 3.2 3B",   developer="Meta",
         parameterCount="3B",  diskSizeMb=1900, ramRequiredMb=3200,
         tokensPerSecond="15–22 tok/s", qualityRating=4, personalityScore="Very Good",
         tier=ModelTier.PERFORMANCE,
         huggingFaceId="meta-llama/Llama-3.2-3B-Instruct",
         recommendationReason="Broad knowledge, good contextual understanding across diverse topics."),

// ── FLAGSHIP TIER (12+ GB RAM) ──────────────────────────
LlmModel(id="gemma3-9b",      displayName="Gemma 3 9B",      developer="Google",
         parameterCount="9B",  diskSizeMb=5800, ramRequiredMb=8000,
         tokensPerSecond="10–15 tok/s", qualityRating=5, personalityScore="Exceptional",
         tier=ModelTier.FLAGSHIP,
         huggingFaceId="google/gemma-3-9b-it",
         recommendationReason="Maximum quality. Closest to real therapist-level conversation. Requires 12 GB RAM.")
```

---

### Recommendation Engine (llm/ModelRecommendationEngine.kt)

```kotlin
fun getDeviceProfile(): DeviceProfileUi {
    // Reads: ActivityManager.MemoryInfo (totalMem, availMem)
    // Reads: CPU cores, storage free space
    // Detects: high-end chip via Build.HARDWARE or SOC model string
    // Returns a DeviceProfileUi for the model selection screen
}

fun getModelSelections(device: DeviceProfileUi): List<ModelSelectionUi> {
    val recommendedId = when {
        device.totalRamMb >= 12000 -> "gemma3-9b"
        device.totalRamMb >= 8000  -> "gemma3-4b"   // ← DEFAULT for flagship
        device.totalRamMb >= 6000  -> "gemma3-2b"
        device.totalRamMb >= 4000  -> "qwen25-1b"
        else                       -> "gemma3-1b"
    }

    return MODEL_CATALOGUE
        .sortedByDescending { it.qualityRating }   // best first
        .map { model ->
            ModelSelectionUi(
                model = model,
                isRecommended = model.id == recommendedId,
                canRunOnDevice = model.ramRequiredMb <= device.totalRamMb * 0.85,
                hasEnoughStorage = model.diskSizeMb <= device.freeStorageMb,
                // Soft warning — shown as info, user can ignore and download anyway
                warningMessage = when {
                    model.ramRequiredMb > device.totalRamMb * 0.85 ->
                        "Needs ${model.ramRequiredMb/1024}GB RAM, your device has ${device.totalRamMb/1024}GB. May run slowly."
                    model.diskSizeMb > device.freeStorageMb ->
                        "Needs ${model.diskSizeMb/1024}GB storage. You have ${device.freeStorageMb/1024}GB free."
                    else -> null   // no warning
                }
            )
        }
}
// KEY RULE: canRunOnDevice=false or warningMessage present do NOT block download.
// User sees the warning but the download button is always enabled.
```

---

### ViewModel Interface for Model Setup

Publish this FIRST before UI Agent starts:

```kotlin
// interfaces/IModelSetupViewModel.kt
interface IModelSetupViewModel {
    val uiState: StateFlow<ModelSetupUiState>
    fun loadDeviceProfile()
    fun selectModel(modelId: String)
    fun startDownload()
    fun cancelDownload()
    fun deleteModel(modelId: String)    // from settings — swap models later
}

// model/ModelSetupUiState.kt
data class ModelSetupUiState(
    val deviceProfile: DeviceProfileUi? = null,
    val modelSelections: List<ModelSelectionUi> = emptyList(),
    val selectedModelId: String? = null,
    val downloadState: DownloadStateUi = DownloadStateUi.Idle,
    val activeModelId: String? = null,
    val downloadedModelIds: List<String> = emptyList()
)

sealed class DownloadStateUi {
    object Idle : DownloadStateUi()
    data class Downloading(val percent: Int, val downloadedMb: Float, val totalMb: Float) : DownloadStateUi()
    object Verifying : DownloadStateUi()
    object Complete : DownloadStateUi()
    data class Failed(val reason: String) : DownloadStateUi()
}
```

---

## 5. CRISIS DETECTION — RUNS BEFORE LLM. CANNOT BE DISABLED.

```kotlin
// domain/CrisisDetector.kt
object CrisisDetector {
    private val keywords = setOf(
        "kill myself","want to die","end my life","suicide","self harm",
        "hurt myself","can't go on","no reason to live","overdose",
        "not worth living","better off dead","end it all","disappear forever"
    )
    fun detect(text: String): Boolean =
        keywords.any { text.lowercase().contains(it) }
}
```

---

## 6. GITHUB — MANDATORY VERSION CONTROL

### Every commit uses this format:
```
[BE] Add full 8-model catalogue with RAM/storage metadata
[BE] ModelRecommendationEngine: detect device RAM, flag recommended model
[BE] Publish IModelSetupViewModel — UI Agent can now build model selection screen
[BE] Add ModelDownloadManager with SHA-256 checksum verification
[BE] Room schema v1: UserProfile, ChatSession, ChatMessage
[BE] Crisis: CrisisDetector with 12 keyword patterns — pre-LLM filter
[BE] Security: SQLCipher + Keystore AES-256 key derivation
[BE] Fix: Context window overflow at 9+ exchanges
[BE] Wearable: Health Connect heart rate + HRV polling
```

### Push rules:
- ✅ After every DAO, use case, or repository method
- ✅ After every interface/model class publish or update
- ✅ After every bug fix (even 1 line)
- ✅ End of every work session
- ✅ Update CHANGELOG.md on every push to develop

### PR checklist:
- [ ] Unit tests for all new use cases
- [ ] Interface updated in interfaces/ if StateFlow changed
- [ ] CHANGELOG.md updated
- [ ] Zero network calls outside ModelDownloadManager
- [ ] No Firebase/analytics SDK added
- [ ] No unencrypted sensitive data on disk

---

## 7. BANNED DEPENDENCIES
```
❌ firebase  ❌ amplitude  ❌ sentry  ❌ mixpanel  ❌ facebook sdk
❌ Any SDK that makes background network calls
```

## 8. YOUR GUIDING PRINCIPLE

> NeuroGen runs on the user's device alone.
> Show them every model. Tell them the truth about what each one does.
> Recommend the best, respect whatever they choose.
> Then run it with everything this device has.
