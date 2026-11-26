package test.storage;

import java.io.*;

/**
 * Локальная сериализация отчёта через Java Serialization (раздел 12 ТЗ).
 */
public class JavaReportSerializer {

    public static void serialize(String reportText, String filePath) {
        File file = new File(filePath);
        File parent = file.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }

        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(file))) {
            oos.writeObject(reportText);
        } catch (IOException e) {
            throw new RuntimeException("Ошибка сохранения сериализованного отчёта в '" + filePath + "': " + e.getMessage(), e);
        }
    }

    public static String deserialize(String filePath) {
        File file = new File(filePath);
        if (!file.exists() || !file.isFile()) {
            throw new IllegalArgumentException("Файл отчёта не найден: '" + filePath + "'");
        }

        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(file))) {
            Object obj = ois.readObject();
            if (obj instanceof String reportText) {
                return reportText;
            } else {
                return String.valueOf(obj);
            }
        } catch (IOException | ClassNotFoundException e) {
            throw new RuntimeException("Ошибка чтения отчёта из файла '" + filePath + "': " + e.getMessage(), e);
        }
    }
}
