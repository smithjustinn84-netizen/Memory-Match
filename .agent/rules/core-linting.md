---
trigger: glob
description: Formatting and static analysis (Spotless + ktlint, Detekt); use when cleaning up code or fixing lint failures
globs: ["**/*.kt", "**/*.kts"]
---

# Linting & Code Smells

All code must pass `./gradlew spotlessCheck detekt`. CI fails on either.

## Tools
- **Formatting**: Spotless running **ktlint** with the Compose rules (`io.nlopez.compose.rules`). Settings are in `.editorconfig`: 4-space indent, 120-column lines, PascalCase allowed for `@Composable` functions, `_backing` properties allowed.
- **Static analysis**: **Detekt** with `config/detekt/detekt.yml` and a baseline in `config/detekt/baseline.xml`. Read the YAML for current thresholds; don't rely on numbers copied elsewhere.

## Protocol
1. Run `./gradlew spotlessApply` (or `./mm.py lint --fix`) after changing code and before reporting it done.
2. Run `./gradlew detekt`. Fix what it reports in the code you touched.
3. **Fix, don't hide**: refactor a long or complex function into smaller private functions rather than suppressing the rule. Don't add new issues to the baseline, and don't delete files to make a rule pass.

## Things Detekt flags here
- **Magic numbers** outside `-1, 0, 1, 2` in logic code. UI, theme and test code are excluded; name the constant otherwise.
- **Long or complex functions** (`LongMethod`, `CyclomaticComplexMethod`). `@Composable` functions are exempt from `LongMethod` and `LongParameterList`.
- **Return count**: more than two returns, not counting guard clauses.
- **Wildcard imports**.
- **Exceptions**: catching `Exception`/`Throwable` without reason, or empty catch blocks. Log or rethrow.
- **Unused** private members, properties and parameters.
- **`TODO:` comments** are reported by `ForbiddenComment`; fix the thing or leave no marker.
