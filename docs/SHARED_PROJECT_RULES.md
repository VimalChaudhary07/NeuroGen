# NeuroGen — Shared Project Rules
## @VimalChaudhary07 | Both agents read and follow this

---

## THE 10 ABSOLUTE LAWS

1. ZERO internet in production — only one-time model download uses network
2. ZERO telemetry — no Firebase, no analytics, no crash reporters
3. SINGLE USER — one UserProfile row, always. No multi-user, no guest mode
4. ALL data encrypted — SQLCipher + Keystore, no plaintext sensitive data ever
5. CRISIS always on — CrisisDetector cannot be disabled or weakened
6. USER CHOOSES their model — show all models, recommend best, never force
7. OFFLINE first — every feature works in airplane mode, forever
8. NO agent crosses the boundary — communicate only via GitHub Issues + interfaces/
9. COMMIT frequently — after every meaningful change, every session end
10. UPDATE CHANGELOG.md on every push to develop

---

## BRANCH STRATEGY
```
main      ← production, protected, PRs from develop only
develop   ← integration, protected, PRs from feature branches
ui/*      ← UI Agent features
backend/* ← Backend Agent features
```

## SHARED DIRECTORIES
```
model/       ← UiState, UiEvent classes (Backend defines, both read)
interfaces/  ← ViewModel contracts (Backend defines, both read)
```
Changes to these need both agents to comment on the GitHub Issue before merge.

---

## AGENT COMMUNICATION QUICK REFERENCE

| Situation | Action |
|-----------|--------|
| UI needs new StateFlow | GitHub Issue: `interface-request` |
| Backend needs a string/resource | GitHub Issue: `string-request` |
| Bug, unsure whose code | GitHub Issue: `bug`, tag both `ui` + `backend` |
| PR breaks other agent | Comment on PR immediately, add `blocked` label |
| Stuck > 1 session | GitHub Issue: `help-needed` |

---

## COMMIT FORMAT
```
[UI] What changed
[BE] What changed
[SHARED] What changed in model/ or interfaces/
[FIX] Bug fix description
[DOCS] Documentation update
```

---

## GITHUB INFO
- **Owner:** @VimalChaudhary07
- **Repo:** https://github.com/VimalChaudhary07/PersonalPsychologist-NeuroGen
- **Package:** com.vimalchaudhary07.neurogenai
- **Default branch:** develop
