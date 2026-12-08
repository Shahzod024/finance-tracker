package com.example.expensetracker;

public class Category {

    public String id;
    public String name;
    public int color;
    public int type; // Operation.EXPENSE или Operation.INCOME

    // поля для синхронизации
    public long updatedAt;
    public boolean deleted;

    public Category(String id, String name, int color, int type) {
        this.id = id;
        this.name = name;
        this.color = color;
        this.type = type;
    }
}
