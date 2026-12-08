package com.example.expensetracker;

import android.content.Context;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

// Единая точка доступа к данным (паттерн Singleton) и источник событий
// для наблюдателей (паттерн Observer, роль Subject).
// Экраны не работают с базой напрямую, только через этот класс.
// После каждого изменения данных запускается синхронизация с сервером.
public class OperationRepository {

    private static OperationRepository instance;

    private final DBHelper db;
    private final SyncManager syncManager;
    private final List<DataObserver> observers = new ArrayList<>();

    private OperationRepository(Context context) {
        db = new DBHelper(context.getApplicationContext());
        // когда синхронизация закончилась, данные могли измениться
        syncManager = new SyncManager(context, db, () -> notifyObservers());
    }

    public static synchronized OperationRepository getInstance(Context context) {
        if (instance == null) {
            instance = new OperationRepository(context);
        }
        return instance;
    }

    // ---------- подписка ----------

    public void addObserver(DataObserver observer) {
        if (!observers.contains(observer)) {
            observers.add(observer);
        }
    }

    public void removeObserver(DataObserver observer) {
        observers.remove(observer);
    }

    private void notifyObservers() {
        // копия списка, чтобы подписка/отписка во время рассылки ничего не сломала
        List<DataObserver> copy = new ArrayList<>(observers);
        for (int i = 0; i < copy.size(); i++) {
            copy.get(i).onDataChanged();
        }
    }

    // ---------- чтение ----------

    public List<Operation> getAllOperations() {
        return db.getAllOperations();
    }

    public List<Category> getCategories(int type) {
        return db.getCategories(type);
    }

    // ---------- изменение ----------

    public void addOperation(Operation operation) {
        db.addOperation(operation);
        notifyObservers();
        syncManager.sync();
    }

    public void deleteOperation(String id) {
        db.deleteOperation(id);
        notifyObservers();
        syncManager.sync();
    }

    public void addCategory(Category category) {
        db.addCategory(category);
        notifyObservers();
        syncManager.sync();
    }

    // ---------- бюджет ----------

    public List<Budget> getBudgets() {
        return db.getBudgets();
    }

    public void saveBudget(String categoryId, double amount) {
        db.saveBudget(categoryId, amount);
        notifyObservers();
        syncManager.sync();
    }

    public void deleteBudget(String id) {
        db.deleteBudget(id);
        notifyObservers();
        syncManager.sync();
    }

    // ---------- цели ----------

    public List<Goal> getGoals() {
        return db.getGoals();
    }

    public double getTotalSaved() {
        return db.getTotalSaved();
    }

    // Свободные деньги: доходы минус расходы минус то, что отложено в цели
    public double getAvailableBalance() {
        List<Operation> all = db.getAllOperations();
        double balance = 0;
        for (int i = 0; i < all.size(); i++) {
            Operation o = all.get(i);
            if (o.type == Operation.INCOME) {
                balance += o.amount;
            } else {
                balance -= o.amount;
            }
        }
        return balance - db.getTotalSaved();
    }

    public Goal getGoal(String id) {
        List<Goal> goals = db.getGoals();
        for (int i = 0; i < goals.size(); i++) {
            if (goals.get(i).id.equals(id)) {
                return goals.get(i);
            }
        }
        return null;
    }

    public List<GoalDeposit> getGoalDeposits(String goalId) {
        return db.getGoalDeposits(goalId);
    }

    public void addGoal(Goal goal) {
        db.addGoal(goal);
        notifyObservers();
        syncManager.sync();
    }

    public void deleteGoal(String id) {
        db.deleteGoal(id);
        notifyObservers();
        syncManager.sync();
    }

    // Положительная сумма пополняет цель, отрицательная снимает с неё.
    // Возвращает null, если всё прошло, или текст ошибки, если правила не позволяют.
    public String addDeposit(String goalId, double amount, String comment) {
        if (amount > 0) {
            double available = getAvailableBalance();
            if (amount > available) {
                return "Недостаточно свободных денег. Доступно: " + Ui.money(Math.max(available, 0));
            }
        } else {
            double saved = db.getGoalSaved(goalId);
            if (-amount > saved) {
                return "В цели накоплено только " + Ui.money(saved);
            }
        }

        GoalDeposit deposit = new GoalDeposit(UUID.randomUUID().toString(), goalId, amount, System.currentTimeMillis());
        deposit.comment = comment;
        db.addGoalDeposit(deposit);
        notifyObservers();
        syncManager.sync();
        return null;
    }

    // ---------- синхронизация ----------

    public void sync() {
        syncManager.sync();
    }

    public String getSyncStatus() {
        return syncManager.getStatus();
    }
}
