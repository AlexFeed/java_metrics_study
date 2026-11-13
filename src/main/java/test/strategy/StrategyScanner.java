package test.strategy;

import test.annotation.StrategyComponent;

import java.io.File;
import java.net.URI;
import java.net.URL;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;

public class StrategyScanner {

    private final String packageToScan;

    // По умолчанию сканируем наш корневой пакет "test"
    public StrategyScanner() {
        this.packageToScan = "test";
    }

    public StrategyScanner(String packageToScan) {
        this.packageToScan = packageToScan;
    }

    /**
     * Автоматически находит все классы с аннотацией @StrategyComponent
     * и регистрирует их в переданном реестре.
     */
    public void scanAndRegister(StrategyRegistry registry) {
        List<Class<?>> foundClasses = scan();

        for (Class<?> clazz : foundClasses) {
            registry.register(clazz);
        }
    }

    public List<Class<?>> scan() {
        List<Class<?>> classes = new ArrayList<>();
        // Преобразуем имя пакета "com.example.strategies" в путь к ресурсу "com/example/strategies"
        String path = packageToScan.replace('.', '/');
        ClassLoader classLoader = Thread.currentThread().getContextClassLoader();
        if (classLoader == null) {
            classLoader = getClass().getClassLoader();
        }

        try {
            Enumeration<URL> resources = classLoader.getResources(path);
            while (resources.hasMoreElements()) {
                URL resource = resources.nextElement();

                // Обрабатываем ресурсы файловой системы
                if ("file".equals(resource.getProtocol())) {
                    URI uri = resource.toURI();
                    File directory = new File(uri);
                    if (directory.exists() && directory.isDirectory()) {
                        findAnnotatedClasses(directory, packageToScan, classLoader, classes);
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        return classes;
    }

    private void findAnnotatedClasses(File directory, String currentPackage, ClassLoader classLoader, List<Class<?>> result) {
        File[] files = directory.listFiles();
        if (files == null) {
            return;
        }

        for (File file : files) {
            if (file.isDirectory()) {
                // Рекурсивно спускаемся во вложенные подпакеты
                findAnnotatedClasses(file, currentPackage + "." + file.getName(), classLoader, result);
            } else if (file.getName().endsWith(".class")) {
                // Отрезаем суффикс ".class" (6 символов)
                String simpleName = file.getName().substring(0, file.getName().length() - 6);
                String fullClassName = currentPackage + "." + simpleName;

                try {
                    // initialize: false предотвращает преждевременный запуск static-блоков при сканировании
                    Class<?> clazz = Class.forName(fullClassName, false, classLoader);

                    // Проверка наличия аннотации средствами Reflection API
                    if (clazz.isAnnotationPresent(StrategyComponent.class)) {
                        result.add(clazz);
                    }
                } catch (ClassNotFoundException | NoClassDefFoundError ignored) {
                    // Игнорируем классы, которые не удается загрузить
                }
            }
        }
    }
}
