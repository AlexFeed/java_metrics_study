package test.repository;

import test.model.MetricRecord;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Потокобезопасное хранилище принятых метрик в оперативной памяти.
 */
public class StatisticsRepository {
    private final List<MetricRecord> records = Collections.synchronizedList(new ArrayList<>());

    /**
     * Добавление новой валидной записи метрики.
     */
    public void add(MetricRecord record) {
        if (record == null) {
            throw new IllegalArgumentException("Запись метрики не может быть null");
        }
        records.add(record);
    }

    /**
     * Получение копии всех накопленных метрик с момента запуска.
     */
    public List<MetricRecord> getAll() {
        synchronized (records) {
            return new ArrayList<>(records);
        }
    }

    /**
     * Текущее количество сохраненных записей.
     */
    public int size() {
        return records.size();
    }

    /**
     * Очистка хранилища (при необходимости).
     */
    public void clear() {
        records.clear();
    }
}
