# NeuroGen — MCP Servers Setup
## @VimalChaudhary07

---

## WHICH TYPE TO CHOOSE (from your VS Code picker screenshot)

| Server | Type to select | Install method |
|--------|----------------|----------------|
| GitHub | HTTP (HTTP or Server-Sent Events) | Paste URL + token |
| JetBrains/Android Studio | NPM Package | `@jetbrains/mcp-proxy` |
| Android Device (ADB) | Command (stdio) | pip install first |
| Android Source Explorer | Command (stdio) | pip install first |
| Filesystem | NPM Package | `@modelcontextprotocol/server-filesystem` |

---

## SERVER 1 — GitHub (HTTP type)

Select: **HTTP (HTTP or Server-Sent Events)**

URL: `https://api.githubcopilot.com/mcp/`
Header: `Authorization: Bearer YOUR_TOKEN`

Get token: github.com/VimalChaudhary07 → Settings → Developer Settings
→ Personal access tokens → Classic → Scopes: `repo`, `workflow`

JSON config for Android Studio mcp.json:
```json
{
  "mcpServers": {
    "github": {
      "httpUrl": "https://api.githubcopilot.com/mcp/",
      "headers": {
        "Authorization": "Bearer YOUR_GITHUB_TOKEN"
      }
    }
  }
}
```

JSON config for Codex (~/.codex/config.json):
```json
{
  "mcpServers": {
    "github": {
      "type": "http",
      "url": "https://api.githubcopilot.com/mcp/",
      "headers": {
        "Authorization": "Bearer YOUR_GITHUB_TOKEN"
      }
    }
  }
}
```

---

## SERVER 2 — JetBrains/Android Studio (NPM Package type)

Select: **NPM Package**
Package: `@jetbrains/mcp-proxy`

OR if Android Studio 2025.2+: built-in — just enable in
Settings → Build → Gemini → MCP

---

## SERVER 3 — Android Device ADB (Command stdio type)

Select: **Command (stdio)**

First install:
```bash
pip install uv
```

Command: `uvx`
Args: `--python`, `3.13`, `android-mcp`

Prerequisite: Android emulator running (API 30+, 8 GB RAM) or real device with
USB debugging enabled.

---

## SERVER 4 — Android Source Explorer (Command stdio type)

Select: **Command (stdio)**

First install:
```bash
pip install uv
uv tool install git+https://github.com/mrmike/android-source-explorer-mcp
```

Command: `android-source-explorer`

---

## SERVER 5 — Filesystem (NPM Package type)

Select: **NPM Package**
Package: `@modelcontextprotocol/server-filesystem`
Args: path to your project, e.g.:
`C:\Users\Vimal\AndroidStudioProjects\PersonalPsychologist-NeuroGen`

---

## FULL CONFIG — PASTE INTO CODEX

File: `~/.codex/config.json`

```json
{
  "mcpServers": {
    "github": {
      "type": "http",
      "url": "https://api.githubcopilot.com/mcp/",
      "headers": { "Authorization": "Bearer YOUR_TOKEN" }
    },
    "android-studio": {
      "command": "npx",
      "args": ["-y", "@jetbrains/mcp-proxy"]
    },
    "android-device": {
      "command": "uvx",
      "args": ["--python", "3.13", "android-mcp"]
    },
    "android-source": {
      "command": "android-source-explorer",
      "args": []
    },
    "filesystem": {
      "command": "npx",
      "args": [
        "-y",
        "@modelcontextprotocol/server-filesystem",
        "C:/Users/Vimal/AndroidStudioProjects/PersonalPsychologist-NeuroGen"
      ]
    }
  }
}
```

---

## ABOUT INTERNET PERMISSION

NeuroGen has NO internet permission in normal operation.
Internet is used ONCE — to download the chosen AI model (~0.7–5.8 GB).

After model download: app runs 100% offline. Permanently.
