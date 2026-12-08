package com.example.expensetracker;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import java.util.List;

public class HistoryFragment extends Fragment implements DataObserver {

    private OperationRepository repo;
    private final Period period = new Period();
    private int filter = -1; // -1 все, иначе Operation.EXPENSE / Operation.INCOME
    private TextView txtCount;
    private TextView txtEmpty;
    private LinearLayout listHistory;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View root = inflater.inflate(R.layout.fragment_history, container, false);

        repo = OperationRepository.getInstance(requireContext());
        txtCount = root.findViewById(R.id.txtCount);
        txtEmpty = root.findViewById(R.id.txtEmpty);
        listHistory = root.findViewById(R.id.listHistory);

        new PeriodBar(root, period, this::loadData);

        RadioGroup rgFilter = root.findViewById(R.id.rgFilter);
        rgFilter.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.rbExp) {
                filter = Operation.EXPENSE;
            } else if (checkedId == R.id.rbInc) {
                filter = Operation.INCOME;
            } else {
                filter = -1;
            }
            loadData();
        });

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
        List<Operation> ops = Stats.filter(all, period.getStart(), period.getEnd(), filter);

        txtCount.setText("Операций: " + ops.size());

        listHistory.removeAllViews();
        for (int i = 0; i < ops.size(); i++) {
            final Operation operation = ops.get(i);
            View row = LayoutInflater.from(requireContext()).inflate(R.layout.item_operation, listHistory, false);
            Ui.bindOperation(row, operation);
            row.setOnLongClickListener(v -> {
                confirmDelete(operation);
                return true;
            });
            listHistory.addView(row);
        }

        txtEmpty.setVisibility(ops.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void confirmDelete(Operation operation) {
        new AlertDialog.Builder(requireContext(), R.style.AppDialog)
                .setTitle("Удалить операцию?")
                .setPositiveButton("Да", (dialog, which) -> {
                    repo.deleteOperation(operation.id);
                })
                .setNegativeButton("Нет", null)
                .show();
    }
}
