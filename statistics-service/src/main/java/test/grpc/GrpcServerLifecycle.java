package test.grpc;

import io.grpc.Server;
import io.grpc.ServerBuilder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;
import test.config.GrpcServerProperties;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
public class GrpcServerLifecycle implements SmartLifecycle {

    private final GrpcServerProperties properties;
    private final StatisticsGrpcService grpcService;

    private Server server;
    private volatile boolean running;

    public GrpcServerLifecycle(GrpcServerProperties properties,
                               StatisticsGrpcService grpcService) {
        this.properties = properties;
        this.grpcService = grpcService;
    }

    @Override
    public void start() {
        try {
            server = ServerBuilder.forPort(properties.port())
                    .addService(grpcService)
                    .build()
                    .start();
            running = true;
            log.info("gRPC-сервер statistics-service запущен на порту {}", properties.port());

            Thread awaitThread = new Thread(() -> {
                try {
                    server.awaitTermination();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }, "grpc-server-await");
            awaitThread.setDaemon(false);
            awaitThread.start();
        } catch (IOException e) {
            throw new IllegalStateException("Не удалось запустить gRPC-сервер на порту " + properties.port(), e);
        }
    }

    @Override
    public void stop() {
        if (server != null) {
            log.info("Остановка gRPC-сервера statistics-service...");
            server.shutdown();
            try {
                if (!server.awaitTermination(5, TimeUnit.SECONDS)) {
                    server.shutdownNow();
                }
            } catch (InterruptedException e) {
                server.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
        running = false;
    }

    @Override
    public boolean isRunning() {
        return running;
    }
}
