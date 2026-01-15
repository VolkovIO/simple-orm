package org.example.simpleorm.entity;

import org.example.simpleorm.annotation.Entity;
import org.example.simpleorm.annotation.Column;

/**
 * Класс-сущность, представляющий автомобиль.
 * Соответствует таблице 'cars' в базе данных.
 *
 * <p>Используем аннотации для описания маппинга:
 * - @Entity - указывает, что это сущность БД
 * - @Column - маппит поле на колонку таблицы
 */
@Entity(tableName = "cars")  // Указываем имя таблицы в БД
public class Car {

  /**
   * Поле id - первичный ключ.
   * isId = true - указывает, что это первичный ключ
   * name = "id" - имя колонки в БД
   */
  @Column(name = "id", isId = true)
  private Long id;

  @Column(name = "brand")  // Колонка 'brand' в таблице
  private String brand;

  @Column(name = "model")  // Колонка 'model'
  private String model;

  @Column(name = "year")  // Колонка 'year'
  private Integer year;

  @Column(name = "price")  // Колонка 'price'
  private Double price;

  // Конструкторы
  public Car() {
    // Обязателен пустой конструктор для рефлексии
  }

  public Car(String brand, String model, Integer year, Double price) {
    this.brand = brand;
    this.model = model;
    this.year = year;
    this.price = price;
  }

  // Геттеры и сеттеры (обязательны для работы рефлексии)
  public Long getId() { return id; }
  public void setId(Long id) { this.id = id; }

  public String getBrand() { return brand; }
  public void setBrand(String brand) { this.brand = brand; }

  public String getModel() { return model; }
  public void setModel(String model) { this.model = model; }

  public Integer getYear() { return year; }
  public void setYear(Integer year) { this.year = year; }

  public Double getPrice() { return price; }
  public void setPrice(Double price) { this.price = price; }

  @Override
  public String toString() {
    return String.format("Car{id=%d, brand='%s', model='%s', year=%d, price=%.2f}",
        id, brand, model, year, price);
  }
}
