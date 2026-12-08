package com.example.expensetracker;

// Цель накопления (копилка)
public class Goal {

    public String id;
    public String name;
    public double target;   // сколько нужно накопить
    public int color;
    public double saved;    // сколько уже накоплено (сумма пополнений, считается в запросе)
    public long updatedAt;
    public boolean deleted;

    public Goal(String id, String name, double target, int color) {
        this.id = id;
        this.name = name;
        this.target = target;
        this.color = color;
        this.updatedAt = System.currentTimeMillis();
    }
}
