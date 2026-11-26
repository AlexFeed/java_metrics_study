---
id: Индивидуальное разделение приложения на два gRPC-сервиса
created_date: 13/10/2026
updated_date: 22/10/2026
type: практика
---

# Практическое задание 6: Разделение индивидуального проекта на два приложения и взаимодействие через gRPC

## О чём задание

Продолжите индивидуальный проект, выполненный в практическом задании 5.

К этому моменту приложение уже умеет:

```text
читать данные из System.in
→ парсить строки и сохранять информацию об ошибках
→ анализировать корректные записи
→ выбирать реализации Analyzer и ReportBuilder
→ автоматически находить стратегии по аннотациям с помощью сканирования классов и Reflection
→ строить и сохранять отчёт
→ сохранять JSON и использовать Java Serialization
→ работать через CLI
```

Теперь нужно разделить программу на **два отдельных запускаемых Maven-модуля**:

1. `log-parser-service` — читает и парсит входные данные, отправляет корректные записи;
2. `statistics-service` — принимает записи, анализирует их выбранной стратегией, строит отчёт и возвращает статистику.

Для взаимодействия между приложениями используйте **gRPC и Protocol Buffers**.

Главная идея задания:

```text
System.in
    ↓
log-parser-service
    ↓ Parser + Mapper
    ↓ SendRecord (gRPC)
statistics-service
    ↓ Repository
    ↓ Analyzer Strategy
    ↓ ReportBuilder Strategy
    ↓ GetStatistics (gRPC)
log-parser-service
    ↓
вывод и локальное сохранение отчёта
```

---

## Важно про вариант

Каждый студент сохраняет **свой индивидуальный вариант данных**. Не нужно менять предметную область или объединять проект с другими студентами.

В примерах используется условный вариант **«Email-уведомления»** с группой `email`. В своём проекте используйте собственные модели и поля.

---

## Итоговая задача

Нужно получить проект с двумя запускаемыми модулями:

```text
distributed-analyzer
├── pom.xml                 ← родительский Maven POM
├── proto
│   └── analyzer.proto      ← общий контракт, не Maven-модуль
├── log-parser-service      ← Maven-модуль №1
│   └── pom.xml
└── statistics-service      ← Maven-модуль №2
    └── pom.xml
```

В проекте должно быть **два Maven-модуля**. Корневой `pom.xml` объединяет их сборку, а каталог `proto` не является отдельным Maven-модулем.

Каждый модуль генерирует Java-классы из **одного общего файла** `proto/analyzer.proto`. Настройте генерацию protobuf/gRPC-кода в обоих модулях. При использовании `protobuf-maven-plugin` можно задать каталог через `protoSourceRoot`, например `${project.parent.basedir}/proto`.

Создавать отдельные модули `analyzer-core`, `statistics-client` или `analyzer-proto` не нужно.

---

## 1. Создать log-parser-service

Этот модуль отвечает за:

1. чтение строк из `System.in`;
2. парсинг и проверку данных;
3. локальный учёт некорректных строк с причиной ошибки;
4. преобразование корректных объектов предметной области в protobuf-сообщения;
5. отправку корректных записей по gRPC;
6. получение статистики по gRPC;
7. локальное сохранение результата парсинга в JSON и полученного отчёта через Java Serialization.

Общая статистика вычисляется только в `statistics-service`.

Некорректные строки остаются на стороне парсера и не передаются по gRPC.

---

## 2. Создать statistics-service

Этот модуль отвечает за:

1. запуск gRPC-сервера;
2. приём структурированных protobuf-записей;
3. преобразование protobuf-сообщений в объекты предметной области;
4. хранение принятых корректных записей в памяти;
5. анализ данных выбранной реализацией `Analyzer`;
6. построение текстового отчёта выбранной реализацией `ReportBuilder`;
7. выдачу статистики и текста отчёта через gRPC.

Перенесите в этот модуль:

```text
@StrategyComponent
StrategyType
StrategyScanner
StrategyRegistry
Analyzer + реализации
ReportBuilder + реализации
```

При запуске `statistics-service` сканирует пакеты приложения, находит классы с `@StrategyComponent`, создаёт их экземпляры через Java Reflection и регистрирует в `StrategyRegistry`. Новая стратегия должна обнаруживаться без изменения общего кода.

---

## 3. Приложения должны быть отдельными процессами

Приложения должны запускаться независимо:

Нельзя создавать экземпляр серверного класса из `ParserMain` или запускать оба приложения в одной JVM.

---

## 4. Создать общий protobuf-контракт

Создайте `.proto` с полями, соответствующими своему варианту.

Пример для email-уведомлений:

```protobuf
syntax = "proto3";

package analyzer;
option java_package = "example.analyzer.grpc";
option java_multiple_files = true;

message NotificationRecordMessage {
  string notification_id = 1;
  string channel = 2;
  string status = 3;
  int64 delivery_time_ms = 4;
}

message SendRecordRequest {
  string group = 1;
  NotificationRecordMessage record = 2;
}

message SendRecordResponse {
  bool accepted = 1;
}

message StatisticsRequest {
  string group = 1;
  string analysis = 2;
  string report_format = 3;
}

message StatisticsResponse {
  int64 total_records = 1;
  map<string, int64> counters = 2;
  string report_text = 3;
}

service StatisticsService {
  rpc SendRecord(SendRecordRequest)
      returns (SendRecordResponse);

  rpc GetStatistics(StatisticsRequest)
      returns (StatisticsResponse);
}
```

Для HTTP-логов, платежей, складских операций и других вариантов нужно определить соответствующие сообщения и поля.

Передавайте записи через **типизированные поля protobuf**. Нельзя заменять запись строкой JSON или универсальной `map<string, string>`.

Поле `counters` предназначено для агрегированных счётчиков. Для других показателей вашего варианта добавьте отдельные поля. Текст отчёта возвращается в `report_text`.

---

## 5. Реализовать RPC SendRecord

После успешного парсинга:

```text
исходная строка
      ↓
Parser
      ↓
корректна?
  /       \
нет       да
 |         |
локальная  Domain Model
ошибка         ↓
             Mapper
                ↓
           protobuf
                ↓
           SendRecord
                ↓
        statistics-service
```

На сервере protobuf-сообщение преобразуется в объект предметной области и добавляется в хранилище в памяти. Ответ `accepted = true` отправляется **после добавления записи**. Если запрос не содержит запись или она не проходит проверку, сервер должен вернуть ошибку.

Отправляйте каждую запись отдельным унарным вызовом `SendRecord`. Потоковые и пакетные RPC не требуются.

---

## 6. Реализовать RPC GetStatistics

После отправки записей `log-parser-service` запрашивает статистику у сервера.

В запросе передаются:

```text
group
analysis
report_format
```

`statistics-service` должен:

1. найти нужный `Analyzer` в `StrategyRegistry`;
2. проанализировать принятые записи;
3. найти нужный `ReportBuilder`;
4. построить текст отчёта;
5. вернуть показатели и `report_text` по gRPC.

Если указаны неизвестная группа или стратегия, сервер возвращает понятную gRPC-ошибку. Нельзя незаметно подменять выбранную реализацию другой.

При приёме записей сервер также должен проверять, что значение `group` соответствует группе индивидуального проекта.

---

## 7. Использовать Mapper

Модель предметной области и protobuf-сообщение должны быть разными типами.

Например:

```java
public class NotificationProtoMapper {
    public NotificationRecordMessage toProto(NotificationRecord record) {
        // ...
    }

    public NotificationRecord fromProto(NotificationRecordMessage message) {
        // ...
    }
}
```

На стороне парсера используется `toProto`, на стороне статистики — `fromProto`. У каждого модуля может быть свой Mapper.

`statistics-service` не должен разбирать исходные строки или повторно парсить входной файл.

---

## 8. Создать gRPC client

В `log-parser-service` создайте отдельный класс для сетевых вызовов, например:

```java
public class StatisticsGrpcClient {
    private final ManagedChannel channel;
    private final StatisticsServiceGrpc.StatisticsServiceBlockingStub stub;
    // ...
}
```

Клиент должен:

1. создавать один `ManagedChannel` на время работы;
2. использовать его для всех `SendRecord` и `GetStatistics`;
3. закрывать канал при завершении;
4. сообщать об ошибке при недоступном сервере.

Создавать новый канал для каждой строки нельзя.

---

## 9. Создать gRPC server

В `statistics-service` создайте сервер и реализацию сгенерированного gRPC-интерфейса.

Например:

```java
Server server = ServerBuilder.forPort(port)
        .addService(new StatisticsGrpcService(...))
        .build()
        .start();
```

Обработчики `sendRecord(...)` и `getStatistics(...)` должны обращаться к отдельным компонентам хранения, анализа и построения отчёта. Не помещайте всю бизнес-логику внутрь gRPC-класса.

---

## 10. Хранить состояние в statistics-service

Храните принятые записи или агрегированные показатели **в памяти**.

Например:

```text
StatisticsRepository
  └── List<NotificationRecord>
```

Также можно хранить агрегированные счётчики в `Map`.

Условия:

- `GetStatistics` использует все корректные записи, принятые сервером с момента запуска;
- повторный `GetStatistics` без новых записей не изменяет статистику;
- после перезапуска сервера накопленные данные могут исчезнуть — постоянное хранение не требуется;
- приём и чтение должны быть безопасны при нескольких gRPC-вызовах одновременно.

Для потокобезопасности можно использовать `synchronized` или подходящие concurrent-структуры.

---

## 11. Сохранить работу с ошибками

### Ошибка парсинга

Строка некорректна. `log-parser-service` сохраняет строку и причину ошибки локально, не отправляет её и продолжает читать остальные строки.

### Ошибка передачи

Строка корректна, но gRPC-сервер недоступен или вызов завершился ошибкой. Это **не ошибка парсинга**.

При сетевой ошибке выведите её причину, прекратите отправку и завершите клиент с ненулевым кодом. Автоматические повторы и очереди не требуются.

Клиент не должен считать неотправленную запись принятой. Для RPC рекомендуется задавать тайм-аут.

---

## 12. Сохранить CLI из прошлых заданий

После разделения приложения CLI-команды распределяются между модулями.

### log-parser-service

```text
--parse
--show-report
--json <path>
--report <path>
--host <host>
--port <port>
--group <name>
--analysis <name>
--report-format <name>
--help
```

При `--parse` клиент отправляет записи, вызывает `GetStatistics` и показывает отчёт. При `--show-report` локально восстанавливает ранее сериализованный отчёт без подключения к серверу.

Результат парсинга, включая ошибки, сохраняется в JSON на стороне `log-parser-service`. Текст отчёта, полученный через gRPC, сохраняется локально через Java Serialization (как `String` или как собственный сериализуемый объект отчёта).

### statistics-service

```text
--port <port>
--list-strategies
--help
```

Режим `--list-strategies` выполняется в `StatisticsMain`: показывает стратегии из `StrategyRegistry` и завершается, не запуская gRPC-сервер.

Отдельный режим запроса статистики можно добавить по желанию: для выполнения задания достаточно запроса в конце `--parse`.

---

## 13. Не связывать реализации двух модулей напрямую

Нельзя делать так:

```java
import statistics.service.StatisticsRepository;
```

в `log-parser-service`.

Нельзя передавать данные между процессами через общий файл, Java Serialization, REST или обычный вызов Java-метода.

Оба Maven-модуля используют общий исходный `.proto` для генерации Java-классов. Между запущенными процессами данные передаются только по gRPC.

Java Serialization остаётся только для **локального сохранения отчёта**, как в прежних заданиях.

---

## 14. Рекомендуемая структура проекта

```text
distributed-analyzer
├── pom.xml
├── proto
│   └── analyzer.proto
│
├── log-parser-service
│   ├── pom.xml
│   └── src/main/java/your/package
│       ├── ParserMain.java
│       ├── cli
│       ├── model
│       ├── parser
│       ├── mapper
│       │   └── ProtoMapper.java
│       ├── grpc
│       │   └── StatisticsGrpcClient.java
│       └── storage
│
└── statistics-service
    ├── pom.xml
    └── src/main/java/your/package
        ├── StatisticsMain.java
        ├── grpc
        │   └── StatisticsGrpcService.java
        ├── mapper
        ├── model
        ├── repository
        │   └── StatisticsRepository.java
        ├── annotation
        │   └── StrategyComponent.java
        ├── strategy
        │   ├── StrategyScanner.java
        │   ├── StrategyRegistry.java
        │   ├── StrategyKey.java
        │   └── StrategyType.java
        ├── analysis
        └── report
```

Названия пакетов могут отличаться. Главное — два запускаемых Maven-модуля, общий protobuf-контракт и разделение ответственности.

---

## Что нужно показать при сдаче

На защите покажите:

1. `mvn clean package` успешно собирает оба модуля и генерирует protobuf/gRPC-классы.
2. `statistics-service` запущен в одном терминале, `log-parser-service` — во втором.
3. Парсер читает небольшой файл, передаёт корректные записи по `SendRecord`; одна некорректная строка остаётся в локальном списке ошибок.
4. Клиент получает статистику через `GetStatistics` и выводит отчёт.
5. При смене `--analysis` и `--report-format` меняются выбранные стратегии и результат работы.
6. `StatisticsMain --list-strategies` показывает найденные стратегии без ручного списка.
7. При выключенном сервере клиент сообщает, что передать данные не удалось.
8. JSON и локальное сохранение/восстановление отчёта через Java Serialization продолжают работать.

Docker, Kubernetes, база данных, третий клиентский модуль, потоковые RPC и нагрузочные тесты не требуются.

---

## Что нужно уметь объяснить

1. Что такое gRPC и Protocol Buffers?
2. Зачем нужен `.proto` и генерация Java-классов?
3. Почему это два отдельных процесса?
4. Где находится Parser, а где Analyzer?
5. Какие два RPC реализованы?
6. Что такое gRPC stub и `ManagedChannel`?
7. Зачем переиспользовать канал?
8. Почему некорректные строки не отправляются?
9. Где хранится накопленная статистика?
10. Почему сервер должен учитывать многопоточность?
11. Где теперь находятся `StrategyScanner` и `StrategyRegistry`?
12. Как параметры `analysis` и `report_format` попадают от клиента на сервер?
13. Почему между сервисами нельзя использовать Java Serialization?
14. Как добавить новую стратегию после разделения приложения?

---

## Обязательные требования

1. Использовать свой индивидуальный проект с реализованными стратегиями и их автоматическим обнаружением.
2. Создать **два запускаемых Maven-модуля**: `log-parser-service` и `statistics-service`.
3. Использовать общий `.proto` и сгенерированные protobuf/gRPC-классы в обоих модулях.
4. Реализовать два RPC: `SendRecord` и `GetStatistics`.
5. Передавать типизированные protobuf-записи, а не JSON-строку в одном поле.
6. Парсить исходные строки только в `log-parser-service`.
7. Хранить и анализировать принятые записи только в `statistics-service`.
8. Использовать `Analyzer`, `ReportBuilder`, `@StrategyComponent`, автоматический поиск классов, Reflection и `StrategyRegistry` в `statistics-service`.
9. Выбирать стратегии через параметры запроса статистики и обрабатывать неизвестные имена.
10. Переиспользовать gRPC `ManagedChannel` и корректно завершать работу клиента.
11. Различать ошибки парсинга и сетевые ошибки.
12. Сохранить JSON, локальную Java Serialization и нужные CLI-режимы.
13. Не обращаться напрямую к классам реализации другого приложения и не передавать данные обходными путями.
14. Продемонстрировать работу **двух независимо запущенных процессов**.
15. Собирать оба модуля через Maven.

---

**🏷️ Метки:** #курс #практика #java #grpc #protobuf #strategy #annotations #reflection #maven #архитектура
