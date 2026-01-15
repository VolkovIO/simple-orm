package org.example.simpleorm.annotation;

import java.lang.annotation.*;

/**
 * Аннотация для пометки поля как колонки в таблице.
 * Аналогично @Column в JPA.
 */
@Target(ElementType.FIELD)  // Применяется только к полям
@Retention(RetentionPolicy.RUNTIME)  // Доступна в runtime
public @interface Column {
  /**
   * Имя колонки в таблице.
   * Если не указано, будет использовано имя поля.
   */
  String name() default "";

  /**
   * Является ли поле первичным ключом.
   * По умолчанию false.
   */
  boolean isId() default false;
}
