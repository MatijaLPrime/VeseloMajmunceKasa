package org.example.mvc.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Drink implements Article {
    private long id;
    private String name;
    private double price;
    private int stockQty;
    private int lowStockThreshold;
    private String imagePath;
    private Category category;
    private Integer volumeMl;
    private boolean alcoholic;
    private boolean active;

    @Override
    public boolean isLowStock() {
        return stockQty <= lowStockThreshold;
    }
}
