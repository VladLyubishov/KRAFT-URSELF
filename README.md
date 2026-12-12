<p align="center">
  <img src="docs/icon.png" width="160" alt="Иконка KRAFT">
</p>

# KRAFT

**KRAFT URSELF** — локальный Android-трекер силовых тренировок. Помогает
составить план на день, провести тренировку с таймерами и сохранить историю —
без аккаунтов, сети и облачной синхронизации.

**Версия:** 2.1.0 (versionCode 3) · **Package:** `com.vladlyubishov.kraft` ·
**Android:** 7.0+ (API 24+) · **UI:** русский

[**Скачать APK**](https://github.com/VladLyubishov/NothingToTrain/releases/latest)

## Возможности

- **Календарь недель** — выбор даты, категория, плановый тоннаж и сравнение с
  предыдущей завершённой тренировкой.
- **План дня** — упражнения и строки `подходы × повторения × вес`, подсказки из
  каталога, перестановка упражнений перетаскиванием.
- **Тренировка** — начало и конец каждого упражнения, общий таймер, таймер
  упражнения, повтор с аннулированием прошлой попытки, автоматическое или
  досрочное завершение.
- **Фоновый таймер** — foreground-уведомление с действиями «Открыть» и
  «Завершить». Работает при свёрнутом приложении.
- **Справочники** — категории и упражнения с защитой от дублей; переименование
  не переписывает завершённую историю.
- **Резервная копия** — экспорт и импорт всей базы в JSON через системный
  файловый picker.

## Установка

1. Скачайте `KRAFT-2.1.0.apk` со страницы
   [Releases](https://github.com/VladLyubishov/NothingToTrain/releases).
2. Разрешите установку из этого источника, если система попросит.
3. Установите APK.

### Переход с NothingToTrain 1.0.0

KRAFT — новое приложение с другим `applicationId`. Старая версия
`NothingToTrain 1.0.0` не обновится поверх и останется отдельной установкой.
Чтобы перенести данные:

1. В старом приложении откройте «Данные → Экспортировать в файл».
2. Установите KRAFT.
3. В KRAFT откройте «Данные → Импортировать из файла» и выберите экспорт.

После переноса старую версию можно удалить.

**Обновления KRAFT:** устанавливайте новые версии поверх, не удаляя приложение.
Обновление работает только с той же подписью и тем же `applicationId`;
`versionCode` должен расти.

## Данные и приватность

- Все данные хранятся в приватной Room-базе на устройстве.
- Приложение не запрашивает `INTERNET`, не содержит аналитики, рекламы и
  сторонних SDK.
- Уведомление показывает только время тренировки, без названий упражнений.
- Удаление приложения удаляет локальную базу. Для сохранности используйте
  «Данные → Экспортировать в файл».
- Системный автобэкап Android включён и может копировать базу в резервную
  копию устройства или аккаунта. Само приложение не имеет разрешения `INTERNET`;
  ручной экспорт остаётся независимым от ОС и переносится между устройствами.

## Стек

| Слой | Технологии |
|---|---|
| UI | Kotlin, Jetpack Compose, Material 3, Navigation Compose |
| Состояние | ViewModel, StateFlow, корутины |
| Данные | Room + KSP, DAO, Flow, миграции |
| Фон | Foreground Service `specialUse`, NotificationCompat |
| DI | ручной `ServiceLocator`, `ViewModelFactory` |
| Сборка | Gradle 9.5, AGP 9.3.1, JDK 17+, version catalog |

`minSdk 24`, `targetSdk/compileSdk 37`, core library desugaring для `java.time`.

## Структура

```
app/src/main/java/com/vladlyubishov/kraft
├── data/            Room: entity, DAO, AppDatabase, repository
├── domain/          модели, ExerciseProgressionUseCase, WorkoutPlanValidator
├── service/         WorkoutTimerService, уведомление
├── ui/              Compose-экраны, ViewModel, навигация, тема
└── util/            ServiceLocator, DateFormatters, ViewModelFactory
```

Связи данных:

```
workouts 1──N planned_exercises 1──N planned_set_groups
                                  1──N exercise_sessions
categories, exercise_catalog — справочники
```

`exercise_sessions` и `planned_set_groups` удаляются каскадно вместе с
`planned_exercises`. Поэтому план запрещено редактировать после старта
тренировки: сохранение пересоздаёт упражнения и уничтожило бы историю. Правило
проверяется и в UI, и в репозитории внутри транзакции.

## Сборка

```powershell
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:assembleRelease
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:lintDebug
```

- debug APK: `app/build/outputs/apk/debug/app-debug.apk`
- release APK: `app/build/outputs/apk/release/app-release.apk`
- тесты: `app/build/reports/tests/testDebugUnitTest/index.html`
- lint: `app/build/reports/lint-results-debug.html`

Если KSP после переноса проекта сообщает `this and base files have different
roots`, удалите локальные кэши (исходники не затрагиваются):

```powershell
.\gradlew.bat --stop
Remove-Item -Recurse -Force .gradle, build, .kotlin
```

## Release-подпись

`release.keystore` и `keystore.properties` **не входят в git** и не должны
попадать в репозиторий. Ключ нужно хранить в защищённом месте и сделать
резервную копию: потеря ключа сделает невозможным выпуск обновлений для уже
установленного приложения.

Формат `keystore.properties` в корне проекта:

```properties
storeFile=release.keystore
storePassword=…
keyAlias=<alias из release.keystore>
keyPassword=…
```

После этого `:app:assembleRelease` создаёт подписанный
`app-release.apk`. Без `keystore.properties` Gradle предупреждает, а release APK
остаётся unsigned.

### Публикация релиза

Соберите подписанный APK, создайте тег версии (например, `v2.1.0`) и опубликуйте
GitHub Release, приложив `app-release.apk` и, при желании, файл с SHA-256.
Release notes храните в `docs/releases/` — GitHub сам их не подхватывает, текст
нужно вставить в форму релиза. Репозиторий пока называется `NothingToTrain`;
после переименования на GitHub старые ссылки будут перенаправляться.

Если установлен GitHub CLI:

```powershell
git push origin v2.1.0
gh release create v2.1.0 release-artifacts/KRAFT-2.1.0.apk `
  --title "KRAFT 2.1.0" `
  --notes-file docs/releases/v2.1.0.md
```

Если `gh` нет — создайте релиз через веб-интерфейс GitHub и прикрепите APK.

## Тестирование

- 23 юнит-теста: state-machine упражнений, валидация плана и форматирование
  таймера.
- `lintDebug`: 0 ошибок; оставшиеся предупреждения — только о доступных
  обновлениях AGP/Compose/Kotlin.
- GitHub Actions: `assembleDebug`, `testDebugUnitTest`, `lintDebug`.
- Ручные сценарии проверены на эмуляторе Pixel_10_Pro API 37: план, старт,
  завершение, redo, раннее завершение, экспорт/импорт, уведомление, тёмная тема.

## Ограничения

- Основной полигон — Android API 37; API 24–25 и физические устройства требуют
  отдельной проверки.
- Интерфейс русскоязычный; часть строк пока находится в Kotlin, а не в
  `strings.xml`.
- Данные не шифруются на уровне приложения — защита обеспечивается sandbox ОС.
- Нет синхронизации и аккаунтов: это осознанно локальное приложение.
- Подробный аудит версии 1.0.0 и журнал исправлений:
  [AUDIT-NothingToTrain.md](AUDIT-NothingToTrain.md).

## Лицензия

Проект распространяется по лицензии [MIT](LICENSE).  
Copyright (c) 2026 Vlad Lyubishov.
