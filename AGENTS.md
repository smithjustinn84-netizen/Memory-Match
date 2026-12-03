# AGENTS.md

Entry point for coding agents (Claude Code, Gemini, Antigravity, Jules). Read this first; open the linked files only when the task needs them.

**Scope:** the game is feature-complete. Work is cleanup, polish, artwork and balance. Don't add new modes, mechanics or power-ups; unreachable or half-built features are candidates to remove. Before deleting "unused" code, search every module and the tests: `GameCommentGenerator` (the dealer's lines) is easy to mistake for dead code.

---

## 1. Where things are

| Need | Read |
| :--- | :--- |
| Architecture, modules, DI, data flow | [GEMINI.md](GEMINI.md) |
| Game rules, reducer and host | [docs/GAME_ENGINE.md](docs/GAME_ENGINE.md) |
| Coding standards by area | [.agent/rules/INDEX.md](.agent/rules/INDEX.md) |
| How agents should work here | [.agent/BEST_PRACTICES.md](.agent/BEST_PRACTICES.md) |
| Scoring and economy numbers | [docs/balance/README.md](docs/balance/README.md) |
| Architecture decisions | [docs/adr/README.md](docs/adr/README.md) |
| Setup for people | [ONBOARDING.md](ONBOARDING.md) |

Versions live in `gradle/libs.versions.toml`; lint limits in `config/detekt/detekt.yml` and `.editorconfig`. Read them there rather than trusting a number copied into a doc.

---

## 2. Memory-Match CLI (`mm.py`)

Prefer these over raw Gradle.

-   **`./mm.py task new <feat|fix|refactor|chore> <name>`**: create a jj workspace in `../worktrees/<name>` with a `<type>/<name>` bookmark. `task list`, `task remove <name>`.
-   **`./mm.py context`**: summary of the current change for an agent.
-   **`./mm.py done`**: run Spotless and Detekt, then suggest a commit message.
-   **`./mm.py build [android|ios|desktop|metadata]`**: check compilation (iOS builds the arm64 simulator app).
-   **`./mm.py build desktop --hot`**: run desktop with Compose Hot Reload (UI edits apply live).
-   **`./mm.py test [all|jvm]`**: run the tests of `:shared:core`, `:shared:data` and `:sharedUI`. `jvm` is the quick check; `all` (default) adds the iOS simulator. No filter; for one class use `./gradlew :sharedUI:jvmTest --tests "*Name*"`.
-   **`./mm.py lint [--fix]`**, **`./mm.py coverage`**, **`./mm.py doctor`**, **`./mm.py status`**.

Never run `assemble` on a KMP module: it builds every target. Use the tasks above.

---

## 3. Quick Reference

-   **DI**: Metro (`@Inject`, `@Provides`, `@ContributesBinding`, `@SingleIn(AppScope::class)`); dependencies reach UI through `AppGraph`. See [di-metro.md](.agent/rules/di-metro.md).
-   **UI**: Compose Multiplatform + Decompose components; immutable collections in UI state.
-   **Game logic**: one pure `GameReducer` in `:shared:core`, run by `GameStateMachine`.
-   **Platforms**: Android and iOS are the shipped targets. `:desktopApp` is a **development-only** harness (always debug, no native packaging, no-op audio/haptics/ads) used for fast compilation checks, Compose Hot Reload, `hotMcpServer`, and JVM tests.
-   **Checklist**: [Feature Creation (.agent/rules/feature-creation.md)](.agent/rules/feature-creation.md).

---

## 4. Design System ("Card Room")

The look is defined in `sharedUI/src/commonMain/kotlin/io/github/smithjustinn/theme/`. Read tokens from `PokerTheme`; do not hardcode them.

-   **Colours**: `PokerTheme.colors`: felt greens, `goldenYellow` (brass gold), `champagneGold` (highlights and foil), `bronzeShadow` (primary button lip), `mahoganySurface`/`mahoganyDark` (the start screen's setup tray), `chipBlue`/`chipGreen` (difficulty chips), `ivory`, `sage`, `ink`, `cardStock`, `raisedSurface`, `hudBackground`. Heat mode swaps the palette, so tokens give the ember look for free; a hardcoded hex will not.
-   **Type**: `PokerTheme.fonts.display` (Fraunces, titles), `.body` (Inter), `.mono` (JetBrains Mono, numerals and scores). Never use `FontFamily.Serif` or `FontFamily.Monospace`.
-   **Shapes**: `PokerTheme.shapes.small/medium/large` = 6/14/20dp.
-   **Components**: reuse `PokerButton` (primary = gold foil with a bronze lip, otherwise outlined), `AppCard` (raised panel), `PillSegmentedControl`, `PokerChip`.
-   **Copy**: sentence case for buttons and labels; uppercase only for small section labels and HUD captions.
-   **Fonts**: bundled under `sharedUI/src/commonMain/composeResources/font/`; their OFL licence texts live in `composeResources/files/licenses/` and must ship with them.
-   **Sound**: effects are generated offline by `tools/audio/generate_sfx.py` ([ADR 0001](docs/adr/0001-synthesised-sound-effects.md)); regenerate them rather than dropping in new files.

---

## 5. Verifying Changes

-   **Lint and tests**: `./mm.py done` (Spotless and Detekt) and `./mm.py test jvm` must pass.
-   **Platform graph**: after changing DI, compile a platform target (`./mm.py build desktop`); the metadata build does not check the Metro graph.
-   **Live preview**: `./mm.py build desktop --hot` runs the desktop app with Compose Hot Reload.
-   **Driving the app**: while it runs, `./gradlew :desktopApp:hotMcpServer` exposes an MCP server (semantic tree, click, screenshot) for checking screens without the mouse.
-   **Headless render**: when no window can be driven, write a temporary `sharedUI/src/jvmTest` test with `runComposeUiTest`, wrap the content in `AppTheme`, and save `onNodeWithTag(...).captureToImage()` as a PNG under `sharedUI/build/`. Composables that read `LocalAppGraph` need a graph (see `MokkeryTestContext`).
-   **Phone widths**: check HUD and tile layouts at about 390dp wide (iOS simulator or a narrow window); the desktop window hides overflow problems.
-   **Strings**: Compose resources do not unescape Android-style values, so write `%` and `'` literally (no `%%`, no surrounding quotes).

---

## 6. Version Control (Jujutsu)

This is a colocated **jj** repo. Use `jj` for version control, not `git` commands that change state (`commit`, `switch`, `branch`, `rebase`, `stash`). Read-only git commands are fine.

-   **Survey first**: `jj log` and `jj bookmark list -a`. Anonymous jj changes do not appear in `git branch`, so a git-only survey misses work.
-   **Shared folder**: other agents may be editing the main checkout. Run `jj st` before editing; if it shows changes you did not make, work in your own workspace (`./mm.py task new`).
-   **Commit**: `jj describe -m "type: summary"` names the working-copy change (`@`); `jj new` starts the next one. `jj commit -m` does both. Use [Conventional Commits](https://www.conventionalcommits.org/) types.
-   **Bookmarks**: branches are bookmarks (`jj bookmark set|delete <name>`). They do not follow new changes, so move one before pushing: `jj bookmark set main -r <change id>`.
-   **Push**: `jj git fetch`, then `jj git push --bookmark <name>`.
-   **Drop work**: `jj abandon <change>`; `jj undo` reverses the last operation.
-   **Detached HEAD**: git reporting a detached HEAD is normal here. Do not `git switch` to fix it.
-   **`mm.py`**: built on jj. `task new` creates a workspace, `task remove` forgets it (its changes stay in `jj log`), and `done` suggests a `jj commit` message.
