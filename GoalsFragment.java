package com.example.expensetracker;

import android.app.Dialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.fragment.app.Fragment;

import java.util.List;
import java.util.UUID;

public class GoalsFragment extends Fragment implements DataObserver {

    private OperationRepository repo;
    private TextView txtSaved;
    private TextView txtAvailable;
    private TextView txtEmpty;
    private LinearLayout listGoals;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View root = inflater.inflate(R.layout.fragment_goals, container, false);

        repo = OperationRepository.getInstance(requireContext());
        txtSaved = root.findViewById(R.id.txtSaved);
        txtAvailable = root.findViewById(R.id.txtAvailable);
        txtEmpty = root.findViewById(R.id.txtEmpty);
        listGoals = root.findViewById(R.id.listGoals);

        root.findViewById(R.id.btnAddGoal).setOnClickListener(v -> showNewGoalSheet());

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
        List<Goal> goals = repo.getGoals();

        txtSaved.setText(Ui.money(repo.getTotalSaved()));
        txtAvailable.setText("Свободно для накоплений: " + Ui.money(Math.max(repo.getAvailableBalance(), 0)));

        listGoals.removeAllViews();
        for (int i = 0; i < goals.size(); i++) {
            final Goal g = goals.get(i);

            View row = LayoutInflater.from(requireContext()).inflate(R.layout.item_goal, listGoals, false);
            TextView icon = row.findViewById(R.id.goalIcon);
            TextView name = row.findViewById(R.id.goalName);
            TextView percentText = row.findViewById(R.id.goalPercent);
            TextView amounts = row.findViewById(R.id.goalAmounts);
            View fill = row.findViewById(R.id.goalFill);

            int percent = (int) Math.round(g.saved / g.target * 100);

            icon.setText(g.name.isEmpty() ? "?" : g.name.substring(0, 1).toUpperCase());
            icon.getBackground().mutate().setTint(g.color);
            name.setText(g.name);
            percentText.setText(percent + "%");
            amounts.setText(Ui.money(g.saved) + " из " + Ui.money(g.target));

            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) fill.getLayoutParams();
            lp.weight = Math.max(0, Math.min(percent, 100));
            fill.setLayoutParams(lp);
            fill.getBackground().mutate().setTint(g.color);

            // по нажатию открывается отдельный экран цели
            row.setOnClickListener(v -> {
                Intent intent = new Intent(requireContext(), GoalActivity.class);
                intent.putExtra(GoalActivity.EXTRA_GOAL_ID, g.id);
                startActivity(intent);
            });
            listGoals.addView(row);
        }

        txtEmpty.setVisibility(goals.isEmpty() ? View.VISIBLE : View.GONE);
    }

    // ---------- новая цель ----------

    private void showNewGoalSheet() {
        View view = LayoutInflater.from(requireContext()).inflate(R.layout.sheet_goal, null);
        EditText edtName = view.findViewById(R.id.edtGoalName);
        EditText edtTarget = view.findViewById(R.id.edtGoalTarget);
        ColorPickerView picker = view.findViewById(R.id.colorPicker);
        View preview = view.findViewById(R.id.colorPreview);
        TextView btnCreate = view.findViewById(R.id.btnCreateGoal);

        preview.getBackground().mutate().setTint(picker.getColor());
        picker.setOnColorChangedListener(color -> preview.getBackground().mutate().setTint(color));

        final Dialog dialog = Sheets.create(requireContext(), view);
        btnCreate.setOnClickListener(v -> {
            String name = edtName.getText().toString().trim();
            double target = Ui.parseAmount(edtTarget.getText().toString());
            if (name.isEmpty() || target <= 0) {
                Toast.makeText(requireContext(), "Введите название и сумму цели", Toast.LENGTH_SHORT).show();
                return;
            }
            repo.addGoal(new Goal(UUID.randomUUID().toString(), name, target, picker.getColor()));
            dialog.dismiss();
        });
        dialog.show();
    }
}
