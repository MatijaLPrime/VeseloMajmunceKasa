package org.example;

import org.example.config.DatabaseConfig;

//TIP To <b>Run</b> code, press <shortcut actionId="Run"/> or
// click the <icon src="AllIcons.Actions.Execute"/> icon in the gutter.
public class Main {
    public static void main(String[] args) {
        DatabaseConfig.initializeDatabase();
        System.out.println("SQLite database initialized successfully!");
    }
}
