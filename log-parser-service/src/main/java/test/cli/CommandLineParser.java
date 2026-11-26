package test.cli;

public class CommandLineParser {

    public static final String DEFAULT_HOST = "localhost";
    public static final int DEFAULT_PORT = 50051;

    public static CommandLineOptions parse(String[] args) {
        boolean parseMode = false;
        boolean showReportMode = false;
        boolean help = false;

        String jsonPath = null;
        String reportPath = null;
        String host = DEFAULT_HOST;
        int port = DEFAULT_PORT;
        String group = null;
        String analysis = null;
        String reportFormat = null;

        int i = 0;
        while (i < args.length) {
            String arg = args[i];

            switch (arg) {
                case "--help":
                    help = true;
                    break;
                case "--parse":
                    parseMode = true;
                    break;
                case "--show-report":
                    showReportMode = true;
                    break;
                case "--group":
                    if (i + 1 >= args.length || args[i + 1].startsWith("--")) {
                        throw new IllegalArgumentException("После параметра --group не указано имя группы.");
                    }
                    group = args[++i];
                    break;
                case "--analysis":
                    if (i + 1 >= args.length || args[i + 1].startsWith("--")) {
                        throw new IllegalArgumentException("После параметра --analysis не указано имя стратегии анализа.");
                    }
                    analysis = args[++i];
                    break;
                case "--report-format":
                    if (i + 1 >= args.length || args[i + 1].startsWith("--")) {
                        throw new IllegalArgumentException("После параметра --report-format не указано имя формата отчёта.");
                    }
                    reportFormat = args[++i];
                    break;
                case "--json":
                    if (i + 1 >= args.length || args[i + 1].startsWith("--")) {
                        throw new IllegalArgumentException("После параметра --json не указан путь к файлу.");
                    }
                    jsonPath = args[++i];
                    break;
                case "--report":
                    if (i + 1 >= args.length || args[i + 1].startsWith("--")) {
                        throw new IllegalArgumentException("После параметра --report не указан путь к файлу.");
                    }
                    reportPath = args[++i];
                    break;
                case "--host":
                    if (i + 1 >= args.length || args[i + 1].startsWith("--")) {
                        throw new IllegalArgumentException("После параметра --host не указан хост сервера.");
                    }
                    host = args[++i];
                    break;
                case "--port":
                    if (i + 1 >= args.length || args[i + 1].startsWith("--")) {
                        throw new IllegalArgumentException("После параметра --port не указан порт сервера.");
                    }
                    try {
                        port = Integer.parseInt(args[++i]);
                    } catch (NumberFormatException e) {
                        throw new IllegalArgumentException("Номер порта должен быть числом: '" + args[i] + "'");
                    }
                    break;
                default:
                    throw new IllegalArgumentException("Неизвестный параметр: " + arg);
            }
            i++;
        }

        if (help) {
            return new CommandLineOptions(false, false, true, null, null, host, port, null, null, null);
        }

        if (!parseMode && !showReportMode) {
            throw new IllegalArgumentException("Не указан режим запуска (--parse или --show-report).");
        }

        if (parseMode && showReportMode) {
            throw new IllegalArgumentException("Нельзя одновременно указывать режимы --parse и --show-report.");
        }

        if (parseMode) {
            if (group == null || group.isBlank()) {
                throw new IllegalArgumentException("Для режима --parse обязательно укажите целевую группу: --group <name>");
            }
            if (analysis == null || analysis.isBlank()) {
                throw new IllegalArgumentException("Для режима --parse обязательно укажите стратегию анализа: --analysis <name>");
            }
            if (reportFormat == null || reportFormat.isBlank()) {
                throw new IllegalArgumentException("Для режима --parse обязательно укажите формат отчёта: --report-format <name>");
            }
            if (jsonPath == null || jsonPath.isBlank()) {
                throw new IllegalArgumentException("Для режима --parse обязательно укажите путь к JSON-файлу: --json <file>");
            }
            if (reportPath == null || reportPath.isBlank()) {
                throw new IllegalArgumentException("Для режима --parse обязательно укажите путь к файлу отчёта: --report <file>");
            }
        }

        if (showReportMode) {
            if (reportPath == null || reportPath.isBlank()) {
                throw new IllegalArgumentException("Для режима --show-report укажите файл отчёта: --report <file.ser>");
            }
        }

        return new CommandLineOptions(
                parseMode,
                showReportMode,
                false,
                jsonPath,
                reportPath,
                host,
                port,
                group,
                analysis,
                reportFormat
        );
    }

    public static void printHelp() {
        System.out.println("Сервис парсинга и отправки логов (log-parser-service)");
        System.out.println();
        System.out.println("Использование:");
        System.out.println("  1. Парсинг и отправка метрик на statistics-service:");
        System.out.println("     java -jar log-parser-service.jar --parse --group metrics --analysis basic \\");
        System.out.println("          --report-format standard --json parsed-result.json --report report.ser < input.txt");
        System.out.println();
        System.out.println("  2. Автономный просмотр сохранённого отчёта:");
        System.out.println("     java -jar log-parser-service.jar --show-report --report report.ser");
        System.out.println();
        System.out.println("Параметры:");
        System.out.println("  --parse                  прочитать входной поток, отправить по gRPC и вывести отчёт");
        System.out.println("  --show-report            показать ранее сохранённый отчёт без сервера");
        System.out.println("  --group <name>           группа проекта (например: metrics)");
        System.out.println("  --analysis <name>        стратегия анализа (basic, detailed)");
        System.out.println("  --report-format <name>   формат отчёта (standard, detailed)");
        System.out.println("  --json <file>            путь для сохранения JSON с результатами парсинга");
        System.out.println("  --report <file>          путь для сохранения/чтения сериализованного отчёта (.ser)");
        System.out.println("  --host <host>            хост gRPC-сервера (по умолчанию: localhost)");
        System.out.println("  --port <port>            порт gRPC-сервера (по умолчанию: 50051)");
        System.out.println("  --help                   показать эту справку");
    }
}
