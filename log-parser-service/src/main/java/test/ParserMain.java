package test;

import io.grpc.StatusRuntimeException;
import test.cli.CommandLineOptions;
import test.cli.CommandLineParser;
import test.grpc.StatisticsGrpcClient;
import test.grpc.StatisticsResponse;
import test.model.InvalidLine;
import test.model.MetricRecord;
import test.model.ParsedResult;
import test.parser.MetricParser;
import test.storage.JavaReportSerializer;
import test.storage.JsonResultWriter;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class ParserMain {

    public static void main(String[] args) {
        try {
            CommandLineOptions options = CommandLineParser.parse(args);

            if (options.isHelp()) {
                CommandLineParser.printHelp();
                return;
            }

            // 1. Автономный режим отображения отчёта
            if (options.isShowReportMode()) {
                String reportText = JavaReportSerializer.deserialize(options.getReportPath());
                System.out.println(reportText);
                return;
            }

            // 2. Режим парсинга и отправки по gRPC
            if (options.isParseMode()) {
                runParseAndSend(options);
            }

        } catch (IllegalArgumentException e) {
            System.err.println("Ошибка параметров: " + e.getMessage());
            System.err.println();
            CommandLineParser.printHelp();
            System.exit(1);
        } catch (Exception e) {
            System.err.println("Критическая ошибка выполнения: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }

    private static void runParseAndSend(CommandLineOptions options) {
        List<MetricRecord> validRecords = new ArrayList<>();
        List<InvalidLine> invalidLines = new ArrayList<>();
        int lineNumber = 0;

        // Чтение строк из System.in
        try (Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8)) {
            while (scanner.hasNextLine()) {
                lineNumber++;
                String line = scanner.nextLine();

                if (line.isBlank()) {
                    continue;
                }

                try {
                    MetricRecord record = MetricParser.parse(line);
                    validRecords.add(record);
                } catch (IllegalArgumentException e) {
                    // Ошибки парсинга учитываются локально и не передаются по gRPC
                    invalidLines.add(new InvalidLine(lineNumber, line, e.getMessage()));
                }
            }
        }

        // Сохранение результатов парсинга (включая ошибки) в локальный JSON файл
        ParsedResult parsedResult = new ParsedResult(
                "Метрики приложения",
                lineNumber,
                validRecords.size(),
                invalidLines.size(),
                validRecords,
                invalidLines
        );
        new JsonResultWriter().writeToFile(parsedResult, options.getJsonPath());

        // Отправка корректных записей по gRPC и получение статистики
        try (StatisticsGrpcClient client = new StatisticsGrpcClient(options.getHost(), options.getPort())) {

            // Отправка каждой записи отдельным унарным вызовом SendRecord
            for (MetricRecord record : validRecords) {
                boolean accepted = client.sendRecord(options.getGroup(), record);
                if (!accepted) {
                    System.err.println("[Предупреждение] Сервер отклонил запись: " + record.getMetricName());
                }
            }

            // Запрос статистики и готового отчёта
            StatisticsResponse statisticsResponse = client.getStatistics(
                    options.getGroup(),
                    options.getAnalysis(),
                    options.getReportFormat()
            );

            String reportText = statisticsResponse.getReportText();

            // Локальное сохранение отчёта через Java Serialization
            JavaReportSerializer.serialize(reportText, options.getReportPath());

            // Вывод полученного отчёта в консоль
            System.out.println(reportText);

        } catch (StatusRuntimeException e) {
            // Ошибка передачи данных по сети
            System.err.println("Ошибка передачи данных по gRPC: " + e.getStatus().getDescription());
            System.err.println("Статус ошибки: " + e.getStatus().getCode());
            System.err.println("Не удалось связаться с сервером statistics-service по адресу "
                    + options.getHost() + ":" + options.getPort());
            System.exit(1);
        }
    }
}
