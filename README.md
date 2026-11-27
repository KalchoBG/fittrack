# FitTrack — система за управление на абонаменти за спортна зала

Java 21 + JavaFX GUI + реален MySQL 8 + JUnit 5 тестове.

## От GitHub
```bash
git clone <repo-url>
cd fittrack        # или FitTrack, зависи от папката в репото
# tools/ (Maven, портативен MySQL, данните) не е в git — виж .gitignore.
# Инсталирай MySQL 8 и приложи:
mysql -h 127.0.0.1 -u root --default-character-set=utf8mb4 < db/schema.sql
mysql -h 127.0.0.1 -u root --default-character-set=utf8mb4 fittrack < db/seed.sql
# и създай потребител fittrack_user/fittrack_pass (виж db.properties)
mvn test           # тестове
mvn javafx:run     # GUI
```

## Структура
```
fittrack/
├── pom.xml                          Maven конфигурация (JavaFX, MySQL connector, JUnit 5)
├── db/
│   ├── schema.sql                   схема (за MySQL Workbench: Open SQL Script)
│   └── seed.sql                     12 примерни абонамента + 25 посещения
├── docs/
│   └── er-diagram.mmd               ER диаграма (Mermaid)
└── src/
    ├── main/java/com/fittrack/
    │   ├── model/                   Subscription, PlanType (enum)
    │   ├── exception/               InvalidSubscriptionException, SubscriptionNotFoundException
    │   ├── repository/              DatabaseManager, SubscriptionRepository (JDBC, PreparedStatement)
    │   ├── service/                 SubscriptionService (валидации + бизнес логика)
    │   ├── ui/                      FitTrackApp, MainView (JavaFX), styles.css
    │   └── Main.java                конзолно демо
    ├── main/resources/              db.properties, styles.css
    └── test/java/.../SubscriptionServiceTest.java   10 JUnit 5 теста
```

## База данни (MySQL Workbench)
Сървърът работи на **localhost:3306** (портативен MySQL 8.0.42 в папка на сесията).
- Host: `127.0.0.1`, Port: `3306`
- User: `fittrack_user`, Password: `fittrack_pass`
- Бази: `fittrack` (работна, със seed данни) и `fittrack_test` (за тестовете)
- В Workbench: Model → Create Diagram from Catalog или отвори `db/schema.sql`

Прилагане на схемата на чист сървър:
```bash
mysql -h 127.0.0.1 -u root --default-character-set=utf8mb4 < db/schema.sql
mysql -h 127.0.0.1 -u root --default-character-set=utf8mb4 fittrack < db/seed.sql
```

## Стартиране (от Desktop\FitTrack)
- **`start.bat`** — стартира MySQL (ако не работи) и графичното приложение
- **`test.bat`** — пуска JUnit тестовете
- **`stop-mysql.bat`** — спира MySQL сървъра

Ръчно еквивалентно:
```bash
tools\apache-maven-3.9.9\bin\mvn.cmd test          # тестове (fittrack_test)
tools\apache-maven-3.9.9\bin\mvn.cmd javafx:run    # GUI
tools\apache-maven-3.9.9\bin\mvn.cmd compile exec:java  # конзолно демо
```
MySQL сървърът (портативен) е в `tools\mysql-8.0.42-winx64`, данните в `tools\mysql-data`.

## Функционалност
- Създаване на абонамент с валидации (име, цена > 0, посещения >= 0)
- Регистрация на посещение: намаля броя; при 0 става неактивен; запис в `visits`
- Отстъпка 0–50% с закръгляне до 2 знака
- Таблица с абонаменти + 3 диаграми (pie по план, bar по оставащи посещения, line по дни)

## Промптове за генериране на изображения (Gemini / Imagen)
1. **Лого:** `Minimalist fitness app logo, dumbbell combined with a heartbeat/pulse line, dark background, neon green accent color #22c55e, flat vector style, 1024x1024, no text`
2. **Banner:** `Wide hero banner 1200x300 for a gym subscription management desktop app called FitTrack, dark theme, abstract barbell silhouettes, glowing green chart lines, futuristic UI vibe, no text`
3. **Иконка:** `App icon, rounded square, dark navy background, stylized letter F merged with a dumbbell, neon green gradient, glassmorphism, 512x512, no text`
4. **Empty-state:** `Empty state illustration for a fitness app table view: a cute cartoon kettlebell next to a clipboard with a checkmark, dark background, neon green accents, flat illustration, 800x600`
5. **ER диаграма постер:** `Clean ER diagram poster for a gym database: entities subscriptions and visits as rounded rectangles with column lists, crow's foot relationship, dark theme with green accents, poster style, 1600x1000, labeled "FitTrack DB"`
