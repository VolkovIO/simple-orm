package org.example.simpleorm.annotation;

import java.lang.annotation.*;

/**
 * Аннотация для пометки класса как сущности (таблицы в БД).
 * Аналогично @Entity в JPA.
 *
 * <p>RetentionPolicy.RUNTIME - аннотация должна быть доступна во время выполнения
 * через рефлексию
 * ElementType.TYPE - аннотация может применяться только к классам, интерфейсам, enum
 */
@Target(ElementType.TYPE)  // Применяется только к классам
@Retention(RetentionPolicy.RUNTIME)  // Доступна в runtime через рефлексию
public @interface Entity {
  /**
   * Имя таблицы в базе данных.
   * Если не указано, будет использовано имя класса в нижнем регистре.
   */
  String tableName() default "";
}
