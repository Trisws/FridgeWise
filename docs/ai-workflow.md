# AI Workflow Log

How the AI-agent tooling for FridgeWise was set up.

| Step | Tool/repo | What it controls | Files added |
|------|-----------|------------------|-------------|
| 1. Project skeleton | Android Studio-style template by hand (AGP 9.5.3, Kotlin 2.5.0, Compose BOM 2026.12.00) | What the app builds on: Gradle, Compose M3, minSdk 26 | `app/`, `build.gradle.kts`, `settings.gradle.kts`, `gradle/libs.versions.toml`, `gradlew`, `.gitignore`, `.gitattributes` |
| 2. Android skills | [android/skills](https://github.com/android/skills) via Android CLI (`android skills add --all`) | Official Android best practices the agent loads on demand (edge-to-edge, navigation, R8, etc.) | `.claude/skills/<42 android skills>` |
| 3. SDLC workflow | [krukovden/sdlc](https://github.com/krukovden/sdlc) (`npx github:krukovden/sdlc claude`) | Multi-agent process: clarify → research → plan → design → implement → review | `.sdlc/`, `.claude/agents/sdlc-*.md`, `.claude/commands/sdlc*.md`, `.claude/settings.json`, `.claude/CLAUDE.md`, `.claude/skills/sdlc` and other generic skills |
| 4. Compose UI skill | [Drjacky/claude-android-ninja](https://github.com/Drjacky/claude-android-ninja) (`npx skills add`) | Compose / Kotlin / architecture guidance (Hilt, Retrofit parts overridden by AGENTS.md) | `.claude/skills/claude-android-ninja/`, `skills-lock.json` |
| 5. Project rules | Hand-written | Locked stack, packages, commands, working rules for every agent | `AGENTS.md`, `CLAUDE.md`, `.sdlc/guidelines/conventions.md` (rewritten from Angular/C# to Android) |
| 6. CI | GitHub Actions | Lint + test + build on every push/PR to main; uploads debug APK | `.github/workflows/android-ci.yml` |

## Key prompts

Log important prompts here as the project evolves.
