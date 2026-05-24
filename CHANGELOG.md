# NeuroGen Changelog
## PersonalPsychologist — NeuroGen | @VimalChaudhary07

Both agents update this file on every push to develop.

---

## [Unreleased]

### UI
<!-- UI Agent adds entries here -->

### Backend
<!-- Backend Agent adds entries here -->

### Backend - 2026-05-24
- [Build] Added Hilt, Room, SQLCipher, Coroutines, MediaPipe GenAI, Health Connect, and Biometric dependencies.
- [Database] Added Room schema v1 for UserProfile, ChatSession, ChatMessage, and MoodEntry.
- [Security] Added Android Keystore-backed SQLCipher passphrase management and BiometricLockManager.
- [LLM] Added full 8-model catalogue and device recommendation engine.
- [Interface] Published IModelSetupViewModel, IChatViewModel, IAuthViewModel, and shared UiState contracts.

---

## Entry Format

### UI - YYYY-MM-DD
- [Screen] What was added/changed/fixed
- Example: [ModelSelectionScreen] Added recommended badge with gold border for top model
- Example: [ActiveChatScreen] Streaming token animation now shows characters live
- Example: [Fix] Breathing circle clipping on 360dp screens

### Backend - YYYY-MM-DD
- [Component] What was added/changed/fixed
- Example: [LLM] Full 8-model catalogue with RAM/storage metadata
- Example: [Interface] Published IModelSetupViewModel — UI Agent unblocked
- Example: [Security] SQLCipher + Keystore AES-256 key derivation complete
