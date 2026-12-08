# «Шлагбаум Авто» Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Android-приложение для магнитолы: большая плитка → звонок на шлагбаум через телефон по Bluetooth → автосброс.

**Architecture:** Отдельный Gradle-проект `headunit/`. Чистая логика (модель, ссылки, выбор цепочки способов, раскладка) отделена от Android-обвязки (binder-клиенты FYT/MTC, Telecom, интенты), UI на Compose поверх ViewModel.

**Tech Stack:** Kotlin 2.0.21, AGP 8.7.3, Compose BOM 2024.12.01, DataStore, kotlinx-serialization, ZXing core, Robolectric 4.14.1.

**Spec:** `docs/superpowers/specs/2026-12-08-headunit-gate-design.md`

## Global Constraints
- Пакет `app.shlagbaum.auto`, minSdk 26, targetSdk 34, только ландшафт, только тёмная тема, UI на русском.
- Цели касания ≥ 96dp. Сборка и тесты только в GitHub Actions (`./gradlew testDebugUnitTest assembleRelease` из `headunit/`).
- Никогда не звонить через SIM магнитолы: TELECOM только с PhoneAccount пакета `com.android.bluetooth`.

## Review Focus
- Магнитола без единого известного пакета → цепочка = [DIAL_INTENT], приложение не падает.
- Закреплённый способ недоступен → он пробуется первым, затем остальная авто-цепочка.
- Binder-сервис не ответил за 3 с → способ считается неудачным, идём дальше.
- Ссылка с мусором/пустым списком → `null`, без исключений.
- Повторное нажатие во время звонка → игнорируется.

---

### Task 1: Каркас проекта и CI
**Files:** `headunit/{settings,build}.gradle.kts`, `headunit/gradle*`, `headunit/app/build.gradle.kts`, `headunit/app/src/main/AndroidManifest.xml`, ресурсы, `.github/workflows/headunit.yml`.
- [ ] Скопировать wrapper и ключ подписи из ветки телефонной версии; манифест с `<queries>` и разрешениями CALL_PHONE, ANSWER_PHONE_CALLS, READ_PHONE_STATE, FOREGROUND_SERVICE.
- [ ] Workflow: ручной clone, JDK 17, сборка в `headunit/`, релиз `ShlagbaumAuto.apk` + `screenshots.zip`.

### Task 2: Модель и ссылки
**Files:** `data/Gate.kt`, `data/ShareLink.kt`, `data/GateRepository.kt`; Test: `data/ShareLinkTest.kt`.
**Produces:** `Gate(id,name,phone,icon,color)`, `AppSettings(autoHangup=true, hangupSeconds=8, method=DialMethod.AUTO)`, `Phone.normalize/isValid/format`, `ShareLink.parse(text): List<Gate>?`, `ShareLink.build(gates): String`.
- [ ] Тесты: build→parse сохраняет имя/номер; `tel:+79161234567` → один шлагбаум; мусор → null; ссылка внутри текста находится.

### Task 3: Выбор способа
**Files:** `call/DialMethod.kt`, `call/Probe.kt`; Test: `call/ChainTest.kt`.
**Produces:** `enum DialMethod { AUTO, FYT, MTC, TELECOM, CALL_INTENT, DIAL_INTENT }`; `data class Probe(fyt, mtc, hfpAccount, btCallPackage: String?, btDialPackage: String?, …)`; `fun chain(probe: Probe, preferred: DialMethod): List<DialMethod>`; `fun isBtPackage(name: String): Boolean`.
- [ ] Тесты: пустой Probe → [DIAL_INTENT]; fyt → [FYT, DIAL_INTENT]; всё есть → [FYT, MTC, TELECOM, CALL_INTENT, DIAL_INTENT]; preferred=MTC при fyt-only → [MTC, FYT, DIAL_INTENT]; `isBtPackage("com.syu.bt")` true, `("com.android.dialer")` false.

### Task 4: Клиенты платформ и оркестратор
**Files:** `call/BinderDialers.kt` (FYT, MTC), `call/Dialer.kt`, `call/HangupService.kt`; Test: `call/ParcelTest.kt`.
**Produces:** `Dialer.dial(gate, settings): DialResult(method, canHangup)?`, `Dialer.hangup(method): Boolean`, `Dialer.probe(): Probe`, `Dialer.tryMethod(method, phone): Boolean`.
- [ ] Тест: Parcel команды FYT содержит токен `com.syu.ipc.IRemoteModule`, код 7 и номер; Parcel MTC — токен `android.microntek.mtcser.BTServiceInf` и номер.

### Task 5: UI
**Files:** `ui/Theme.kt`, `ui/Layout.kt`, `ui/MainScreen.kt`, `ui/CallOverlay.kt`, `ui/Editor.kt`, `ui/Settings.kt`, `ui/Diagnostics.kt`, `MainViewModel.kt`, `MainActivity.kt`; Test: `ui/LayoutTest.kt`, `ui/ScreenshotTest.kt`.
**Produces:** `fun tileGrid(count: Int): Grid(cols, rows)` — 1→1×1, 2→2×1, 3→3×1, 4→2×2, 5–6→3×2, больше → 3×2 постранично.
- [ ] Скриншоты 1280×720: главный (4 шлагбаума), один шлагбаум, звонок, редактор, настройки, проверка.

### Task 6: Проверка
- [ ] Push, дождаться CI, скачать `screenshots.zip`, посмотреть глазами, поправить.
