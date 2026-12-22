package test.grpc;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Component;
import test.config.GrpcClientProperties;
import test.mapper.MetricProtoMapper;
import test.model.MetricRecord;

import java.util.concurrent.TimeUnit;

@Component
public class StatisticsGrpcClient {

    private final ManagedChannel channel;
    private final StatisticsServiceGrpc.StatisticsServiceBlockingStub blockingStub;
    private final MetricProtoMapper mapper;
    private final long timeoutSeconds;

    public StatisticsGrpcClient(GrpcClientProperties properties,
                                MetricProtoMapper mapper) {
        this.timeoutSeconds = properties.timeoutSeconds();
        this.mapper = mapper;
        this.channel = ManagedChannelBuilder.forAddress(properties.host(), properties.port())
                .usePlaintext()
                .build();
        this.blockingStub = StatisticsServiceGrpc.newBlockingStub(channel);
    }

    public SendRecordResponse sendRecord(String group, MetricRecord record) {
        MetricRecordMessage recordMessage = mapper.toProto(record);

        SendRecordRequest request = SendRecordRequest.newBuilder()
                .setGroup(group)
                .setRecord(recordMessage)
                .build();

        return blockingStub
                .withDeadlineAfter(timeoutSeconds, TimeUnit.SECONDS)
                .sendRecord(request);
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

    @PreDestroy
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
