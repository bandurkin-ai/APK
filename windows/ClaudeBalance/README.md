# Claude Balance для Windows

Маленькое приложение в трее Windows 11: сколько осталось на счёте Claude API и на что уходят деньги.

| Что показывает | Откуда |
|---|---|
| **Остаток** | сумма пополнения (вводите сами) − расходы с даты пополнения |
| Расходы сегодня / за месяц / в среднем за день | Admin API `GET /v1/organizations/cost_report` |
| «Хватит примерно на N дней» | остаток ÷ средний расход за 7 дней |
| График за 30 дней, разбивка по моделям | тот же отчёт, `group_by[]=description` |
| Уведомление о низком остатке | порог задаётся в настройках |

## Почему нужен Admin-ключ
У Anthropic нет публичного метода «баланс». Расходы отдаёт только **Admin API**, и ему нужен ключ `sk-ant-admin…`
(Claude Console → Settings → Admin keys; создать может только администратор организации).

Ключ берётся по порядку:
1. сохранённый в приложении (лежит в **Диспетчере учётных данных Windows**, `ClaudeBalance:AdminKey`);
2. переменная окружения `ANTHROPIC_ADMIN_KEY`;
3. `ANTHROPIC_API_KEY`, если в ней admin-ключ.

## Запуск
- Скачайте `ClaudeBalance.exe` из Releases и запустите. Установка и .NET не нужны.
- Крестик прячет окно в трей; ЛКМ по иконке открывает, ПКМ — меню. `F5` — обновить, `Esc` — скрыть.
- Ключи запуска: `--tray` (сразу в трей, используется автозапуском), `--demo` (выдуманные данные), `--settings`.
- Настройки: `%APPDATA%\ClaudeBalance\settings.json`.

## Сборка
GitHub Actions (`.github/workflows/windows-balance.yml`) на `windows-latest`:
`dotnet publish windows/ClaudeBalance/ClaudeBalance.csproj -c Release` → один self-contained `ClaudeBalance.exe`.

Стек: .NET 8, WPF, [WPF-UI](https://github.com/lepoco/wpfui) (Fluent-контролы, Mica, тёмная/светлая тема).

Сутки в отчёте Anthropic считаются по UTC.
