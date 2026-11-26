package test.mapper;

import test.grpc.MetricRecordMessage;
import test.model.MetricLevel;
import test.model.MetricRecord;
import test.model.MetricUnit;

/**
 * Преобразователь Protobuf-сообщений в объекты доменной модели.
 */
public class MetricProtoMapper {

    public MetricRecord fromProto(MetricRecordMessage message) {
        if (message == null) {
            throw new IllegalArgumentException("Protobuf-сообщение не может быть null");
        }

        String metricName = message.getMetricName();
        if (metricName == null || metricName.isBlank()) {
            throw new IllegalArgumentException("Имя метрики не может быть пустым");
        }

        MetricUnit unit;
        try {
            unit = MetricUnit.valueOf(message.getUnit().trim());
        } catch (Exception e) {
            throw new IllegalArgumentException("Неизвестная единица измерения: '" + message.getUnit() + "'");
        }

        MetricLevel level;
        try {
            level = MetricLevel.valueOf(message.getLevel().trim());
        } catch (Exception e) {
            throw new IllegalArgumentException("Неизвестный уровень важности: '" + message.getLevel() + "'");
        }

        return new MetricRecord(metricName, message.getValue(), unit, level);
    }
}
