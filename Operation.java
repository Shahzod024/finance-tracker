package com.example.expensetracker;

public class Operation {

    public static final int EXPENSE = 0;
    public static final int INCOME = 1;

    public String id;            // UUID
    public int type;
    public double amount;
    public String categoryId;
    public String categoryName;  // подтягивается из таблицы categories
    public int categoryColor;
    public String comment;
    public long dateTime;        // миллисекунды

    // поля для синхронизации
    public long updatedAt;
    public boolean deleted;
    public boolean synced;

    public Operation(String id, int type, double amount, String categoryId, String comment, long dateTime) {
        this.id = id;
        this.type = type;
        this.amount = amount;
        this.categoryId = categoryId;
        this.comment = comment;
        this.dateTime = dateTime;
        this.updatedAt = System.currentTimeMillis();
        this.deleted = false;
        this.synced = false;
    }
}
