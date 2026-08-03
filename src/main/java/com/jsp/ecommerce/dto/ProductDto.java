package com.jsp.ecommerce.dto;

import org.springframework.web.multipart.MultipartFile;

public class ProductDto {

    private String name;
    private String description;
    private String category;
    private int stock;
    private double price;
    private MultipartFile image;

    // ✅ GETTERS

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getCategory() {
        return category;
    }

    public int getStock() {
        return stock;
    }

    public double getPrice() {
        return price;
    }

    public MultipartFile getImage() {
        return image;
    }

    // ✅ SETTERS

    public void setName(String name) {
        this.name = name;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public void setStock(int stock) {
        this.stock = stock;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public void setImage(MultipartFile image) {
        this.image = image;
    }
}