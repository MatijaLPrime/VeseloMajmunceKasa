package org.example.mvc.model;

public interface User {
    long getId();
    String getUsername();
    Role getRole();
    boolean isActive();
    boolean canManageInventory();
    boolean canManageUsers();
    boolean canCreateSales();
}