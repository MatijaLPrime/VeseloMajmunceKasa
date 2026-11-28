package org.example.mvc.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Category {
    private long id;
    private String name;
    private boolean active;

    @Override
    public String toString(){
        return name;
    }
}