package test;

import io.grpc.Server;
import io.grpc.ServerBuilder;
import test.cli.ServerCliOptions;
import test.cli.ServerCliParser;
import test.grpc.StatisticsGrpcService;
import test.mapper.MetricProtoMapper;
import test.repository.StatisticsRepository;
import test.strategy.StrategyRegistry;
import test.strategy.StrategyScanner;

public class StatisticsMain {

    public static void main(String[] args) {
        try {
            // 1. Разбор параметров командной строки
            ServerCliOptions options = ServerCliParser.parse(args);

            if (options.isHelp()) {
                ServerCliParser.printHelp();
                return;
            }

            // 2. Автоматическое сканирование стратегий через Reflection
            StrategyRegistry registry = new StrategyRegistry();
            StrategyScanner scanner = new StrategyScanner();
            scanner.scanAndRegister(registry);

            // 3. Автономный режим вывода списка стратегий (без запуска сервера)
            if (options.isListStrategies()) {
                System.out.println(registry.getFormattedStrategyList());
                return;
            }

            // 4. Инициализация репозитория и сервиса
            StatisticsRepository repository = new StatisticsRepository();
            MetricProtoMapper mapper = new MetricProtoMapper();
            StatisticsGrpcService grpcService = new StatisticsGrpcService(repository, registry, mapper);

            // 5. Запуск gRPC сервера
            Server server = ServerBuilder.forPort(options.getPort())
                    .addService(grpcService)
                    .build()
                    .start();

            System.out.println("Сервер statistics-service успешно запущен на порту " + options.getPort());

            // Корректное завершение при SIGINT/Ctrl+C
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                System.out.println("Остановка gRPC сервера...");
                server.shutdown();
                System.out.println("Сервер остановлен.");
            }));

            // Ожидание завершения работы
            server.awaitTermination();

        } catch (IllegalArgumentException e) {
            System.err.println("Ошибка параметров: " + e.getMessage());
            System.err.println();
            ServerCliParser.printHelp();
            System.exit(1);
        } catch (Exception e) {
            System.err.println("Критическая ошибка запуска сервера: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }
}
