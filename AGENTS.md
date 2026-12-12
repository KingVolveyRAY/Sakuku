---
description: Auto-push workflow and safety guardrails for the Sakuku Android repository.
---

# Repository Rules: SakuKu

## Auto-Push on Every Change (Minor and Major)
Remote repository: `https://github.com/KingVolveyRAY/Sakuku.git` (`origin`, branch `main`).

Whenever you complete any verified change in `D:\SakuKu` (minor edit, bug fix, documentation update, or major feature):
1. **Verify first:** Run relevant checks before committing (e.g., `./gradlew testDebugUnitTest` or `gradle testDebugUnitTest` whenever Kotlin/Gradle/Android code changes). Never push failing or unverified builds.
2. **Keep downloadable APK updated when app code changes:** For user-facing app changes or releases, build the signed release APK (`assembleRelease`) and update the tracked APK under `releases/` (plus `README.md` link if the filename/version changes).
3. **Protect secrets:** Before staging/committing, verify `git status --short` does NOT include `keystore/`, `keystore.properties`, `local.properties`, `app/build/`, or `brag-output/`.
4. **Commit and auto-push immediately:**
   - Stage changes (`git add ...`)
   - Commit with a concise conventional commit message (`feat:`, `fix:`, `docs:`, `refactor:`, `chore:`)
   - Push to `origin main` (never use `--force`) and verify the push succeeded.

## Drive D: Storage Protection (Zero Cache Writes to C:)
- Keep all project files, scratch files, build outputs, render frames, and tool caches strictly on Drive `D:` (never write large caches or temp artifacts to `C:`).
- Before running Gradle, `uv`, `npm`/`npx`, or video render commands on this Windows machine, route caches and temp paths to `D:\.caches`:
  - `$env:GRADLE_USER_HOME = "D:\.caches\gradle"`
  - `$env:UV_CACHE_DIR = "D:\.caches\uv"`
  - `$env:npm_config_cache = "D:\.caches\npm"`
  - `$env:TEMP = "D:\.caches\temp"; $env:TMP = "D:\.caches\temp"`
- **Auto-Clean After Major Updates / Releases:** Immediately after pushing any major release or media-render update, automatically remove temporary caches and build artifacts (`D:\.caches`, `app/build`, `build`, `.gradle`, `.kotlin`, `brag-output`) while keeping all tracked files, `releases/*.apk`, and `keystore/` intact so Drive `C:` and Drive `D:` never run low on storage.

## Project Context
- Refer to `DESIGN.md` for the 3-layer color/spacing/typography tokens and Anti-Slop UI standards.
- Refer to `docs/PRD.md` for product scope and local-first SQLite architecture rules.
