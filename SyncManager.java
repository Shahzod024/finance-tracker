package com.example.expensetracker;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;

// Синхронизация с сервером. Работает в фоновом потоке.
// 1) отправляем всё, что ещё не отправлено (synced = 0);
// 2) получаем изменения, сделанные на сервере;
// 3) при конфликте побеждает запись с более поздним updated_at.
public class SyncManager {

    // 10.0.2.2 — адрес компьютера, на котором запущен эмулятор.
    // Для настоящего телефона здесь будет IP компьютера в сети Wi-Fi.
    private static final String SERVER_URL = "http://10.0.2.2:8000/sync";

    private final DBHelper db;
    private final SharedPreferences prefs;
    private final Runnable onFinished;
    private final AtomicBoolean running = new AtomicBoolean(false);
    private final AtomicBoolean again = new AtomicBoolean(false);
    private volatile boolean error = false;
    private volatile String errorText = "";

    public SyncManager(Context context, DBHelper db, Runnable onFinished) {
        this.db = db;
        this.prefs = context.getApplicationContext().getSharedPreferences("sync", Context.MODE_PRIVATE);
        this.onFinished = onFinished;
    }

    public void sync() {
        if (!running.compareAndSet(false, true)) {
            again.set(true); // идёт синхронизация, после неё запустим ещё раз
            return;
        }

        new Thread(() -> {
            try {
                doSync();
                error = false;
            } catch (Exception e) {
                error = true;
                errorText = e.getClass().getSimpleName() + ": " + e.getMessage();
                Log.e("Sync", "ошибка синхронизации", e);
            }
            running.set(false);

            // сообщаем наблюдателям уже в главном потоке
            new Handler(Looper.getMainLooper()).post(onFinished);

            // пока шла синхронизация, появились новые изменения: отправляем и их
            if (again.getAndSet(false) && !error) {
                sync();
            }
        }).start();
    }

    public String getStatus() {
        long lastSync = prefs.getLong("last_sync", 0);

        String text;
        if (error) {
            text = "Нет связи с сервером (" + errorText + ")";
        } else if (lastSync == 0) {
            text = "Ещё не синхронизировано";
        } else {
            text = "Синхронизировано в "
                    + new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date(lastSync));
        }

        int pending = db.countUnsynced();
        if (pending > 0) {
            text += " · не отправлено: " + pending;
        }
        return text;
    }

    private void doSync() throws Exception {
        long since = prefs.getLong("since", 0);

        // Один раз отправляем всё заново. Раньше запись помечалась отправленной, даже если
        // сервер старой версии её не сохранил. Сервер повторные записи принимает без дублей.
        if (!prefs.getBoolean("full_resync_done", false)) {
            db.markAllUnsynced();
            prefs.edit().putBoolean("full_resync_done", true).apply();
        }

        List<Operation> ops = db.getUnsyncedOperations();
        List<Category> cats = db.getUnsyncedCategories();
        List<Budget> budgets = db.getUnsyncedBudgets();
        List<Goal> goals = db.getUnsyncedGoals();
        List<GoalDeposit> deposits = db.getUnsyncedGoalDeposits();

        // ---- запрос ----
        JSONArray opsJson = new JSONArray();
        for (int i = 0; i < ops.size(); i++) {
            Operation o = ops.get(i);
            JSONObject j = new JSONObject();
            j.put("id", o.id);
            j.put("type", o.type);
            j.put("amount", o.amount);
            j.put("category_id", o.categoryId);
            j.put("comment", o.comment == null ? "" : o.comment);
            j.put("date_time", o.dateTime);
            j.put("updated_at", o.updatedAt);
            j.put("deleted", o.deleted ? 1 : 0);
            opsJson.put(j);
        }

        JSONArray catsJson = new JSONArray();
        for (int i = 0; i < cats.size(); i++) {
            Category c = cats.get(i);
            JSONObject j = new JSONObject();
            j.put("id", c.id);
            j.put("name", c.name);
            j.put("color", c.color);
            j.put("type", c.type);
            j.put("updated_at", c.updatedAt);
            j.put("deleted", c.deleted ? 1 : 0);
            catsJson.put(j);
        }

        JSONArray budgetsJson = new JSONArray();
        for (int i = 0; i < budgets.size(); i++) {
            Budget b = budgets.get(i);
            JSONObject j = new JSONObject();
            j.put("id", b.id);
            j.put("category_id", b.categoryId);
            j.put("amount", b.amount);
            j.put("updated_at", b.updatedAt);
            j.put("deleted", b.deleted ? 1 : 0);
            budgetsJson.put(j);
        }

        JSONArray goalsJson = new JSONArray();
        for (int i = 0; i < goals.size(); i++) {
            Goal g = goals.get(i);
            JSONObject j = new JSONObject();
            j.put("id", g.id);
            j.put("name", g.name);
            j.put("target", g.target);
            j.put("color", g.color);
            j.put("updated_at", g.updatedAt);
            j.put("deleted", g.deleted ? 1 : 0);
            goalsJson.put(j);
        }

        JSONArray depositsJson = new JSONArray();
        for (int i = 0; i < deposits.size(); i++) {
            GoalDeposit d = deposits.get(i);
            JSONObject j = new JSONObject();
            j.put("id", d.id);
            j.put("goal_id", d.goalId);
            j.put("comment", d.comment == null ? "" : d.comment);
            j.put("amount", d.amount);
            j.put("date_time", d.dateTime);
            j.put("updated_at", d.updatedAt);
            j.put("deleted", d.deleted ? 1 : 0);
            depositsJson.put(j);
        }

        JSONObject request = new JSONObject();
        request.put("since", since);
        request.put("operations", opsJson);
        request.put("categories", catsJson);
        request.put("budgets", budgetsJson);
        request.put("goals", goalsJson);
        request.put("goal_deposits", depositsJson);

        JSONObject response = new JSONObject(post(request.toString()));

        // ---- помечаем как синхронизированное только то, что сервер подтвердил ----
        JSONObject accepted = response.optJSONObject("accepted");
        for (int i = 0; i < ops.size(); i++) {
            if (isAccepted(accepted, "operations", ops.get(i).id)) {
                db.markOperationSynced(ops.get(i).id, ops.get(i).updatedAt);
            }
        }
        for (int i = 0; i < cats.size(); i++) {
            if (isAccepted(accepted, "categories", cats.get(i).id)) {
                db.markCategorySynced(cats.get(i).id, cats.get(i).updatedAt);
            }
        }
        for (int i = 0; i < budgets.size(); i++) {
            if (isAccepted(accepted, "budgets", budgets.get(i).id)) {
                db.markBudgetSynced(budgets.get(i).id, budgets.get(i).updatedAt);
            }
        }
        for (int i = 0; i < goals.size(); i++) {
            if (isAccepted(accepted, "goals", goals.get(i).id)) {
                db.markGoalSynced(goals.get(i).id, goals.get(i).updatedAt);
            }
        }
        for (int i = 0; i < deposits.size(); i++) {
            if (isAccepted(accepted, "goal_deposits", deposits.get(i).id)) {
                db.markGoalDepositSynced(deposits.get(i).id, deposits.get(i).updatedAt);
            }
        }

        // ---- применяем изменения с сервера ----
        JSONArray serverOps = response.getJSONArray("operations");
        for (int i = 0; i < serverOps.length(); i++) {
            JSONObject j = serverOps.getJSONObject(i);
            db.applyServerOperation(
                    j.getString("id"),
                    j.getInt("type"),
                    j.getDouble("amount"),
                    text(j, "category_id"),
                    text(j, "comment"),
                    j.getLong("date_time"),
                    j.getLong("updated_at"),
                    j.getInt("deleted") == 1);
        }

        JSONArray serverCats = response.getJSONArray("categories");
        for (int i = 0; i < serverCats.length(); i++) {
            JSONObject j = serverCats.getJSONObject(i);
            db.applyServerCategory(
                    j.getString("id"),
                    j.getString("name"),
                    j.getInt("color"),
                    j.getInt("type"),
                    j.getLong("updated_at"),
                    j.getInt("deleted") == 1);
        }

        JSONArray serverBudgets = response.optJSONArray("budgets");
        if (serverBudgets != null) {
            for (int i = 0; i < serverBudgets.length(); i++) {
                JSONObject j = serverBudgets.getJSONObject(i);
                db.applyServerBudget(
                        j.getString("id"),
                        j.getString("category_id"),
                        j.getDouble("amount"),
                        j.getLong("updated_at"),
                        j.getInt("deleted") == 1);
            }
        }

        JSONArray serverGoals = response.optJSONArray("goals");
        if (serverGoals != null) {
            for (int i = 0; i < serverGoals.length(); i++) {
                JSONObject j = serverGoals.getJSONObject(i);
                db.applyServerGoal(
                        j.getString("id"),
                        j.getString("name"),
                        j.getDouble("target"),
                        j.getInt("color"),
                        j.getLong("updated_at"),
                        j.getInt("deleted") == 1);
            }
        }

        JSONArray serverDeposits = response.optJSONArray("goal_deposits");
        if (serverDeposits != null) {
            for (int i = 0; i < serverDeposits.length(); i++) {
                JSONObject j = serverDeposits.getJSONObject(i);
                db.applyServerGoalDeposit(
                        j.getString("id"),
                        j.getString("goal_id"),
                        j.getDouble("amount"),
                        j.getLong("date_time"),
                        text(j, "comment"),
                        j.getLong("updated_at"),
                        j.getInt("deleted") == 1);
            }
        }

        // since берём с запасом в 5 секунд, повторное получение записи ничего не ломает
        long serverTime = response.getLong("server_time");
        prefs.edit()
                .putLong("since", serverTime - 5000)
                .putLong("last_sync", System.currentTimeMillis())
                .apply();
    }

    // Текстовое поле из ответа сервера. Если на сервере там пусто (null), возвращаем "".
    private String text(JSONObject j, String key) {
        if (j.isNull(key)) {
            return "";
        }
        return j.optString(key, "");
    }

    // Сервер перечисляет id записей, которые он принял. Если ответа нет
    // (например, запущен сервер старой версии), запись остаётся неотправленной.
    private boolean isAccepted(JSONObject accepted, String table, String id) {
        if (accepted == null) {
            return false;
        }
        JSONArray ids = accepted.optJSONArray(table);
        if (ids == null) {
            return false;
        }
        for (int i = 0; i < ids.length(); i++) {
            if (id.equals(ids.optString(i))) {
                return true;
            }
        }
        return false;
    }

    private String post(String body) throws Exception {
        URL url = new URL(SERVER_URL);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setConnectTimeout(5000);
        conn.setReadTimeout(10000);
        conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
        conn.setDoOutput(true);

        OutputStream out = conn.getOutputStream();
        out.write(body.getBytes("UTF-8"));
        out.close();

        if (conn.getResponseCode() != 200) {
            throw new Exception("HTTP " + conn.getResponseCode());
        }

        BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            sb.append(line);
        }
        reader.close();
        conn.disconnect();

        return sb.toString();
    }
}
