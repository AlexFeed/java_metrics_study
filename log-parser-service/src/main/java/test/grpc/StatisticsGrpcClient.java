package test.grpc;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.StatusRuntimeException;
import test.mapper.MetricProtoMapper;
import test.model.MetricRecord;

import java.util.concurrent.TimeUnit;

public class StatisticsGrpcClient implements AutoCloseable {

    private final ManagedChannel channel;
    private final StatisticsServiceGrpc.StatisticsServiceBlockingStub blockingStub;
    private final MetricProtoMapper mapper;
    private final long timeoutSeconds;

    public StatisticsGrpcClient(String host, int port) {
        this(host, port, 10);
    }

    public StatisticsGrpcClient(String host, int port, long timeoutSeconds) {
        this.timeoutSeconds = timeoutSeconds;
        this.mapper = new MetricProtoMapper();

        // 1. Создание одного ManagedChannel на всё время работы
        this.channel = ManagedChannelBuilder.forAddress(host, port)
                .usePlaintext()
                .build();

        this.blockingStub = StatisticsServiceGrpc.newBlockingStub(channel);
    }

    public boolean sendRecord(String group, MetricRecord record) {
        MetricRecordMessage recordMessage = mapper.toProto(record);

        SendRecordRequest request = SendRecordRequest.newBuilder()
                .setGroup(group)
                .setRecord(recordMessage)
                .build();

        // Вызов RPC с тайм-аутом
        SendRecordResponse response = blockingStub
                .withDeadlineAfter(timeoutSeconds, TimeUnit.SECONDS)
                .sendRecord(request);

        return response.getAccepted();
    }


    public StatisticsResponse getStatistics(String group, String analysis, String reportFormat) {
        StatisticsRequest request = StatisticsRequest.newBuilder()
                .setGroup(group)
                .setAnalysis(analysis)
                .setReportFormat(reportFormat)
                .build();

        return blockingStub
                .withDeadlineAfter(timeoutSeconds, TimeUnit.SECONDS)
                .getStatistics(request);
    }

    /**
     * закрытие сетевого канала.
     */
    @Override
    public void close() {
        if (!channel.isShutdown()) {
            channel.shutdown();
            try {
                if (!channel.awaitTermination(3, TimeUnit.SECONDS)) {
                    channel.shutdownNow();
                }
            } catch (InterruptedException e) {
                channel.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
    }
}
