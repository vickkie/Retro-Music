# AGENTS.md

Guidance for coding agents working in this repository.

## Project Shape

- This is an Android music player, not a Compose or SwiftUI app.
- Work from the repository root and use the checked-in Gradle wrapper.
- Main modules are `:app` and `:appthemehelper`.
- App code lives under `app/src/main/java/code/name/monkey/retromusic`.
- Product flavors matter:
  - `normal` contains Play Billing, Cast, and Play-only behavior.
  - `fdroid` contains stubs or alternative implementations for store-free builds.
- Keep flavor-specific code in `app/src/normal` or `app/src/fdroid`; do not reference normal-only classes from `main`.

## Build And Verification

- Use Java 21.
- Prefer these checks before handing off code changes:
  - `./gradlew lint`
  - `./gradlew app:assemble`
- For a faster local loop, use focused module tasks such as:
  - `./gradlew :app:assembleNormalDebug`
  - `./gradlew :app:assembleFdroidDebug`
- CI currently validates wrapper integrity, `./gradlew lint`, and `./gradlew app:assemble`.
- There is no substantial test suite in this checkout right now; do not invent broad test scaffolding for a narrow fix unless the change needs it.

## Architecture Rules

- `App.kt` owns app startup, Koin startup, billing, crash handling, shortcuts, wallpaper accent setup, and default preferences.
- `MainModule.kt` is the dependency injection map. Add new repositories, services, and ViewModels there instead of constructing them ad hoc in UI code.
- `Repository` and `RealRepository` are the app-level data facade. Prefer repository/ViewModel changes over direct data access from fragments or adapters.
- Room state is in `RetroDatabase` and related DAOs/entities under `db/`. If a schema changes, add a real migration and wire it into `Room.databaseBuilder(...).addMigrations(...)`.
- MediaStore, Room, tag editing, backup/restore, image decoding, and playlist operations must stay off the main thread. Prefer `viewModelScope` or lifecycle-aware scopes with `Dispatchers.IO`.
- Avoid unowned background work from adapters, dialogs, or menu helpers. If existing code uses it, keep new work tighter and lifecycle-aware.
- Keep UI state in ViewModels where possible. Fragments should coordinate views, navigation, and observers rather than becoming data/business logic owners.

## Android UI Rules

- This app uses XML layouts, Fragments, ViewBinding, Material Components, and Navigation/Safe Args. Match those patterns.
- Reuse existing base fragments, adapters, dialogs, extensions, and helper utilities before adding new framework patterns.
- Keep `app/src/main/res/navigation/*.xml` in sync with fragment argument changes.
- Put user-visible strings in resources. Use `donottranslate.xml` only for non-translatable constants.
- Respect the existing theme system: `appthemehelper`, Material attrs, `values/colors*.xml`, `values/styles*.xml`, dimensions, and night/resource qualifiers.
- Avoid introducing Jetpack Compose for isolated screens unless the user explicitly asks for a larger UI migration.

## Playback, Artwork, And Performance

- Treat `MusicPlayerRemote`, `service/`, player fragments, widgets, Android Auto, notifications, and Cast as hot paths.
- Do not block playback or service callbacks with disk, network, MediaStore, Room, or artwork work.
- Use the existing Glide integration and `RetroGlideExtension` patterns for album art, artist art, palettes, widgets, and notifications.
- Clear or replace long-lived Glide targets when updating widgets/notifications to avoid leaking stale targets.
- Be cautious with large libraries: avoid repeated full-list sorting/filtering on the main thread and avoid decoding large artwork directly in render paths.
- Do not add music downloading or streaming behavior; the app is a local music player.

## Dependencies And Generated Files

- Keep dependency versions in `gradle/libs.versions.toml`.
- Use KSP-backed processors already configured for Room and Glide.
- Do not edit generated outputs, `.gradle/`, build folders, IDE metadata, or signing/local property files.
- Do not commit secrets such as `retro.properties`, `public.properties`, keystores, or API keys.

## Change Hygiene

- Start with `git status --short` and preserve unrelated user changes.
- Keep changes scoped; do not perform broad rewrites, dependency upgrades, or style-only churn unless requested.
- Match surrounding Kotlin/Java style and resource organization. This repo has both Kotlin and Java; prefer the local file's existing language and style.
- For significant features or refactors, follow `CONTRIBUTING.md`: confirm the direction before investing in a large implementation.

<!-- BEGIN BEADS INTEGRATION v:1 profile:minimal hash:46cd31e7 -->
## Beads Issue Tracker

This project uses **bd (beads)** for issue tracking. Run `bd prime` to see full workflow context and commands.

### Quick Reference

```bash
bd ready              # Find available work
bd show <id>          # View issue details
bd update <id> --claim  # Claim work
bd close <id>         # Complete work
```

### Rules

- Use `bd` for ALL task tracking — do NOT use TodoWrite, TaskCreate, or markdown TODO lists
- Run `bd prime` for detailed command reference and session close protocol
- Use `bd remember` for persistent knowledge — do NOT use MEMORY.md files

**Architecture in one line:** issues live in a local Dolt DB; sync uses `refs/dolt/data` on your git remote; `.beads/issues.jsonl` is a passive export. See https://github.com/gastownhall/beads/blob/main/docs/core-concepts/sync-concepts.md for details and anti-patterns.

## Agent Context Profiles

The managed Beads block is task-tracking guidance, not permission to override repository, user, or orchestrator instructions.

- **Conservative (default)**: Use `bd` for task tracking. Do not run git commits, git pushes, or Dolt remote sync unless explicitly asked. At handoff, report changed files, validation, and suggested next commands.
- **Minimal**: Keep tool instruction files as pointers to `bd prime`; use the same conservative git policy unless active instructions say otherwise.
- **Team-maintainer**: Only when the repository explicitly opts in, agents may close beads, run quality gates, commit, and push as part of session close. A current "do not commit" or "do not push" instruction still wins.

## Session Completion

This protocol applies when ending a Beads implementation workflow. It is subordinate to explicit user, repository, and orchestrator instructions.

1. **File issues for remaining work** - Create beads for anything that needs follow-up
2. **Run quality gates** (if code changed) - Tests, linters, builds
3. **Update issue status** - Close finished work, update in-progress items
4. **Handle git/sync by active profile**:
   ```bash
   # Conservative/minimal/default: report status and proposed commands; wait for approval.
   git status

   # Team-maintainer opt-in only, unless current instructions forbid it:
   git pull --rebase
   bd dolt push
   git push
   git status
   ```
5. **Hand off** - Summarize changes, validation, issue status, and any blocked sync/commit/push step

**Critical rules:**
- Explicit user or orchestrator instructions override this Beads block.
- Do not commit or push without clear authority from the active profile or the current user request.
- If a required sync or push is blocked, stop and report the exact command and error.
<!-- END BEADS INTEGRATION -->

<!-- BEGIN BEADS CODEX SETUP: generated by bd setup codex -->
## Beads Issue Tracker

Use Beads (`bd`) for durable task tracking in repositories that include it. Use the `beads` skill at `.agents/skills/beads/SKILL.md` (project install) or `~/.agents/skills/beads/SKILL.md` (global install) for Beads workflow guidance, then use the `bd` CLI for issue operations.

### Quick Reference

```bash
bd ready                # Find available work
bd show <id>            # View issue details
bd update <id> --claim  # Claim work
bd close <id>           # Complete work
bd prime                # Refresh Beads context
```

### Rules

- Use `bd` for all task tracking; do not create markdown TODO lists.
- Run `bd prime` when Beads context is missing or stale. Codex 0.129.0+ can load Beads context automatically through native hooks; use `/hooks` to inspect or toggle them.
- Keep persistent project memory in Beads via `bd remember`; do not create ad hoc memory files.

**Architecture in one line:** issues live in a local Dolt DB; sync uses `refs/dolt/data` on your git remote; `.beads/issues.jsonl` is a passive export. See https://github.com/gastownhall/beads/blob/main/docs/core-concepts/sync-concepts.md for details and anti-patterns.
<!-- END BEADS CODEX SETUP -->
