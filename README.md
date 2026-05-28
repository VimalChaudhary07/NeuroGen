# 🧠 NeuroGen AI: On-Device Personal Psychologist & Cognitive Companion

NeuroGen is a state-of-the-art, platform-native Android application designed to serve as a 100% offline, highly secure, and empathetic cognitive companion. Built for total privacy, NeuroGen runs specialized Large Language Models (LLMs) entirely on-device, ensuring that your journal logs, private therapy conversations, statistics, and voice notes never leave your physical hardware.

---

## 🌟 Core Pillars & Architectural Highlights

### 🔒 1. Cryptographic Storage & Dynamic Hilt Connection Pools
* **Room + SQLCipher Security:** The application encrypts its entire local database utilizing **SQLCipher** (AES-256) with dynamic decryption keys secured in Android's secure `SharedPreferences`.
* **Zero-Leak Connection Pool (`DatabaseHolder`):** Standard Hilt `@Singleton` bindings cache compiled database instances. To prevent closed connection leaks during database resets or backups, we introduced `DatabaseHolder.kt` to manage volatile database re-instantiations and close helper pools atomically.
* **JSR-330 Dynamic DAO Bridging:** Repositories inject factory-level `Provider<DAO>` dependencies. Dynamic Kotlin delegating getters guarantee all database queries always evaluate against the current active, decrypted SQLCipher instance.

### 💾 2. Key-Isolated JSON Export & Import Backup
* **Decoupled Cryptographic Cycles:** Deprecated direct raw `.db` file replication. Because cryptographic keys shift on reset or reinstall, importing raw files causes SQLCipher decryption loops.
* **Platform-Native JSON Serialization:** Mapped all 6 core tables recursively into a single `neurogenai_backup.json` export using platform-native `org.json` parsers.
* **Auto-Onboarding Bypass Restoration:** When a backup is successfully restored, the system automatically triggers an onboarding completion handshake, immediately routing the user past welcome screens straight onto the Home/Lock screen.

### 🤖 3. On-Device LLM Brain Catalog
* **Offline Inference:** Powered by **MediaPipe Tasks GenAI** to run local LLMs.
* **Dynamic Hardware Profiling:** Auto-detects device parameters (RAM, CPU cores, storage buffers) on startup to recommend the optimal offline model:
  * **Flagship (12GB+ RAM):** Gemma 3 9B (therapy-quality responses)
  * **High-End (8GB+ RAM):** Gemma 3 4B (exceptional contextual reasoning)
  * **Mid-Range (6GB+ RAM):** Gemma 3 2B / Qwen 2.5 3B (balanced quality/speed)
  * **Standard (4GB+ RAM):** Qwen 2.5 1.5B (superb regional language support)
  * **Lite (Entry-Level):** TinyLlama 1.1B (ultra-fast, light resource footprints)

### 🚀 4. Sequenced Startup Bootloader
* **Mutex-Locked Bootstrap:** Sequence runs cleanly through `AppInitializationManager.kt`:
  `Initializing` ➔ `CheckingDatabase` ➔ `DatabaseReady` ➔ `AuthCheck` ➔ `Ready`.
* **Automatic Recovery Retry Limit:** Restricts validation/decryption retries to exactly 2 attempts. If database corruptions persist, it transitions to a quarantined **Database Security Alert Screen** preventing infinite crash loops.
* **Early JNI Loader:** Standard `System.loadLibrary("sqlcipher")` loads native bindings on boot, preventing JNI linkage errors during early database verification.

---

## 📱 Features

* **Active Therapy Sessions:** Engage in natural, text-based cognitive therapy with adjustable AI therapeutic styles (CBT, DBT, Mindfulness, Supportive).
* **On-Device Voice Engine:** Talk directly to your AI psychologist using offline speech-to-text (STT) and text-to-speech (TTS) voice streams.
* **Interactive WebView Body Map:** An asynchronous, off-thread SVG body map parser (separates body parts and joints) allowing users to map somatic symptoms and lock exercises.
* **Biometric & PIN Privacy Locks:** Secure the application with standard 4-digit PIN locks and system biometric fingerprint overlays.
* **Session Trash Bin:** Selective permanent deletion and "Clear All Trash" options for discarded therapy conversations.

---

## 🛠️ Technology Stack

* **Core Language:** Kotlin & Coroutines (Structured Concurrency)
* **UI Framework:** Jetpack Compose (Material Design 3, Curated HSL Dark Carbon Theme)
* **Dependency Injection:** Dagger Hilt & Assisted Injections
* **Local Database:** Room Database & SQLCipher Android JNI
* **AI Engine:** Google MediaPipe Tasks GenAI (Local GGUF models)
* **Asynchronous IO:** Kotlin Flows & JSR-330 Providers

---

## 🏗️ Core Architecture & File Structure

```text
app/src/main/java/com/vimalchaudhary07/neurogenai/
├── NeuroGenApplication.kt    # App entry point, native JNI SQLCipher bootloader
├── data/
│   ├── room/
│   │   ├── DatabaseHolder.kt  # Thread-safe database holder & pool purger
│   │   ├── DatabaseManager.kt # Staged database initialization & JSON restore
│   │   └── DatabaseRecoveryManager.kt # High-fidelity JSON export/import
│   └── local/                 # Legacy entities
├── di/
│   └── DatabaseModule.kt     # Dynamic factory-level Hilt binding module
├── repository/
│   ├── AuthRepository.kt     # Secure DataStore preferences & biometric gateway
│   ├── ChatRepository.kt     # Provider DAO-bridged chat logic
│   └── UserProfileRepository.kt # Provider DAO-bridged user profiles
├── security/
│   ├── SecureDatabaseHelper.kt # Defensive SQLCipher JNI validate check
│   └── SecurePreferencesManager.kt # Encrypted preferences DataStore
├── startup/
│   ├── AppInitializationManager.kt # Mutex-safe sequenced boot coordinator
│   └── StartupState.kt       # Bootloader stages definition
└── ui/
    ├── onboarding/           # Welcome, profile setup, and model selection
    ├── settings/             # Security, export/import storage screens
    └── system/               # Biometric Lock & Database Security Alert overlay
```

---

## 🏁 Getting Started & Setup

### Prerequisites
* Android Studio Ladybug (2024.2.1) or higher.
* Android SDK 36 (targetSdk) and minSdk 26.
* An ARM64 physical device (recommended for MediaPipe offline GenAI inference).

### Build Instructions
1. Clone the repository to your local directory:
   ```bash
   git clone https://github.com/VimalChaudhary07/PersonalPsychologist-NeuroGen.git
   ```
2. Build and compile the Kotlin project:
   ```bash
   ./gradlew compileDebugKotlin
   ```
3. Package and assemble the debug APK:
   ```bash
   ./gradlew assembleDebug
   ```

---

## 🛡️ Privacy & Security Commitments

NeuroGen was engineered from day one on the principle of **Quarantined Privacy**.
1. **No Analytics:** We log zero diagnostics, telemetry, or analytics.
2. **Zero Cloud Links:** The app holds NO external network servers; chats and voice notes are decoded locally.
3. **Quarantine Screen:** If a physical intrusion or encryption check fails, the app seals the vault and quarantines the database to prevent secure leaks.