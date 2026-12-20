package org.example.mvc.model;

public interface Article {
    long getId();
    String getName();
    double getPrice();
    int getStockQty();
    void setStockQty(int stockQty);
    int getLowStockThreshold();
    String getImagePath();
    void setImagePath(String imagePath);
    Category getCategory();
    boolean isActive();
    boolean isLowStock();
}
