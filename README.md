# NothingToTrain

Локальный Android-планировщик и трекер силовых тренировок: недельный календарь,
план дня с упражнениями и подходами, выполнение тренировки с таймерами и
фоновым уведомлением, справочники категорий и упражнений, экспорт/импорт данных.

Приложение не использует сеть, аккаунты, аналитику и сторонние SDK. Все данные
хранятся в приватной Room-базе на устройстве.

## Возможности

- **Календарь** — недели, выбор даты, категория и плановый тоннаж дня, сравнение
  с предыдущей завершённой тренировкой той же категории.
- **План дня** — категория, упражнения, строки `подходы × повторения × вес`,
  перестановка упражнений перетаскиванием, сохранение и последующее
  редактирование только до старта тренировки.
- **Тренировка** — отметка начала/окончания упражнений, общий таймер, таймер
  упражнения, повтор упражнения с аннулированием прошлой попытки, автоматическое
  завершение, досрочное завершение.
- **Фоновый таймер** — Foreground Service с уведомлением и действием
  «Завершить».
- **Справочники** — категории и упражнения с подсказками и защитой от дублей.
- **Данные** — экспорт и импорт всей базы в JSON через системный файловый
  picker.

## Стек

- Kotlin, Jetpack Compose (Material 3), Navigation Compose;
- Room + KSP, `Flow`, `StateFlow`, корутины;
- foreground service, `NotificationCompat`;
- ручной DI (`ServiceLocator`), MVVM;
- AGP 9.3.1 (встроенный Kotlin 2.2.10), Gradle 9.5, JDK 17+;
- `minSdk 24`, `targetSdk/compileSdk 37`;
- core library desugaring для `java.time` на старых API.

## Структура

```
app/src/main/java/com/example/nothingtotrain
├── data/            Room: entity, DAO, AppDatabase, repository
├── domain/          модели, ExerciseProgressionUseCase, WorkoutPlanValidator
├── service/         WorkoutTimerService, уведомление
├── ui/              Compose-экраны, ViewModel, навигация, тема
└── util/            ServiceLocator, ViewModelFactory, DateFormatters
```

Данные:

```
workouts 1──N planned_exercises 1──N planned_set_groups
                                  1──N exercise_sessions
categories, exercise_catalog — справочники
```

`exercise_sessions` и `planned_set_groups` удаляются каскадно вместе с
`planned_exercises`. Поэтому план нельзя редактировать после старта тренировки:
сохранение плана пересоздаёт упражнения и через FK уничтожило бы историю.
Ограничение проверяется и в UI, и в репозитории (внутри транзакции).

## Сборка и проверки

```powershell
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:assembleRelease
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:lintDebug
```

Debug APK: `app/build/outputs/apk/debug/app-debug.apk`.
Тест-отчёт: `app/build/reports/tests/testDebugUnitTest/index.html`.
Lint-отчёт: `app/build/reports/lint-results-debug.html`.

Если KSP сообщает `this and base files have different roots` после переноса
проекта, удалите локальные кэши (исходники не затрагиваются):

```powershell
.\gradlew.bat --stop
Remove-Item -Recurse -Force .gradle, build, .kotlin
```

## Release-подпись

Репозиторий не содержит ключей. Создайте ключ один раз и сохраните его в
надёжном месте — смена ключа потребует удалить приложение у пользователей и
потерять локальную базу.

```powershell
keytool -genkeypair -v `
  -keystore release.keystore -alias nothingtotrain `
  -keyalg RSA -keysize 4096 -validity 10000
```

Создайте в корне проекта `keystore.properties` (файл в `.gitignore`):

```properties
storeFile=release.keystore
storePassword=ваш_пароль
keyAlias=nothingtotrain
keyPassword=ваш_пароль
```

После этого `:app:assembleRelease` выпустит подписанный
`app/build/outputs/apk/release/app-release.apk`. Без `keystore.properties`
release-сборка остаётся unsigned, а Gradle печатает предупреждение.

Перед публикацией также стоит заменить `applicationId` `com.example.nothingtotrain`
на уникальный и увеличивать `versionCode` в `app/build.gradle.kts`.

## Резервные копии

Экран «Данные» → «Экспортировать в файл» сохраняет JSON со всеми тренировками,
планами, историей, категориями и упражнениями. Импорт полностью заменяет
текущие данные и выполняется в одной транзакции: при ошибке база остаётся
прежней. `allowBackup` включён, но системный backup не заменяет ручной экспорт.

## Проверки и ограничения

- Юнит-тесты покрывают state-machine упражнений и валидацию плана.
- `lintDebug` должен завершаться без ошибок; оставшиеся предупреждения —
  только о доступных обновлениях AGP/Compose/Kotlin.
- Android 7.0/7.1 (API 24–25) поддерживаются кодом, но основной полигон —
  эмулятор API 37; перед публикацией проверьте на физических устройствах.
- Приложение всегда тёмное; системная светлая тема не поддерживается.
- Данные не шифруются на уровне приложения (защита — sandbox ОС).
- Подробный аудит и список исправленных дефектов:
  [AUDIT-NothingToTrain.md](AUDIT-NothingToTrain.md).
