# Agent Best Practices: Memory-Match

How to work in this repository without wasting context or stepping on other agents.

---

## 1. Read only what the task needs

1.  Start at **[AGENTS.md](../AGENTS.md)**: scope, CLI, design system, version control.
2.  Run `./mm.py context` to see what the current change touches.
3.  Open the rule for your layer from the **[Rules Index](rules/INDEX.md)**.
4.  Read **[GEMINI.md](../GEMINI.md)** or **[docs/GAME_ENGINE.md](../docs/GAME_ENGINE.md)** only when you need the architecture or the game rules.

---

## 2. Use the CLI (`mm.py`)

*   **Isolation**: other sessions may edit the main checkout at the same time. Check `jj st`; for multi-step work use `./mm.py task new <type> <name>` and work in `../worktrees/<name>`.
*   **Quality gate**: run `./mm.py done` (Spotless and Detekt) before reporting a code change as finished. Run the tests that cover what you changed.
*   **Coverage**: `./mm.py coverage`. The Kover floor is the `minBound` in `build.gradle.kts`.

---

## 3. Keep the docs true

*   Found a new pattern while building something? Update the **[Feature Creation Checklist](rules/feature-creation.md)**.
*   New rule file? Add it to the **[Rules Index](rules/INDEX.md)**.
*   Don't copy version numbers or lint thresholds into docs; point to `gradle/libs.versions.toml` and `config/detekt/detekt.yml`.
*   Use relative links. Absolute `file:///` paths break in every other checkout.
*   Keep `GEMINI.md` about architecture; commands belong in `AGENTS.md`.

---

## 4. Common Pitfalls

*   **Platform leakage**: no `android.*` or `java.*` imports in `commonMain`.
*   **DI**: dependencies come through Metro constructor injection (see [di-metro.md](rules/di-metro.md)), not service locators or context parameters.
*   **Scope creep**: the game is feature-complete; don't add modes or mechanics.
*   **Deleting "unused" code**: search tests and other modules first; `GameCommentGenerator` is called only from `MatchEvaluatorStateHelpers` and is easy to miss.
