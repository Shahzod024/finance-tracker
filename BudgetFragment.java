package com.example.expensetracker;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import java.util.ArrayList;
import java.util.List;

public class BudgetFragment extends Fragment implements DataObserver {

    private OperationRepository repo;
    private List<Budget> budgets = new ArrayList<>();

    private View cardSummary;
    private TextView txtSpent;
    private TextView txtSummaryLeft;
    private View summaryFill;
    private LinearLayout listBudgets;
    private TextView txtEmpty;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View root = inflater.inflate(R.layout.fragment_budget, container, false);

        repo = OperationRepository.getInstance(requireContext());
        cardSummary = root.findViewById(R.id.cardSummary);
        txtSpent = root.findViewById(R.id.txtSpent);
        txtSummaryLeft = root.findViewById(R.id.txtSummaryLeft);
        summaryFill = root.findViewById(R.id.summaryFill);
        listBudgets = root.findViewById(R.id.listBudgets);
        txtEmpty = root.findViewById(R.id.txtEmpty);

        root.findViewById(R.id.btnAddBudget).setOnClickListener(v -> pickCategory());

        repo.addObserver(this);
        loadData();

        return root;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        repo.removeObserver(this);
    }

    @Override
    public void onDataChanged() {
        loadData();
    }

    private void loadData() {
        budgets = repo.getBudgets();

        // расходы за текущий месяц по категориям
        Period month = new Period();
        List<Operation> monthOps = Stats.filter(repo.getAllOperations(),
                month.getStart(), month.getEnd(), Operation.EXPENSE);
        List<Stats.CategoryTotal> spentList = Stats.byCategory(monthOps, Operation.EXPENSE);

        double totalLimit = 0;
        double totalSpent = 0;

        listBudgets.removeAllViews();
        for (int i = 0; i < budgets.size(); i++) {
            final Budget b = budgets.get(i);

            double spent = 0;
            for (int j = 0; j < spentList.size(); j++) {
                if (spentList.get(j).id.equals(b.categoryId)) {
                    spent = spentList.get(j).total;
                }
            }
            totalLimit += b.amount;
            totalSpent += spent;

            View row = LayoutInflater.from(requireContext()).inflate(R.layout.item_budget, listBudgets, false);
            View dot = row.findViewById(R.id.budgetDot);
            TextView name = row.findViewById(R.id.budgetName);
            TextView amounts = row.findViewById(R.id.budgetAmounts);
            View fill = row.findViewById(R.id.budgetFill);
            TextView left = row.findViewById(R.id.budgetLeft);

            dot.getBackground().mutate().setTint(b.categoryColor);
            name.setText(b.categoryName);
            amounts.setText(Ui.money(spent) + " из " + Ui.money(b.amount));
            showProgress(fill, left, spent, b.amount);

            row.setOnClickListener(v -> showBudgetDialog(b.categoryId, b.categoryName, b.amount, true));
            listBudgets.addView(row);
        }

        if (budgets.isEmpty()) {
            cardSummary.setVisibility(View.GONE);
            txtEmpty.setVisibility(View.VISIBLE);
        } else {
            cardSummary.setVisibility(View.VISIBLE);
            txtEmpty.setVisibility(View.GONE);
            txtSpent.setText(Ui.money(totalSpent) + " из " + Ui.money(totalLimit));
            showProgress(summaryFill, txtSummaryLeft, totalSpent, totalLimit);
        }
    }

    // Полоска прогресса и подпись «осталось / превышение»
    private void showProgress(View fill, TextView leftText, double spent, double limit) {
        double ratio = spent / limit;

        int color;
        if (ratio > 1) {
            color = 0xFFFF6B6B;
        } else if (ratio >= 0.8) {
            color = 0xFFFFB74D;
        } else {
            color = 0xFF4FD1A5;
        }

        int percent = (int) Math.round(ratio * 100);
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) fill.getLayoutParams();
        lp.weight = Math.min(percent, 100);
        fill.setLayoutParams(lp);
        fill.getBackground().mutate().setTint(color);

        if (spent > limit) {
            leftText.setText("Превышение на " + Ui.money(spent - limit));
        } else {
            leftText.setText("Осталось " + Ui.money(limit - spent));
        }
        leftText.setTextColor(color);
    }

    // ---------- добавление и изменение лимита ----------

    private void pickCategory() {
        final List<Category> cats = repo.getCategories(Operation.EXPENSE);
        String[] names = new String[cats.size()];
        for (int i = 0; i < cats.size(); i++) {
            names[i] = cats.get(i).name;
        }

        new AlertDialog.Builder(requireContext(), R.style.AppDialog)
                .setTitle("Категория для лимита")
                .setItems(names, (dialog, which) -> {
                    Category c = cats.get(which);

                    // если лимит на эту категорию уже есть, изменяем его
                    double current = 0;
                    boolean exists = false;
                    for (int i = 0; i < budgets.size(); i++) {
                        if (budgets.get(i).categoryId.equals(c.id)) {
                            current = budgets.get(i).amount;
                            exists = true;
                        }
                    }
                    showBudgetDialog(c.id, c.name, current, exists);
                })
                .show();
    }

    private void showBudgetDialog(String categoryId, String categoryName, double current, boolean editing) {
        View view = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_amount, null);
        EditText edtAmount = view.findViewById(R.id.edtAmount);

        if (editing) {
            if (current == Math.floor(current)) {
                edtAmount.setText(String.valueOf((long) current));
            } else {
                edtAmount.setText(String.valueOf(current));
            }
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext(), R.style.AppDialog)
                .setTitle("Лимит на месяц: " + categoryName)
                .setView(view)
                .setPositiveButton("Сохранить", (dialog, which) -> {
                    double value = parseAmount(edtAmount.getText().toString());
                    if (value <= 0) {
                        Toast.makeText(requireContext(), "Введите сумму больше нуля", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    repo.saveBudget(categoryId, value);
                })
                .setNegativeButton("Отмена", null);

        if (editing) {
            builder.setNeutralButton("Удалить", (dialog, which) ->
                    repo.deleteBudget(Budget.idFor(categoryId)));
        }

        builder.show();
    }

    private double parseAmount(String text) {
        try {
            return Double.parseDouble(text.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
