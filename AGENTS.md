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

## Project Context
- Refer to `DESIGN.md` for the 3-layer color/spacing/typography tokens and Anti-Slop UI standards.
- Refer to `docs/PRD.md` for product scope and local-first SQLite architecture rules.
