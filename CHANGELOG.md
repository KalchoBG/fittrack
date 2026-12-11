# Changelog — FitTrack

Всички значими промени по проекта. Формат: [Keep a Changelog](https://keepachangelog.com/), версиите следват SemVer.

## [1.4.0] — 2026-12-03
### Добавено (Фаза 3 — визуален полиш)
- SVG лого (гантелка) в header-а вместо текст
- Hover анимации (scale 1.03) на KPI картите и навигацията
- **Светла тема** с превключвател в „Настройки" (`.light` клас върху root)
- Loading spinner при превключване между секциите

## [1.3.0] — 2026-12-03
### Добавено (Фаза 2 — интеракция)
- Работещ date-range филтър (7/30/90 дни) — филтрува диаграмата „Посещения през последните N дни“
- KPI делта: „Посещения днес“ показва +/− спрямо вчера (`countVisitsOn`)
- Клавиатурни шорткåти: Ctrl+N (нов абонамент), Ctrl+F (фокус в търсене), Enter (регистрирай посещение), Delete (изтрий)
- Inline валидация във формите за абонамент (име/план/цена) — OK се блокира при грешка, червени съобщения под полетата

## [1.2.1] — 2026-12-03
### Подобрено (UI polish, Фаза 1)
- Цветовете на диаграмите се задават програмно (стабилни при refresh) + tooltips на всяка точка
- Датите по X-осите са във формат `dd.MM`
- Toast/snackbar известия вместо блокиращи Alert прозорци
- SVG икони в sidebar навигацията; индикатор за връзка с MySQL (зелена/червена точка) в header-а
- Таблица: сортируеми колони, цени вдясно, empty-state „Няма намерени абонаменти“

## [1.2.0] — 2026-11-27
### Добавено
- Навигация между секции в sidebar-а: **Абонаменти** (dashboard), **Посещения** (история от `visits`), **Клиенти** (агрегирана статистика), **Отчети** (KPI + посещения по месеци), **Настройки** (инфо + тест на връзката)
- Редактиране на абонамент (⋯ → „Редактирай“) — `SubscriptionService.updateSubscription` с валидации и `repository.update(...)`
- Нови модели `VisitRecord` и `ClientStats`; заявки `findAllVisits()`, `clientStats()`, `visitsPerMonth()`
- Търсенето в header-а автоматично превключва към изгледа „Абонаменти“
- Проектът е публикуван в GitHub: github.com/KalchoBG/fittrack

## [1.1.0] — 2026-11-27
### Добавено
- JavaFX dashboard GUI по mockup (header със търсене, sidebar, 4 KPI карти, таблица с аватари/pills/progress barове, donut + bar + area диаграми)
- KPI статистика в реално време от MySQL (активни абонаменти, посещения днес, приходи, изтичащи скоро)
- Търсене по клиент в header-а (филтрира таблицата)
- Диалог за нов абонамент, контекстно меню ⋯ на ред (посещение / отстъпка / изтриване с потвърждение), двоен клик = посещение
- Таблица `visits` (история на посещенията) с FK към `subscriptions`
- Заявки за диаграми: `planDistribution()`, `visitsPerDay()`, `visitsPerWeekday()`, KPI броячи
- Тъмна premium тема (`styles.css`, #0B0F19 + #22C55E)
- `start.bat` / `test.bat` / `stop-mysql.bat` за лесно стартиране от Desktop
- Портативен MySQL 8.0.42 в `tools/` с база `fittrack` (seed данни) и `fittrack_test`

### Променено
- Базата от H2 е прехвърлена към реален MySQL 8 (JDBC URL с `characterEncoding=UTF-8`)
- GUI прозорецът е 1440x900

### Поправено
- UTF-8 кодировката на кирилицата (seed данните и JDBC връзката)
- Контраст на текста в неселектираните редове на таблицата
- Скриване на легендата на donut диаграмата при малка ширина

## [1.0.0] — 2026-11-27
### Добавено
- Първа работна версия: model / exception / repository / service слоеве
- Таблица `subscriptions` по спецификацията (id, member_name, plan_type ENUM, price CHECK > 0, remaining_visits CHECK >= 0, active)
- `SubscriptionService`: `createSubscription` (валидации), `registerVisit` (намаля посещения, при 0 → неактивен), `calculateDiscountedPrice` (0–50%, закръгляне до 2 знака)
- Собствени изключения `InvalidSubscriptionException`, `SubscriptionNotFoundException`
- JDBC слой с `PreparedStatement` и try-with-resources (защита срещу SQL инжекции)
- Конзолно демо `Main` с обработка на `SQLException` и бизнес изключения
- 10 JUnit 5 теста срещу отделна база `fittrack_test` (чистена в `@BeforeEach`)
- `db/schema.sql`, `db/seed.sql` (12 абонамента, 25 посещения), ER диаграма `docs/er-diagram.mmd`
