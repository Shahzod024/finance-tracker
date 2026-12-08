package com.example.expensetracker;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.graphics.Color;

import java.util.ArrayList;
import java.util.List;

public class DBHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "finance.db";
    private static final int DB_VERSION = 4;

    public DBHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE categories (" +
                "id TEXT PRIMARY KEY, " +
                "name TEXT, " +
                "color INTEGER, " +
                "type INTEGER, " +
                "updated_at INTEGER, " +
                "deleted INTEGER DEFAULT 0, " +
                "synced INTEGER DEFAULT 0)");

        db.execSQL("CREATE TABLE operations (" +
                "id TEXT PRIMARY KEY, " +
                "type INTEGER, " +
                "amount REAL, " +
                "category_id TEXT, " +
                "comment TEXT, " +
                "date_time INTEGER, " +
                "updated_at INTEGER, " +
                "deleted INTEGER DEFAULT 0, " +
                "synced INTEGER DEFAULT 0)");

        createBudgetsTable(db);
        createGoalTables(db);

        // Стандартные категории. id у них фиксированные, чтобы при
        // синхронизации на разных устройствах они не задваивались.
        addDefaultCategory(db, "exp_food", "Продукты", "#4CAF50", Operation.EXPENSE);
        addDefaultCategory(db, "exp_transport", "Транспорт", "#2196F3", Operation.EXPENSE);
        addDefaultCategory(db, "exp_fun", "Развлечения", "#FF9800", Operation.EXPENSE);
        addDefaultCategory(db, "exp_utilities", "ЖКУ", "#9C27B0", Operation.EXPENSE);
        addDefaultCategory(db, "exp_cafe", "Кафе", "#F44336", Operation.EXPENSE);
        addDefaultCategory(db, "exp_other", "Другое", "#607D8B", Operation.EXPENSE);

        addDefaultCategory(db, "inc_salary", "Зарплата", "#4CAF50", Operation.INCOME);
        addDefaultCategory(db, "inc_side", "Подработка", "#2196F3", Operation.INCOME);
        addDefaultCategory(db, "inc_gift", "Подарки", "#FF9800", Operation.INCOME);
        addDefaultCategory(db, "inc_other", "Другое", "#607D8B", Operation.INCOME);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Миграции: каждая версия добавляет своё, данные пользователя не удаляются.
        if (oldVersion < 2) {
            createBudgetsTable(db);
        }
        if (oldVersion < 3) {
            createGoalTables(db);
        } else if (oldVersion < 4) {
            // к уже существующей таблице пополнений добавляем колонку, данные сохраняются
            db.execSQL("ALTER TABLE goal_deposits ADD COLUMN comment TEXT");
        }
    }

    private void createBudgetsTable(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE budgets (" +
                "id TEXT PRIMARY KEY, " +
                "category_id TEXT, " +
                "amount REAL, " +
                "updated_at INTEGER, " +
                "deleted INTEGER DEFAULT 0, " +
                "synced INTEGER DEFAULT 0)");
    }

    private void createGoalTables(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE goals (" +
                "id TEXT PRIMARY KEY, " +
                "name TEXT, " +
                "target REAL, " +
                "color INTEGER, " +
                "updated_at INTEGER, " +
                "deleted INTEGER DEFAULT 0, " +
                "synced INTEGER DEFAULT 0)");

        db.execSQL("CREATE TABLE goal_deposits (" +
                "id TEXT PRIMARY KEY, " +
                "goal_id TEXT, " +
                "amount REAL, " +
                "date_time INTEGER, " +
                "comment TEXT, " +
                "updated_at INTEGER, " +
                "deleted INTEGER DEFAULT 0, " +
                "synced INTEGER DEFAULT 0)");
    }

    private void addDefaultCategory(SQLiteDatabase db, String id, String name, String color, int type) {
        ContentValues values = new ContentValues();
        values.put("id", id);
        values.put("name", name);
        values.put("color", Color.parseColor(color));
        values.put("type", type);
        values.put("updated_at", 0);
        values.put("deleted", 0);
        values.put("synced", 1); // стандартные есть на каждом устройстве, отправлять не нужно
        db.insert("categories", null, values);
    }

    // ---------- категории ----------

    public void addCategory(Category category) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("id", category.id);
        values.put("name", category.name);
        values.put("color", category.color);
        values.put("type", category.type);
        values.put("updated_at", System.currentTimeMillis());
        values.put("deleted", 0);
        values.put("synced", 0);
        db.insert("categories", null, values);
    }

    public List<Category> getCategories(int type) {
        List<Category> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT id, name, color, type FROM categories " +
                        "WHERE type = ? AND deleted = 0 ORDER BY rowid",
                new String[]{String.valueOf(type)});

        while (cursor.moveToNext()) {
            list.add(new Category(
                    cursor.getString(0),
                    cursor.getString(1),
                    cursor.getInt(2),
                    cursor.getInt(3)));
        }

        cursor.close();
        return list;
    }

    // ---------- операции ----------

    public void addOperation(Operation operation) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("id", operation.id);
        values.put("type", operation.type);
        values.put("amount", operation.amount);
        values.put("category_id", operation.categoryId);
        values.put("comment", operation.comment);
        values.put("date_time", operation.dateTime);
        values.put("updated_at", operation.updatedAt);
        values.put("deleted", 0);
        values.put("synced", 0);
        db.insert("operations", null, values);
    }

    // Мягкое удаление: запись остаётся в таблице с deleted = 1,
    // чтобы при синхронизации удаление дошло до сервера.
    public void deleteOperation(String id) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("deleted", 1);
        values.put("updated_at", System.currentTimeMillis());
        values.put("synced", 0);
        db.update("operations", values, "id = ?", new String[]{id});
    }

    public List<Operation> getAllOperations() {
        List<Operation> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT o.id, o.type, o.amount, o.category_id, c.name, c.color, " +
                        "o.comment, o.date_time, o.updated_at, o.synced " +
                        "FROM operations o LEFT JOIN categories c ON c.id = o.category_id " +
                        "WHERE o.deleted = 0 ORDER BY o.date_time DESC", null);

        while (cursor.moveToNext()) {
            Operation o = new Operation(
                    cursor.getString(0),
                    cursor.getInt(1),
                    cursor.getDouble(2),
                    cursor.getString(3),
                    cursor.getString(6),
                    cursor.getLong(7));

            String name = cursor.getString(4);
            o.categoryName = (name == null) ? "Без категории" : name;
            o.categoryColor = cursor.getInt(5);
            o.updatedAt = cursor.getLong(8);
            o.synced = cursor.getInt(9) == 1;
            list.add(o);
        }

        cursor.close();
        return list;
    }

    // ---------- синхронизация ----------

    // Помечает все записи как неотправленные, чтобы отправить их на сервер заново
    public void markAllUnsynced() {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("synced", 0);
        db.update("operations", values, null, null);
        db.update("budgets", values, null, null);
        db.update("goals", values, null, null);
        db.update("goal_deposits", values, null, null);
        // стандартные категории есть на каждом устройстве, их не отправляем
        db.update("categories", values, "updated_at > 0", null);
    }

    public List<Operation> getUnsyncedOperations() {
        List<Operation> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT id, type, amount, category_id, comment, date_time, updated_at, deleted " +
                        "FROM operations WHERE synced = 0", null);

        while (cursor.moveToNext()) {
            Operation o = new Operation(
                    cursor.getString(0),
                    cursor.getInt(1),
                    cursor.getDouble(2),
                    cursor.getString(3),
                    cursor.getString(4),
                    cursor.getLong(5));
            o.updatedAt = cursor.getLong(6);
            o.deleted = cursor.getInt(7) == 1;
            list.add(o);
        }

        cursor.close();
        return list;
    }

    public List<Category> getUnsyncedCategories() {
        List<Category> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT id, name, color, type, updated_at, deleted " +
                        "FROM categories WHERE synced = 0", null);

        while (cursor.moveToNext()) {
            Category c = new Category(
                    cursor.getString(0),
                    cursor.getString(1),
                    cursor.getInt(2),
                    cursor.getInt(3));
            c.updatedAt = cursor.getLong(4);
            c.deleted = cursor.getInt(5) == 1;
            list.add(c);
        }

        cursor.close();
        return list;
    }

    public int countUnsynced() {
        SQLiteDatabase db = getReadableDatabase();
        int count = 0;

        Cursor cursor = db.rawQuery("SELECT COUNT(*) FROM operations WHERE synced = 0", null);
        if (cursor.moveToFirst()) {
            count += cursor.getInt(0);
        }
        cursor.close();

        cursor = db.rawQuery("SELECT COUNT(*) FROM categories WHERE synced = 0", null);
        if (cursor.moveToFirst()) {
            count += cursor.getInt(0);
        }
        cursor.close();

        cursor = db.rawQuery("SELECT COUNT(*) FROM budgets WHERE synced = 0", null);
        if (cursor.moveToFirst()) {
            count += cursor.getInt(0);
        }
        cursor.close();

        cursor = db.rawQuery("SELECT COUNT(*) FROM goals WHERE synced = 0", null);
        if (cursor.moveToFirst()) {
            count += cursor.getInt(0);
        }
        cursor.close();

        cursor = db.rawQuery("SELECT COUNT(*) FROM goal_deposits WHERE synced = 0", null);
        if (cursor.moveToFirst()) {
            count += cursor.getInt(0);
        }
        cursor.close();

        return count;
    }

    // Помечаем отправленное как синхронизированное. Условие по updated_at нужно,
    // чтобы не пометить запись, которую успели изменить во время отправки.
    public void markOperationSynced(String id, long updatedAt) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("synced", 1);
        db.update("operations", values, "id = ? AND updated_at = ?",
                new String[]{id, String.valueOf(updatedAt)});
    }

    public void markCategorySynced(String id, long updatedAt) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("synced", 1);
        db.update("categories", values, "id = ? AND updated_at = ?",
                new String[]{id, String.valueOf(updatedAt)});
    }

    // Запись пришла с сервера. Если локальная версия новее, оставляем её
    // (правило «последнее изменение выигрывает»).
    public void applyServerOperation(String id, int type, double amount, String categoryId,
                                     String comment, long dateTime, long updatedAt, boolean deleted) {
        SQLiteDatabase db = getWritableDatabase();

        Cursor cursor = db.rawQuery("SELECT updated_at FROM operations WHERE id = ?", new String[]{id});
        boolean exists = cursor.moveToFirst();
        long localUpdated = exists ? cursor.getLong(0) : 0;
        cursor.close();

        if (exists && localUpdated > updatedAt) {
            return;
        }

        ContentValues values = new ContentValues();
        values.put("id", id);
        values.put("type", type);
        values.put("amount", amount);
        values.put("category_id", categoryId);
        values.put("comment", comment);
        values.put("date_time", dateTime);
        values.put("updated_at", updatedAt);
        values.put("deleted", deleted ? 1 : 0);
        values.put("synced", 1);
        db.insertWithOnConflict("operations", null, values, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public void applyServerCategory(String id, String name, int color, int type,
                                    long updatedAt, boolean deleted) {
        SQLiteDatabase db = getWritableDatabase();

        Cursor cursor = db.rawQuery("SELECT updated_at FROM categories WHERE id = ?", new String[]{id});
        boolean exists = cursor.moveToFirst();
        long localUpdated = exists ? cursor.getLong(0) : 0;
        cursor.close();

        if (exists && localUpdated > updatedAt) {
            return;
        }

        ContentValues values = new ContentValues();
        values.put("id", id);
        values.put("name", name);
        values.put("color", color);
        values.put("type", type);
        values.put("updated_at", updatedAt);
        values.put("deleted", deleted ? 1 : 0);
        values.put("synced", 1);
        db.insertWithOnConflict("categories", null, values, SQLiteDatabase.CONFLICT_REPLACE);
    }

    // ---------- бюджет ----------

    // Один лимит на категорию. Если лимит уже есть, он перезаписывается.
    public void saveBudget(String categoryId, double amount) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("id", Budget.idFor(categoryId));
        values.put("category_id", categoryId);
        values.put("amount", amount);
        values.put("updated_at", System.currentTimeMillis());
        values.put("deleted", 0);
        values.put("synced", 0);
        db.insertWithOnConflict("budgets", null, values, SQLiteDatabase.CONFLICT_REPLACE);
    }

    // Мягкое удаление, как и у операций
    public void deleteBudget(String id) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("deleted", 1);
        values.put("updated_at", System.currentTimeMillis());
        values.put("synced", 0);
        db.update("budgets", values, "id = ?", new String[]{id});
    }

    public List<Budget> getBudgets() {
        List<Budget> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT b.id, b.category_id, c.name, c.color, b.amount, b.updated_at " +
                        "FROM budgets b LEFT JOIN categories c ON c.id = b.category_id " +
                        "WHERE b.deleted = 0 ORDER BY b.updated_at", null);

        while (cursor.moveToNext()) {
            Budget b = new Budget(cursor.getString(0), cursor.getString(1), cursor.getDouble(4));
            String name = cursor.getString(2);
            b.categoryName = (name == null) ? "Без категории" : name;
            b.categoryColor = cursor.getInt(3);
            b.updatedAt = cursor.getLong(5);
            list.add(b);
        }

        cursor.close();
        return list;
    }

    public List<Budget> getUnsyncedBudgets() {
        List<Budget> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT id, category_id, amount, updated_at, deleted FROM budgets WHERE synced = 0", null);

        while (cursor.moveToNext()) {
            Budget b = new Budget(cursor.getString(0), cursor.getString(1), cursor.getDouble(2));
            b.updatedAt = cursor.getLong(3);
            b.deleted = cursor.getInt(4) == 1;
            list.add(b);
        }

        cursor.close();
        return list;
    }

    public void markBudgetSynced(String id, long updatedAt) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("synced", 1);
        db.update("budgets", values, "id = ? AND updated_at = ?",
                new String[]{id, String.valueOf(updatedAt)});
    }

    public void applyServerBudget(String id, String categoryId, double amount,
                                  long updatedAt, boolean deleted) {
        SQLiteDatabase db = getWritableDatabase();

        Cursor cursor = db.rawQuery("SELECT updated_at FROM budgets WHERE id = ?", new String[]{id});
        boolean exists = cursor.moveToFirst();
        long localUpdated = exists ? cursor.getLong(0) : 0;
        cursor.close();

        if (exists && localUpdated > updatedAt) {
            return;
        }

        ContentValues values = new ContentValues();
        values.put("id", id);
        values.put("category_id", categoryId);
        values.put("amount", amount);
        values.put("updated_at", updatedAt);
        values.put("deleted", deleted ? 1 : 0);
        values.put("synced", 1);
        db.insertWithOnConflict("budgets", null, values, SQLiteDatabase.CONFLICT_REPLACE);
    }

    // ---------- цели ----------

    public void addGoal(Goal goal) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("id", goal.id);
        values.put("name", goal.name);
        values.put("target", goal.target);
        values.put("color", goal.color);
        values.put("updated_at", goal.updatedAt);
        values.put("deleted", 0);
        values.put("synced", 0);
        db.insert("goals", null, values);
    }

    public void deleteGoal(String id) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("deleted", 1);
        values.put("updated_at", System.currentTimeMillis());
        values.put("synced", 0);
        db.update("goals", values, "id = ?", new String[]{id});
    }

    // Накопленная сумма считается прямо в запросе как сумма пополнений цели
    public List<Goal> getGoals() {
        List<Goal> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT g.id, g.name, g.target, g.color, g.updated_at, " +
                        "COALESCE((SELECT SUM(d.amount) FROM goal_deposits d " +
                        "WHERE d.goal_id = g.id AND d.deleted = 0), 0) " +
                        "FROM goals g WHERE g.deleted = 0 ORDER BY g.rowid", null);

        while (cursor.moveToNext()) {
            Goal g = new Goal(cursor.getString(0), cursor.getString(1),
                    cursor.getDouble(2), cursor.getInt(3));
            g.updatedAt = cursor.getLong(4);
            g.saved = cursor.getDouble(5);
            list.add(g);
        }

        cursor.close();
        return list;
    }

    public double getGoalSaved(String goalId) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT COALESCE(SUM(amount), 0) FROM goal_deposits WHERE goal_id = ? AND deleted = 0",
                new String[]{goalId});
        double sum = 0;
        if (cursor.moveToFirst()) {
            sum = cursor.getDouble(0);
        }
        cursor.close();
        return sum;
    }

    // Сколько всего лежит в целях (удалённые цели не считаются, их деньги возвращаются на баланс)
    public double getTotalSaved() {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT COALESCE(SUM(d.amount), 0) FROM goal_deposits d " +
                        "JOIN goals g ON g.id = d.goal_id WHERE d.deleted = 0 AND g.deleted = 0", null);
        double sum = 0;
        if (cursor.moveToFirst()) {
            sum = cursor.getDouble(0);
        }
        cursor.close();
        return sum;
    }

    public void addGoalDeposit(GoalDeposit deposit) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("id", deposit.id);
        values.put("goal_id", deposit.goalId);
        values.put("comment", deposit.comment);
        values.put("amount", deposit.amount);
        values.put("date_time", deposit.dateTime);
        values.put("updated_at", deposit.updatedAt);
        values.put("deleted", 0);
        values.put("synced", 0);
        db.insert("goal_deposits", null, values);
    }

    // История пополнений и снятий одной цели, новые сверху
    public List<GoalDeposit> getGoalDeposits(String goalId) {
        List<GoalDeposit> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT id, goal_id, amount, date_time, comment, updated_at FROM goal_deposits " +
                        "WHERE goal_id = ? AND deleted = 0 ORDER BY date_time DESC",
                new String[]{goalId});

        while (cursor.moveToNext()) {
            GoalDeposit d = new GoalDeposit(cursor.getString(0), cursor.getString(1),
                    cursor.getDouble(2), cursor.getLong(3));
            d.comment = cursor.getString(4);
            d.updatedAt = cursor.getLong(5);
            list.add(d);
        }

        cursor.close();
        return list;
    }

    public List<Goal> getUnsyncedGoals() {
        List<Goal> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT id, name, target, color, updated_at, deleted FROM goals WHERE synced = 0", null);

        while (cursor.moveToNext()) {
            Goal g = new Goal(cursor.getString(0), cursor.getString(1),
                    cursor.getDouble(2), cursor.getInt(3));
            g.updatedAt = cursor.getLong(4);
            g.deleted = cursor.getInt(5) == 1;
            list.add(g);
        }

        cursor.close();
        return list;
    }

    public List<GoalDeposit> getUnsyncedGoalDeposits() {
        List<GoalDeposit> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT id, goal_id, amount, date_time, comment, updated_at, deleted " +
                        "FROM goal_deposits WHERE synced = 0", null);

        while (cursor.moveToNext()) {
            GoalDeposit d = new GoalDeposit(cursor.getString(0), cursor.getString(1),
                    cursor.getDouble(2), cursor.getLong(3));
            d.comment = cursor.getString(4);
            d.updatedAt = cursor.getLong(5);
            d.deleted = cursor.getInt(6) == 1;
            list.add(d);
        }

        cursor.close();
        return list;
    }

    public void markGoalSynced(String id, long updatedAt) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("synced", 1);
        db.update("goals", values, "id = ? AND updated_at = ?",
                new String[]{id, String.valueOf(updatedAt)});
    }

    public void markGoalDepositSynced(String id, long updatedAt) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("synced", 1);
        db.update("goal_deposits", values, "id = ? AND updated_at = ?",
                new String[]{id, String.valueOf(updatedAt)});
    }

    public void applyServerGoal(String id, String name, double target, int color,
                                long updatedAt, boolean deleted) {
        SQLiteDatabase db = getWritableDatabase();

        Cursor cursor = db.rawQuery("SELECT updated_at FROM goals WHERE id = ?", new String[]{id});
        boolean exists = cursor.moveToFirst();
        long localUpdated = exists ? cursor.getLong(0) : 0;
        cursor.close();

        if (exists && localUpdated > updatedAt) {
            return;
        }

        ContentValues values = new ContentValues();
        values.put("id", id);
        values.put("name", name);
        values.put("target", target);
        values.put("color", color);
        values.put("updated_at", updatedAt);
        values.put("deleted", deleted ? 1 : 0);
        values.put("synced", 1);
        db.insertWithOnConflict("goals", null, values, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public void applyServerGoalDeposit(String id, String goalId, double amount, long dateTime,
                                       String comment, long updatedAt, boolean deleted) {
        SQLiteDatabase db = getWritableDatabase();

        Cursor cursor = db.rawQuery("SELECT updated_at FROM goal_deposits WHERE id = ?", new String[]{id});
        boolean exists = cursor.moveToFirst();
        long localUpdated = exists ? cursor.getLong(0) : 0;
        cursor.close();

        if (exists && localUpdated > updatedAt) {
            return;
        }

        ContentValues values = new ContentValues();
        values.put("id", id);
        values.put("goal_id", goalId);
        values.put("comment", comment);
        values.put("amount", amount);
        values.put("date_time", dateTime);
        values.put("updated_at", updatedAt);
        values.put("deleted", deleted ? 1 : 0);
        values.put("synced", 1);
        db.insertWithOnConflict("goal_deposits", null, values, SQLiteDatabase.CONFLICT_REPLACE);
    }
}
