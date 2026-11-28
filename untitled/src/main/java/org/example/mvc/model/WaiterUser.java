package org.example.mvc.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class WaiterUser implements User {
    private long id;
    private String username;
    private boolean active;

    @Override
    public Role getRole() {
        return Role.WAITER;
    }

    @Override
    public boolean canManageInventory() {
        return false;
    }

    @Override
    public boolean canManageUsers() {
        return false;
    }

    @Override
    public boolean canCreateSales() {
        return active;
    }
}