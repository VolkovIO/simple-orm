package org.example.simpleorm.core;

import java.lang.reflect.Field;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import org.example.simpleorm.annotation.Column;
import org.example.simpleorm.annotation.Entity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Простая реализация ORM. Основные возможности: 1. Сохранение объектов в БД (INSERT) 2. Поиск по ID
 * (SELECT) 3. Поиск всех записей (SELECT * )
 */
public class SimpleORM {

  private static final Logger log = LoggerFactory.getLogger(SimpleORM.class);

  private final Connection connection;

  /**
   * Конструктор принимает готовое соединение с БД.
   *
   * @param connection активное соединение с базой данных
   */
  public SimpleORM(Connection connection) {
    this.connection = connection;
    log.info("SimpleORM инициализирован с соединением: {}", connection);
  }

  /**
   * Сохраняет объект в базу данных. Если у объекта id == null, выполняется INSERT. Если id != null,
   * можно было бы сделать UPDATE (здесь упрощенно).
   *
   * @param entity объект для сохранения
   * @param <T>    тип сущности
   * @throws Exception если что-то пошло не так
   */
  public <T> void save(T entity) throws Exception {
    // Получаем класс объекта через рефлексию
    Class<?> clazz = entity.getClass();
    log.debug("Сохранение объекта класса: {}", clazz.getSimpleName());

    // Проверяем, что класс помечен как @Entity
    if (!clazz.isAnnotationPresent(Entity.class)) {
      throw new RuntimeException("Класс " + clazz.getName() + " не является сущностью (@Entity)");
    }

    // Получаем аннотацию @Entity для имени таблицы
    Entity entityAnnotation = clazz.getAnnotation(Entity.class);
    String tableName = entityAnnotation.tableName().isEmpty() ?
        clazz.getSimpleName().toLowerCase() : entityAnnotation.tableName();
    log.debug("Имя таблицы: {}", tableName);

    // Собираем информацию о полях
    List<String> columnNames = new ArrayList<>();
    List<Object> values = new ArrayList<>();
    String idColumnName = null;
    Object idValue = null;

    // Проходим по всем полям класса через рефлексию
    for (Field field : clazz.getDeclaredFields()) {
      // Проверяем, есть ли у поля аннотация @Column
      if (field.isAnnotationPresent(Column.class)) {
        // Делаем приватное поле доступным для чтения/записи
        field.setAccessible(true);

        Column column = field.getAnnotation(Column.class);
        // Определяем имя колонки: если в аннотации не указано, используем имя поля
        String columnName = column.name().isEmpty() ?
            field.getName() : column.name();

        // Получаем значение поля из объекта
        Object value = field.get(entity);

        // Проверяем, является ли поле первичным ключом
        if (column.isId()) {
          idColumnName = columnName;
          idValue = value;
          log.debug("Найдено поле ID: {} = {}", columnName, value);

          // Если ID null - значит это новая запись, пропускаем для INSERT
          if (idValue == null) {
            log.debug("ID null - новая запись, будет сгенерирован БД");
            continue;
          }
        }

        // Добавляем колонку и значение в списки
        columnNames.add(columnName);
        values.add(value);
        log.debug("Добавлено поле: {} = {}", columnName, value);
      }
    }

    // Генерируем SQL запрос для INSERT
    StringBuilder sqlBuilder = new StringBuilder();

    if (idValue == null) {
      // INSERT запрос для новой записи
      sqlBuilder.append("INSERT INTO ").append(tableName).append(" (");

      // Добавляем имена колонок
      for (int i = 0; i < columnNames.size(); i++) {
        sqlBuilder.append(columnNames.get(i));
        if (i < columnNames.size() - 1) {
          sqlBuilder.append(", ");
        }
      }

      sqlBuilder.append(") VALUES (");

      // Добавляем плейсхолдеры '?' для PreparedStatement
      for (int i = 0; i < values.size(); i++) {
        sqlBuilder.append("?");
        if (i < values.size() - 1) {
          sqlBuilder.append(", ");
        }
      }

      sqlBuilder.append(")");
    } else {
      // UPDATE (здесь упрощенно, можно расширить)
      throw new UnsupportedOperationException("UPDATE пока не реализован");
    }

    String sql = sqlBuilder.toString();
    log.info("Выполнение SQL: {}", sql);

    // Выполняем запрос с использованием PreparedStatement для безопасности
    try (PreparedStatement stmt = connection.prepareStatement(
        sql, Statement.RETURN_GENERATED_KEYS)) {

      // Устанавливаем значения параметров
      for (int i = 0; i < values.size(); i++) {
        stmt.setObject(i + 1, values.get(i));
        log.debug("Параметр {}: {}", i + 1, values.get(i));
      }

      // Выполняем запрос
      int affectedRows = stmt.executeUpdate();
      log.info("Затронуто строк: {}", affectedRows);

      // Если это была новая запись (INSERT), получаем сгенерированный ID
      if (idValue == null) {
        try (ResultSet generatedKeys = stmt.getGeneratedKeys()) {
          if (generatedKeys.next()) {
            Long generatedId = generatedKeys.getLong(1);
            log.info("Сгенерирован ID: {}", generatedId);

            // Устанавливаем сгенерированный ID обратно в объект
            for (Field field : clazz.getDeclaredFields()) {
              if (field.isAnnotationPresent(Column.class) &&
                  field.getAnnotation(Column.class).isId()) {
                field.setAccessible(true);
                field.set(entity, generatedId);
                log.debug("ID {} установлен в объект", generatedId);
                break;
              }
            }
          }
        }
      }
    }
  }

  /**
   * Находит сущность по ID.
   *
   * @param clazz класс сущности
   * @param id    идентификатор
   * @param <T>   тип сущности
   * @return найденная сущность или null
   * @throws Exception если что-то пошло не так
   */
  public <T> T findById(Class<T> clazz, Long id) throws Exception {
    log.debug("Поиск {} с ID: {}", clazz.getSimpleName(), id);

    // Проверяем, что класс помечен как @Entity
    if (!clazz.isAnnotationPresent(Entity.class)) {
      throw new RuntimeException("Класс " + clazz.getName() + " не является сущностью");
    }

    // Получаем имя таблицы
    Entity entityAnnotation = clazz.getAnnotation(Entity.class);
    String tableName = entityAnnotation.tableName().isEmpty() ?
        clazz.getSimpleName().toLowerCase() : entityAnnotation.tableName();

    // Находим поле с ID
    String idColumnName = null;
    for (Field field : clazz.getDeclaredFields()) {
      if (field.isAnnotationPresent(Column.class)) {
        Column column = field.getAnnotation(Column.class);
        if (column.isId()) {
          idColumnName = column.name().isEmpty() ?
              field.getName() : column.name();
          break;
        }
      }
    }

    if (idColumnName == null) {
      throw new RuntimeException(
          "В классе " + clazz.getName() + " не найдено поле с @Column(isId = true)");
    }

    // Создаем SQL запрос
    String sql = "SELECT * FROM " + tableName + " WHERE " + idColumnName + " = ?";
    log.info("Выполнение SQL: {} с параметром: {}", sql, id);

    try (PreparedStatement stmt = connection.prepareStatement(sql)) {
      stmt.setLong(1, id);

      try (ResultSet rs = stmt.executeQuery()) {
        if (rs.next()) {
          // Создаем новый экземпляр объекта через рефлексию
          T entity = clazz.getDeclaredConstructor().newInstance();
          log.debug("Создан новый экземпляр: {}", entity);

          // Заполняем поля из ResultSet
          for (Field field : clazz.getDeclaredFields()) {
            if (field.isAnnotationPresent(Column.class)) {
              field.setAccessible(true);
              Column column = field.getAnnotation(Column.class);

              String columnName = column.name().isEmpty() ?
                  field.getName() : column.name();

              Object value = rs.getObject(columnName);
              field.set(entity, value);
              log.debug("Установлено поле {} = {}", columnName, value);
            }
          }

          log.info("Найдена сущность: {}", entity);
          return entity;
        } else {
          log.info("Сущность с ID {} не найдена", id);
          return null;
        }
      }
    }
  }

  /**
   * Находит ВСЕ записи из таблицы, соответствующей сущности.
   *
   * @param clazz класс сущности
   * @param <T>   тип сущности
   * @return список всех сущностей
   * @throws Exception если что-то пошло не так
   */
  public <T> List<T> findAll(Class<T> clazz) throws Exception {
    log.debug("Поиск всех записей для {}", clazz.getSimpleName());

    // Проверяем, что класс помечен как @Entity
    if (!clazz.isAnnotationPresent(Entity.class)) {
      throw new RuntimeException("Класс " + clazz.getName() + " не является сущностью");
    }

    // Получаем имя таблицы
    Entity entityAnnotation = clazz.getAnnotation(Entity.class);
    String tableName = entityAnnotation.tableName().isEmpty() ?
        clazz.getSimpleName().toLowerCase() : entityAnnotation.tableName();

    // Создаем SQL запрос
    String sql = "SELECT * FROM " + tableName;
    log.info("Выполнение SQL: {}", sql);

    List<T> results = new ArrayList<>();

    try (PreparedStatement stmt = connection.prepareStatement(sql);
        ResultSet rs = stmt.executeQuery()) {

      // Для каждой строки в ResultSet
      while (rs.next()) {
        // Создаем новый экземпляр объекта
        T entity = clazz.getDeclaredConstructor().newInstance();

        // Заполняем поля из ResultSet
        for (Field field : clazz.getDeclaredFields()) {
          if (field.isAnnotationPresent(Column.class)) {
            field.setAccessible(true);
            Column column = field.getAnnotation(Column.class);

            String columnName = column.name().isEmpty() ?
                field.getName() : column.name();

            Object value = rs.getObject(columnName);
            field.set(entity, value);
          }
        }

        results.add(entity);
        log.debug("Добавлена сущность в результат: {}", entity);
      }
    }

    log.info("Найдено {} записей", results.size());
    return results;
  }

  /**
   * Создает таблицу для сущности (если не существует). Упрощенная версия - только для
   * демонстрации.
   */
  public <T> void createTable(Class<T> clazz) throws Exception {
    if (!clazz.isAnnotationPresent(Entity.class)) {
      throw new RuntimeException("Класс не является сущностью");
    }

    Entity entityAnnotation = clazz.getAnnotation(Entity.class);
    String tableName = entityAnnotation.tableName().isEmpty() ?
        clazz.getSimpleName().toLowerCase() : entityAnnotation.tableName();

    StringBuilder sqlBuilder = new StringBuilder();
    sqlBuilder.append("CREATE TABLE IF NOT EXISTS ").append(tableName).append(" (");

    List<String> columns = new ArrayList<>();

    for (Field field : clazz.getDeclaredFields()) {
      if (field.isAnnotationPresent(Column.class)) {
        Column column = field.getAnnotation(Column.class);
        String columnName = column.name().isEmpty() ?
            field.getName() : column.name();

        String columnDef;
        if (column.isId()) {
          columnDef = columnName + " BIGSERIAL PRIMARY KEY";
        } else if (field.getType() == String.class) {
          columnDef = columnName + " VARCHAR(255)";
        } else if (field.getType() == Integer.class || field.getType() == int.class) {
          columnDef = columnName + " INTEGER";
        } else if (field.getType() == Double.class || field.getType() == double.class) {
          columnDef = columnName + " DOUBLE PRECISION";
        } else if (field.getType() == Long.class || field.getType() == long.class) {
          columnDef = columnName + " BIGINT";
        } else {
          columnDef = columnName + " TEXT";
        }

        columns.add(columnDef);
      }
    }

    sqlBuilder.append(String.join(", ", columns));
    sqlBuilder.append(")");

    String sql = sqlBuilder.toString();
    log.info("Создание таблицы: {}", sql);

    try (Statement stmt = connection.createStatement()) {
      stmt.execute(sql);
      log.info("Таблица '{}' создана или уже существует", tableName);
    }
  }
}
