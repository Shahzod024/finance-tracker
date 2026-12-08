package com.example.expensetracker;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.fragment.app.Fragment;

import java.util.List;

public class AnalyticsFragment extends Fragment implements DataObserver {

    private OperationRepository repo;
    private final Period period = new Period();
    private TextView txtTotal;
    private TextView txtEmpty;
    private DonutChartView donut;
    private LinearLayout listStats;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View root = inflater.inflate(R.layout.fragment_analytics, container, false);

        repo = OperationRepository.getInstance(requireContext());
        txtTotal = root.findViewById(R.id.txtTotal);
        txtEmpty = root.findViewById(R.id.txtEmpty);
        donut = root.findViewById(R.id.donut);
        listStats = root.findViewById(R.id.listStats);

        new PeriodBar(root, period, this::loadData);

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
        List<Operation> ops = Stats.filter(all, period.getStart(), period.getEnd(), Operation.EXPENSE);

        double total = Stats.sum(ops, Operation.EXPENSE);
        List<Stats.CategoryTotal> cats = Stats.byCategory(ops, Operation.EXPENSE);

        txtTotal.setText(Ui.money(total));
        donut.setCategories(cats, total, "расходы");

        listStats.removeAllViews();
        for (int i = 0; i < cats.size(); i++) {
            Stats.CategoryTotal c = cats.get(i);
            View row = LayoutInflater.from(requireContext()).inflate(R.layout.item_cat_stat, listStats, false);

            View dot = row.findViewById(R.id.statDot);
            TextView name = row.findViewById(R.id.statName);
            TextView percentText = row.findViewById(R.id.statPercent);
            TextView amount = row.findViewById(R.id.statAmount);
            View barFill = row.findViewById(R.id.barFill);

            int percent = (int) Math.round(c.total / total * 100);

            dot.getBackground().mutate().setTint(c.color);
            name.setText(c.name);
            percentText.setText(percent + "%");
            amount.setText(Ui.money(c.total));

            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) barFill.getLayoutParams();
            lp.weight = Math.max(percent, 1);
            barFill.setLayoutParams(lp);
            barFill.getBackground().mutate().setTint(c.color);

            listStats.addView(row);
        }

        if (cats.isEmpty()) {
            listStats.setVisibility(View.GONE);
            txtEmpty.setVisibility(View.VISIBLE);
        } else {
            listStats.setVisibility(View.VISIBLE);
            txtEmpty.setVisibility(View.GONE);
        }
    }
}
