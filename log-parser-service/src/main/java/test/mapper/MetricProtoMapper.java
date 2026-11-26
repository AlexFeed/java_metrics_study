package test.mapper;

import test.grpc.MetricRecordMessage;
import test.model.MetricRecord;

/**
 * Преобразователь доменных объектов MetricRecord в Protobuf-сообщения MetricRecordMessage.
 */
public class MetricProtoMapper {

    public MetricRecordMessage toProto(MetricRecord record) {
        if (record == null) {
            throw new IllegalArgumentException("Запись метрики не может быть null");
        }

        return MetricRecordMessage.newBuilder()
                .setMetricName(record.getMetricName())
                .setValue(record.getValue())
                .setUnit(record.getUnit().name())
                .setLevel(record.getLevel().name())
                .build();
    }
}
