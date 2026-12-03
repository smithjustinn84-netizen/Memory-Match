---
description: Run all quality checks and tests
---

# Full Project Verification

Run before declaring a change finished.

// turbo-all

1. **Format and analyse**:
   ```bash
   ./mm.py done
   ```

2. **Tests** (shared logic, data and UI on the JVM):
   ```bash
   ./mm.py test jvm
   ```

3. **Compile the platform graphs**:
   ```bash
   ./mm.py build desktop
   ./mm.py build android
   ```

4. **iOS** (when `iosMain` or shared UI changed):
   ```bash
   ./mm.py build ios
   ```
