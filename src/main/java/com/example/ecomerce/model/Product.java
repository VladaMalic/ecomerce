package com.example.ecomerce.model;


import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.io.Serializable;
import java.sql.Timestamp;

@Entity
@Table(name = "products")
public class Product implements Serializable {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name")
    @NotNull
    private String name;

    @Column(name = "description")
    private String description;

    @Column(name = "price")
    @NotNull
    private double price;

    @Column(name = "stock")
    @NotNull
    private int stock = 0;

    @Column(name = "category_id")
    private long category_id ;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id", insertable = false, updatable = false)
    private Category category;

    @Column(name = "manual_discount_percentage", precision = 5, scale = 2)
    private BigDecimal manualDiscountPercentage = BigDecimal.ZERO;

    @Column(name = "created_at")
    @NotNull
    private Timestamp date = new Timestamp(System.currentTimeMillis());

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public int getStock() {
        return stock;
    }

    public void setStock(int stock) {
        this.stock = stock;
    }

    public long getCategory_id() {
        return category_id;
    }

    public void setCategory_id(long category_id) {
        this.category_id = category_id;
    }

    public Category getCategory() {
        return category;
    }

    public void setCategory(Category category) {
        this.category = category;
        if (category != null) {
            this.category_id = category.getId();
        }
    }

    public BigDecimal getManualDiscountPercentage() {
        return manualDiscountPercentage;
    }

    public void setManualDiscountPercentage(BigDecimal manualDiscountPercentage) {
        this.manualDiscountPercentage = manualDiscountPercentage;
    }

    public Timestamp getDate() {
        return date;
    }

    public void setDate(Timestamp date) {
        this.date = date;
    }
}
