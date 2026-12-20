package org.example.mvc.model;

public class Member {
    private final long id;
    private final String name;
    private final String roleLabel;
    private final boolean active;

    public Member(long id, String name, String roleLabel, boolean active) {
        this.id = id;
        this.name = name;
        this.roleLabel = roleLabel;
        this.active = active;
    }

    public long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getRoleLabel() {
        return roleLabel;
    }

    public boolean isActive() {
        return active;
    }
}
