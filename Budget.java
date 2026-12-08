package com.example.expensetracker;

// Лимит расходов на месяц для одной категории
public class Budget {

    public String id;
    public String categoryId;
    public String categoryName;  // подтягивается из таблицы categories
    public int categoryColor;
    public double amount;
    public long updatedAt;
    public boolean deleted;

    public Budget(String id, String categoryId, double amount) {
        this.id = id;
        this.categoryId = categoryId;
        this.amount = amount;
    }

    // id зависит только от категории. На любом устройстве лимит одной категории
    // получит один и тот же id, поэтому при синхронизации лимиты не задваиваются.
    public static String idFor(String categoryId) {
        return "budget_" + categoryId;
    }
}
