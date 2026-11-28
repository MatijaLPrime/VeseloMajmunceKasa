package org.example.mvc.model;

public interface Article {
    long getId();
    String getName();
    double getPrice();
    int getStockQty();
    void setStockQty(int stockQty);
    int getLowStockThreshold();
    Category getCategory();
    boolean isActive();
    boolean isLowStock();
}