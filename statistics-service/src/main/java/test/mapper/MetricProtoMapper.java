package test.mapper;

import org.springframework.stereotype.Component;
import test.exception.InvalidRecordException;
import test.grpc.MetricRecordMessage;
import test.model.MetricLevel;
import test.model.MetricRecord;
import test.model.MetricUnit;

@Component
public class MetricProtoMapper {

    public MetricRecord fromProto(MetricRecordMessage message) {
        if (message == null) {
            throw new InvalidRecordException("Protobuf-сообщение не может быть null");
        }

        String metricName = message.getMetricName();
        if (metricName == null || metricName.isBlank()) {
            throw new InvalidRecordException("Имя метрики не может быть пустым");
        }
        if (metricName.trim().length() > 255) {
            throw new InvalidRecordException("Имя метрики не должно превышать 255 символов");
        }

        double value = message.getValue();
        if (!Double.isFinite(value)) {
            throw new InvalidRecordException("Значение метрики должно быть конечным числом");
        }

        MetricUnit unit;
        try {
            unit = MetricUnit.valueOf(message.getUnit().trim());
        } catch (Exception e) {
            throw new InvalidRecordException("Неизвестная единица измерения: '" + message.getUnit() + "'");
        }

        MetricLevel level;
        try {
            level = MetricLevel.valueOf(message.getLevel().trim());
        } catch (Exception e) {
            throw new InvalidRecordException("Неизвестный уровень важности: '" + message.getLevel() + "'");
        }

        return new MetricRecord(metricName.trim(), value, unit, level);
    }
}
