# Лабораторна робота №5. Інтероп Java 25 та Kotlin

Дисципліна «Технології розробки на платформі Java», КПІ ім. Ігоря Сікорського.

Мультимовний модуль: Java-репозиторій курсів валют і Kotlin-сервіс, який паралельно
конвертує пакет сум на корутинах поверх віртуальних потоків. Java-клієнт `HybridApp`
викликає Kotlin-код.

## Розрахунок варіанта

`V = N mod 3`, де N = 9 (порядковий номер у списку групи): `V = 9 mod 3 = 0`.
Варіант 0: мультивалютний банківський агрегатор та оцінка ризиків.

## Запуск

Для запуску Gradle потрібен JDK 17 або новіший. JDK 25 Gradle за потреби завантажить сам.

| Дія | Linux / macOS | Windows |
|---|---|---|
| Тести | `./gradlew test` | `.\gradlew.bat test` |
| Повна збірка | `./gradlew build` | `.\gradlew.bat build` |
| Java-клієнт | `./gradlew run` | `.\gradlew.bat run` |

Звіт про тести: `build/reports/tests/test/index.html`.

## Перевірка байткоду

Linux / macOS:

```shell
javap -v build/classes/kotlin/main/ua/kpi/comsys/polyglot/kotlin/*.class | grep "major version"
```

Windows PowerShell (`javap` з JDK 25):

```powershell
Get-ChildItem build\classes\kotlin\main\ua\kpi\comsys\polyglot\kotlin\*.class |
    ForEach-Object { javap -v $_.FullName } | Select-String "major version"
```

Результат: `major version: 69` (Java 25).

## Структура

| Файл | Призначення |
|---|---|
| `polyglot/java/package-info.java` | `@NullMarked` для Java-пакета |
| `polyglot/java/ConversionRequest.java`, `RateFeePolicy.java` | Records із перевіркою параметрів |
| `polyglot/java/JavaRateRepository.java` | Репозиторій, затримка 150–250 мс, `@Nullable` курс |
| `polyglot/kotlin/RepositoryExtensions.kt` | Extension-функція `formattedHeader()` |
| `polyglot/kotlin/CurrencyRiskProcessor.kt` | Корутини та Java-фасад |
| `java/HybridApp.java` | Демонстраційний клієнт |

## Null-safety

Пакет позначено `@NullMarked` (JSpecify), тому все в ньому non-null, крім результату
`findExchangeRate` з `@Nullable`. Компілятор Kotlin працює з
`-Xjspecify-annotations=strict` і бачить цей результат як `BigDecimal?`.

Щоб переконатися, приберіть `?: fallbackRate` у `CurrencyRiskProcessor` і зберіть проєкт:
компіляція впаде з `Return type mismatch: expected 'BigDecimal', actual 'BigDecimal?'`.

## Корутини на віртуальних потоках

`LoomDispatcher` створено через
`Executors.newVirtualThreadPerTaskExecutor().asCoroutineDispatcher()`. Кожен запит
обробляється в окремому `async`, результати збирає `awaitAll()` зі збереженням порядку.
Блокуючий виклик загорнуто в `runInterruptible`, тому скасування корутини перериває потік.
Диспатчер звільняється в `close()`.

## ABI для Java

| Анотація / механізм | Виклик із Java |
|---|---|
| `@JvmStatic` | `CurrencyRiskProcessor.create(repo)` без `.Companion` |
| `@JvmOverloads` | `convertBatchAsync(requests)`, а також із курсом і рівнем клієнта |
| `@JvmName("create")` | Java бачить `createProcessor` під назвою `create` |
| `@Throws` | `IllegalArgumentException` оголошено в сигнатурі |
| Extension-функція | `RepositoryExtensionsKt.formattedHeader(repo)` |
| `future { }` | Результат повертається як `CompletableFuture` |

Курс за замовчуванням дорівнює 1, рівень клієнта `STANDARD`. Комісія 1 % однакова для
всіх рівнів, бо реалізацію `getFeePolicy` задано умовою.
