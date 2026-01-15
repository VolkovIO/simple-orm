package org.example;

import java.sql.Connection;
import java.sql.DriverManager;
import java.util.List;
import org.example.simpleorm.core.SimpleORM;
import org.example.simpleorm.entity.Car;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Демонстрационная программа для SimpleORM.
 * Показывает:
 * 1. Создание таблицы
 * 2. Сохранение объектов в БД
 * 3. Чтение объектов из БД
 * 4. Работу с данными, добавленными вручную
 */
public class App {

    private static final Logger log = LoggerFactory.getLogger(App.class);

    // Конфигурация подключения к PostgreSQL
    private static final String URL = "jdbc:postgresql://localhost:5432/simpleorm";
    private static final String USER = "postgres";
    private static final String PASSWORD = "postgres"; // Замени на свой пароль

    public static void main(String[] args) {
        log.info("=== Запуск SimpleORM демо ===");

        try (Connection connection = DriverManager.getConnection(URL, USER, PASSWORD)) {
            log.info("Успешное подключение к PostgreSQL");

            // Создаем экземпляр нашей ORM
            SimpleORM orm = new SimpleORM(connection);

            // 1. Создаем таблицу для Car (если не существует)
            log.info("\n=== 1. Создание таблицы ===");
            orm.createTable(Car.class);

            // 2. Создаем и сохраняем два автомобиля
            log.info("\n=== 2. Сохранение автомобилей ===");

            Car car1 = new Car("Toyota", "Camry", 2020, 25000.0);
            log.info("Создан автомобиль 1: {}", car1);
            orm.save(car1);
            log.info("Автомобиль 1 сохранен с ID: {}", car1.getId());

            Car car2 = new Car("Honda", "Accord", 2021, 27000.0);
            log.info("Создан автомобиль 2: {}", car2);
            orm.save(car2);
            log.info("Автомобиль 2 сохранен с ID: {}", car2.getId());

            // 3. Читаем автомобили по ID
            log.info("\n=== 3. Чтение автомобилей по ID ===");

            Car foundCar1 = orm.findById(Car.class, car1.getId());
            log.info("Найден автомобиль 1: {}", foundCar1);

            Car foundCar2 = orm.findById(Car.class, car2.getId());
            log.info("Найден автомобиль 2: {}", foundCar2);

            // 4. ПРЕДПОЛОЖИМ, что мы ВРУЧНУЮ добавили третий автомобиль в БД
            log.info("\n=== 4. Проверка вручную добавленных данных ===");
            log.info("(В этот момент добавьте вручную в БД запись: " +
                "INSERT INTO cars (brand, model, year, price) VALUES " +
                "('BMW', 'X5', 2022, 65000.0)");
            log.info("Нажмите Enter, когда добавите запись...");
            System.in.read();

            // 5. Читаем ВСЕ автомобили из БД
            log.info("\n=== 5. Чтение ВСЕХ автомобилей из БД ===");
            List<Car> allCars = orm.findAll(Car.class);

            log.info("\n=== ВСЕ АВТОМОБИЛИ В БАЗЕ ДАННЫХ ===");
            log.info("Всего автомобилей: {}", allCars.size());

            for (int i = 0; i < allCars.size(); i++) {
                Car car = allCars.get(i);
                log.info("{}. {}", i + 1, car);

                // Можно также вывести в консоль для наглядности
                System.out.printf("%d. %s%n", i + 1, car);
            }

            log.info("\n=== Демо завершено успешно! ===");

        } catch (Exception e) {
            log.error("Ошибка в демо-программе", e);
            e.printStackTrace();
        }
    }
}
