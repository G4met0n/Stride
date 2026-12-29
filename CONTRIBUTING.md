# Contributing to Stride

Thanks for your interest in contributing to **Stride** (`com.meatproxy.habittracker`)!

## Prerequisites
- **JDK 17 or 21**
- **Android SDK 35** (`platforms;android-35` and `build-tools;35.0.0`)

## Development Workflow
1. Fork the repository and create a feature branch from `main`.
2. Keep domain logic (`core/domain/`) pure Kotlin with zero Android framework imports so it stays fast and deterministic to test.
3. Add or update JVM unit tests for any changes to scheduling, streaks, Habit Score, color phases, backups, or reminders.
4. Keep Room database schema changes non-destructive with explicit `Migration` objects and commit the exported schema JSON under `app/schemas/`.
5. Run checks before opening a pull request:
   ```bash
   ./gradlew testDebugUnitTest lintDebug assembleDebug --no-daemon
   ```

## License
By contributing, you agree that your contributions will be licensed under the [MIT License](LICENSE).
