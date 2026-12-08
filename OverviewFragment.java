package com.example.expensetracker;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.fragment.app.Fragment;

import java.util.List;

public class OverviewFragment extends Fragment implements DataObserver {

    private OperationRepository repo;
    private TextView txtBalance;
    private TextView txtSync;
    private TextView txtInGoals;
    private TextView txtIncome;
    private TextView txtExpense;
    private TextView txtEmptyLegend;
    private TextView txtEmptyRecent;
    private DonutChartView donut;
    private LinearLayout legend;
    private LinearLayout listRecent;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View root = inflater.inflate(R.layout.fragment_overview, container, false);

        repo = OperationRepository.getInstance(requireContext());
        txtBalance = root.findViewById(R.id.txtBalance);
        txtSync = root.findViewById(R.id.txtSync);
        txtInGoals = root.findViewById(R.id.txtInGoals);
        txtIncome = root.findViewById(R.id.txtIncome);
        txtExpense = root.findViewById(R.id.txtExpense);
        txtEmptyLegend = root.findViewById(R.id.txtEmptyLegend);
        txtEmptyRecent = root.findViewById(R.id.txtEmptyRecent);
        donut = root.findViewById(R.id.donut);
        legend = root.findViewById(R.id.legend);
        listRecent = root.findViewById(R.id.listRecent);

        root.findViewById(R.id.btnSync).setOnClickListener(v -> {
            txtSync.setText("Синхронизация…");
            repo.sync();
        });

        root.findViewById(R.id.btnMore).setOnClickListener(v ->
                ((MainActivity) requireActivity()).openTab(1));
        root.findViewById(R.id.btnAll).setOnClickListener(v ->
                ((MainActivity) requireActivity()).openTab(2));

        repo.addObserver(this);
        loadData();

        return root;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        repo.removeObserver(this);
    }

    // Репозиторий сообщил, что данные изменились
    @Override
    public void onDataChanged() {
        loadData();
    }

    private void loadData() {
        List<Operation> all = repo.getAllOperations();
        txtSync.setText(repo.getSyncStatus());

        double incomeAll = Stats.sum(all, Operation.INCOME);
        double expenseAll = Stats.sum(all, Operation.EXPENSE);
        // деньги, отложенные в цели, в доступный баланс не входят
        double saved = repo.getTotalSaved();
        txtBalance.setText(Ui.money(incomeAll - expenseAll - saved));
        if (saved > 0) {
            txtInGoals.setText("Ещё в целях: " + Ui.money(saved));
            txtInGoals.setVisibility(View.VISIBLE);
        } else {
            txtInGoals.setVisibility(View.GONE);
        }

        // данные за текущий месяц
        Period month = new Period();
        List<Operation> monthOps = Stats.filter(all, month.getStart(), month.getEnd(), -1);
        double monthIncome = Stats.sum(monthOps, Operation.INCOME);
        double monthExpense = Stats.sum(monthOps, Operation.EXPENSE);
        txtIncome.setText(Ui.money(monthIncome));
        txtExpense.setText(Ui.money(monthExpense));

        List<Stats.CategoryTotal> cats = Stats.byCategory(monthOps, Operation.EXPENSE);
        donut.setCategories(cats, monthExpense, "за месяц");

        legend.removeAllViews();
        int legendCount = Math.min(4, cats.size());
        for (int i = 0; i < legendCount; i++) {
            Stats.CategoryTotal c = cats.get(i);
            View row = LayoutInflater.from(requireContext()).inflate(R.layout.item_legend, legend, false);
            View dot = row.findViewById(R.id.legendDot);
            TextView name = row.findViewById(R.id.legendName);
            TextView amount = row.findViewById(R.id.legendAmount);

            dot.getBackground().mutate().setTint(c.color);
            name.setText(c.name);
            amount.setText(Ui.money(c.total));
            legend.addView(row);
        }
        txtEmptyLegend.setVisibility(cats.isEmpty() ? View.VISIBLE : View.GONE);

        // последние операции
        listRecent.removeAllViews();
        int recentCount = Math.min(5, all.size());
        for (int i = 0; i < recentCount; i++) {
            View row = LayoutInflater.from(requireContext()).inflate(R.layout.item_operation, listRecent, false);
            Ui.bindOperation(row, all.get(i));
            listRecent.addView(row);
        }
        txtEmptyRecent.setVisibility(all.isEmpty() ? View.VISIBLE : View.GONE);
    }
}
