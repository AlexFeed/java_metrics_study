package test.cli;

public class ServerCliParser {

    public static final int DEFAULT_PORT = 50051;

    public static ServerCliOptions parse(String[] args) {
        int port = DEFAULT_PORT;
        boolean listStrategies = false;
        boolean help = false;

        int i = 0;
        while (i < args.length) {
            String arg = args[i];
            switch (arg) {
                case "--help":
                    help = true;
                    break;
                case "--list-strategies":
                    listStrategies = true;
                    break;
                case "--port":
                    if (i + 1 >= args.length || args[i + 1].startsWith("--")) {
                        throw new IllegalArgumentException("После параметра --port не указан номер порта.");
                    }
                    try {
                        port = Integer.parseInt(args[++i]);
                        if (port < 1024 || port > 65535) {
                            throw new IllegalArgumentException("Порт должен быть в диапазоне от 1024 до 65535: " + port);
                        }
                    } catch (NumberFormatException e) {
                        throw new IllegalArgumentException("Номер порта должен быть целым числом: '" + args[i] + "'");
                    }
                    break;
                default:
                    throw new IllegalArgumentException("Неизвестный параметр сервера: " + arg);
            }
            i++;
        }

        return new ServerCliOptions(port, listStrategies, help);
    }

    public static void printHelp() {
        System.out.println("Сервер статистики (statistics-service)");
        System.out.println();
        System.out.println("Использование:");
        System.out.println("  java -jar statistics-service.jar [параметры]");
        System.out.println();
        System.out.println("Параметры:");
        System.out.println("  --port <port>          порт для запуска gRPC-сервера (по умолчанию: 50051)");
        System.out.println("  --list-strategies      показать список зарегистрированных стратегий и выйти");
        System.out.println("  --help                 показать эту справку");
    }
}
