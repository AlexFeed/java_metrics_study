package test.repository;

import org.springframework.stereotype.Repository;
import test.config.DatabaseProperties;
import test.exception.DatabaseOperationException;
import test.exception.DatabaseUnavailableException;
import test.model.MetricLevel;
import test.model.MetricRecord;
import test.model.MetricUnit;

import java.net.ConnectException;
import java.net.SocketException;
import java.net.UnknownHostException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLNonTransientConnectionException;
import java.sql.SQLTimeoutException;
import java.sql.SQLTransientConnectionException;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

@Repository
public class StatisticsRepository {

    private static final String INSERT_SQL =
            "INSERT INTO metric_records (metric_name, value, unit, level) VALUES (?, ?, ?, ?) RETURNING id";

    private static final String SELECT_ALL_SQL =
            "SELECT metric_name, value, unit, level FROM metric_records ORDER BY id ASC";

    private final DatabaseProperties properties;

    public StatisticsRepository(DatabaseProperties properties) {
        this.properties = properties;
    }

    public long save(MetricRecord record) {
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(INSERT_SQL)) {

            statement.setQueryTimeout(properties.queryTimeoutSeconds());
            statement.setString(1, record.getMetricName());
            statement.setDouble(2, record.getValue());
            statement.setString(3, record.getUnit().name());
            statement.setString(4, record.getLevel().name());

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return resultSet.getLong(1);
                }
                throw new DatabaseOperationException("База данных не вернула идентификатор сохранённой записи", null);
            }
        } catch (SQLException e) {
            throw translateSqlException("Не удалось сохранить запись метрики", e);
        }
    }

    public List<MetricRecord> findAll() {
        List<MetricRecord> records = new ArrayList<>();

        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(SELECT_ALL_SQL)) {

            statement.setQueryTimeout(properties.queryTimeoutSeconds());

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    String metricName = resultSet.getString("metric_name");
                    double value = resultSet.getDouble("value");
                    MetricUnit unit = MetricUnit.valueOf(resultSet.getString("unit"));
                    MetricLevel level = MetricLevel.valueOf(resultSet.getString("level"));
                    records.add(new MetricRecord(metricName, value, unit, level));
                }
            }
            return records;
        } catch (SQLException e) {
            throw translateSqlException("Не удалось прочитать записи метрик", e);
        } catch (IllegalArgumentException e) {
            throw new DatabaseOperationException("В базе данных обнаружены некорректные значения enum", e);
        }
    }

    private Connection openConnection() throws SQLException {
        Properties jdbcProps = new Properties();
        jdbcProps.setProperty("user", properties.username());
        jdbcProps.setProperty("password", properties.password());
        jdbcProps.setProperty("connectTimeout", String.valueOf(properties.connectTimeoutSeconds()));
        jdbcProps.setProperty("socketTimeout", String.valueOf(properties.socketTimeoutSeconds()));
        jdbcProps.setProperty("loginTimeout", String.valueOf(properties.connectTimeoutSeconds()));
        return DriverManager.getConnection(properties.url(), jdbcProps);
    }

    private RuntimeException translateSqlException(String action, SQLException e) {
        if (isConnectionFailure(e)) {
            return new DatabaseUnavailableException("База данных PostgreSQL недоступна", e);
        }
        return new DatabaseOperationException(action + ": ошибка SQL-операции", e);
    }

    private boolean isConnectionFailure(SQLException e) {
        if (e instanceof SQLTransientConnectionException
                || e instanceof SQLNonTransientConnectionException
                || e instanceof SQLTimeoutException) {
            return true;
        }

        String sqlState = e.getSQLState();
        if (sqlState != null && (sqlState.startsWith("08") || sqlState.startsWith("57P"))) {
            return true;
        }

        Throwable cause = e.getCause();
        while (cause != null) {
            if (cause instanceof ConnectException
                    || cause instanceof SocketException
                    || cause instanceof UnknownHostException) {
                return true;
            }
            cause = cause.getCause();
        }
        return false;
    }
}
