package test.strategy;

import test.annotation.StrategyComponent;

import java.io.File;
import java.net.JarURLConnection;
import java.net.URI;
import java.net.URL;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

/**
 * Автоматический сканер classpath на чистой стандартной Java (Java SE).
 * Поддерживает как запуск из IDE (файловая система), так и запуск из собранного JAR-архива.
 * Никаких сторонних библиотек не используется.
 */
public class StrategyScanner {

    private final String packageToScan;

    public StrategyScanner() {
        this.packageToScan = "test";
    }

    public StrategyScanner(String packageToScan) {
        this.packageToScan = packageToScan;
    }

    public void scanAndRegister(StrategyRegistry registry) {
        List<Class<?>> foundClasses = scan();

        for (Class<?> clazz : foundClasses) {
            registry.register(clazz);
        }
    }

    public List<Class<?>> scan() {
        List<Class<?>> classes = new ArrayList<>();
        String path = packageToScan.replace('.', '/');
        ClassLoader classLoader = Thread.currentThread().getContextClassLoader();
        if (classLoader == null) {
            classLoader = getClass().getClassLoader();
        }

        try {
            Enumeration<URL> resources = classLoader.getResources(path);
            while (resources.hasMoreElements()) {
                URL resource = resources.nextElement();
                String protocol = resource.getProtocol();

                // 1. Для запуска из среды разработки (обычные .class файлы в каталоге)
                if ("file".equals(protocol)) {
                    URI uri = resource.toURI();
                    File directory = new File(uri);
                    if (directory.exists() && directory.isDirectory()) {
                        findAnnotatedClassesInDirectory(directory, packageToScan, classLoader, classes);
                    }
                // 2. Для запуска из упакованного JAR-архива (java -jar ...)
                } else if ("jar".equals(protocol)) {
                    JarURLConnection connection = (JarURLConnection) resource.openConnection();
                    try (JarFile jarFile = connection.getJarFile()) {
                        findAnnotatedClassesInJar(jarFile, path, classLoader, classes);
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Ошибка при сканировании classpath: " + e.getMessage());
            e.printStackTrace();
        }

        return classes;
    }

    private void findAnnotatedClassesInDirectory(File directory, String currentPackage, ClassLoader classLoader, List<Class<?>> result) {
        File[] files = directory.listFiles();
        if (files == null) {
            return;
        }

        for (File file : files) {
            if (file.isDirectory()) {
                findAnnotatedClassesInDirectory(file, currentPackage + "." + file.getName(), classLoader, result);
            } else if (file.getName().endsWith(".class")) {
                String simpleName = file.getName().substring(0, file.getName().length() - 6);
                String fullClassName = currentPackage + "." + simpleName;
                checkAndAddClass(fullClassName, classLoader, result);
            }
        }
    }

    private void findAnnotatedClassesInJar(JarFile jarFile, String packagePath, ClassLoader classLoader, List<Class<?>> result) {
        Enumeration<JarEntry> entries = jarFile.entries();
        while (entries.hasMoreElements()) {
            JarEntry entry = entries.nextElement();
            String entryName = entry.getName();

            // Проверяем, что файл находится в целевом пакете и является .class
            if (entryName.startsWith(packagePath) && entryName.endsWith(".class")) {
                String className = entryName.substring(0, entryName.length() - 6).replace('/', '.');
                checkAndAddClass(className, classLoader, result);
            }
        }
    }

    private void checkAndAddClass(String fullClassName, ClassLoader classLoader, List<Class<?>> result) {
        try {
            // initialize: false предотвращает преждевременный запуск static-блоков при сканировании
            Class<?> clazz = Class.forName(fullClassName, false, classLoader);
            if (clazz.isAnnotationPresent(StrategyComponent.class)) {
                result.add(clazz);
            }
        } catch (ClassNotFoundException | NoClassDefFoundError ignored) {
            // Пропускаем классы, которые невозможно загрузить
        }
    }
}
