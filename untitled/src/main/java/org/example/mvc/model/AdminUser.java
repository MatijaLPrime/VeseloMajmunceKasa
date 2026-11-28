package org.example.mvc.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AdminUser implements User {
    private long id;
    private String username;
    private boolean active;

    @Override
    public Role getRole() {
        return Role.ADMIN;
    }

    @Override
    public boolean canManageInventory() {
        return active;
    }

    @Override
    public boolean canManageUsers() {
        return active;
    }

    @Override
    public boolean canCreateSales() {
        return active;
    }
}