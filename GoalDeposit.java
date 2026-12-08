package com.example.expensetracker;

// Пополнение цели (положительная сумма) или снятие с неё (отрицательная).
// Накопленная сумма цели = сумма всех её пополнений. Так два устройства
// могут пополнять одну цель независимо, и при синхронизации ничего не теряется.
public class GoalDeposit {

    public String id;
    public String goalId;
    public double amount;
    public String comment = "";
    public long dateTime;
    public long updatedAt;
    public boolean deleted;

    public GoalDeposit(String id, String goalId, double amount, long dateTime) {
        this.id = id;
        this.goalId = goalId;
        this.amount = amount;
        this.dateTime = dateTime;
        this.updatedAt = System.currentTimeMillis();
    }
}
