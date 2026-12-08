package com.example.expensetracker;

import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.List;

// Экран одной цели: сколько накоплено, кнопки «Пополнить» и «Снять», история
public class GoalActivity extends AppCompatActivity implements DataObserver {

    public static final String EXTRA_GOAL_ID = "goal_id";

    private OperationRepository repo;
    private String goalId;

    private TextView txtTitle;
    private TextView txtSaved;
    private TextView txtOf;
    private TextView txtPercent;
    private TextView txtLeft;
    private View cardGoal;
    private View goalFill;
    private LinearLayout listDeposits;
    private TextView txtEmptyHistory;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_goal);

        repo = OperationRepository.getInstance(this);
        goalId = getIntent().getStringExtra(EXTRA_GOAL_ID);

        txtTitle = findViewById(R.id.txtGoalTitle);
        txtSaved = findViewById(R.id.txtGoalSaved);
        txtOf = findViewById(R.id.txtGoalOf);
        txtPercent = findViewById(R.id.txtGoalPercent);
        txtLeft = findViewById(R.id.txtGoalLeft);
        cardGoal = findViewById(R.id.cardGoal);
        goalFill = findViewById(R.id.goalFill);
        listDeposits = findViewById(R.id.listDeposits);
        txtEmptyHistory = findViewById(R.id.txtEmptyHistory);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnDelete).setOnClickListener(v ->
                Sheets.confirm(this, "Удалить цель?",
                        "Накопленные деньги вернутся на баланс.", "Удалить",
                        () -> repo.deleteGoal(goalId)));
        findViewById(R.id.btnDeposit).setOnClickListener(v -> showAmountSheet(true));
        findViewById(R.id.btnWithdraw).setOnClickListener(v -> showAmountSheet(false));

        repo.addObserver(this);
        loadData();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        repo.removeObserver(this);
    }

    @Override
    public void onDataChanged() {
        loadData();
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }

    // Смешивает два цвета: t = 0 даёт a, t = 1 даёт b
    private int mix(int a, int b, float t) {
        int r = (int) (((a >> 16) & 0xFF) * (1 - t) + ((b >> 16) & 0xFF) * t);
        int g = (int) (((a >> 8) & 0xFF) * (1 - t) + ((b >> 8) & 0xFF) * t);
        int bl = (int) ((a & 0xFF) * (1 - t) + (b & 0xFF) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    private void loadData() {
        Goal goal = repo.getGoal(goalId);
        if (goal == null) {
            finish(); // цель удалена
            return;
        }

        txtTitle.setText(goal.name);
        txtSaved.setText(Ui.money(goal.saved));
        txtOf.setText("из " + Ui.money(goal.target));

        int percent = (int) Math.round(goal.saved / goal.target * 100);
        txtPercent.setText(percent + "%");
        if (goal.saved >= goal.target) {
            txtLeft.setText("Цель достигнута");
        } else {
            txtLeft.setText("Осталось " + Ui.money(goal.target - goal.saved));
        }

        // карточка в цвете цели
        int dark = 0xFF0E1417;
        GradientDrawable card = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{mix(goal.color, dark, 0.45f), mix(goal.color, dark, 0.8f)});
        card.setCornerRadius(dp(24));
        card.setStroke(dp(1), mix(goal.color, dark, 0.6f));
        cardGoal.setBackground(card);

        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) goalFill.getLayoutParams();
        lp.weight = Math.max(0, Math.min(percent, 100));
        goalFill.setLayoutParams(lp);
        goalFill.getBackground().mutate().setTint(mix(goal.color, 0xFFFFFFFF, 0.25f));

        // история
        List<GoalDeposit> deposits = repo.getGoalDeposits(goalId);
        listDeposits.removeAllViews();
        for (int i = 0; i < deposits.size(); i++) {
            GoalDeposit d = deposits.get(i);
            View row = LayoutInflater.from(this).inflate(R.layout.item_deposit, listDeposits, false);
            TextView icon = row.findViewById(R.id.depositIcon);
            TextView title = row.findViewById(R.id.depositTitle);
            TextView comment = row.findViewById(R.id.depositComment);
            TextView amount = row.findViewById(R.id.depositAmount);
            TextView date = row.findViewById(R.id.depositDate);

            boolean plus = d.amount > 0;
            int color = plus ? 0xFF4FD1A5 : 0xFFFF6B6B;

            icon.setText(plus ? "+" : "−");
            icon.getBackground().mutate().setTint(color);
            title.setText(plus ? "Пополнение" : "Снятие");

            if (d.comment == null || d.comment.isEmpty()) {
                comment.setVisibility(View.GONE);
            } else {
                comment.setVisibility(View.VISIBLE);
                comment.setText(d.comment);
            }

            amount.setText((plus ? "+" : "−") + Ui.money(Math.abs(d.amount)));
            amount.setTextColor(color);
            date.setText(Ui.dateText(d.dateTime));

            listDeposits.addView(row);
        }
        txtEmptyHistory.setVisibility(deposits.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void showAmountSheet(final boolean deposit) {
        Goal goal = repo.getGoal(goalId);
        if (goal == null) {
            return;
        }

        String hint;
        if (deposit) {
            hint = "Свободно: " + Ui.money(Math.max(repo.getAvailableBalance(), 0));
        } else {
            hint = "В цели: " + Ui.money(goal.saved);
        }

        AmountSheet.show(this,
                deposit ? "Пополнить цель" : "Снять с цели",
                hint,
                deposit ? "Пополнить" : "Снять",
                !deposit,
                (amount, comment) -> repo.addDeposit(goalId, deposit ? amount : -amount, comment));
    }
}
