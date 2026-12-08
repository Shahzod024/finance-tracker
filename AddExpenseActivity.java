package com.example.expensetracker;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.UUID;

public class AddExpenseActivity extends AppCompatActivity {

    private OperationRepository repo;
    private TextView txtAmount;
    private TextView txtDate;
    private EditText edtComment;
    private RadioGroup rgType;
    private GridLayout gridCategories;

    private final StringBuilder amount = new StringBuilder();
    private final Calendar when = Calendar.getInstance();
    private final List<TextView> chips = new ArrayList<>();
    private List<Category> categories = new ArrayList<>();
    private int selectedIndex = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add);

        // клавиатура не должна выезжать сама при открытии экрана
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN
                | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);

        repo = OperationRepository.getInstance(this);
        txtAmount = findViewById(R.id.txtAmount);
        txtDate = findViewById(R.id.txtDate);
        edtComment = findViewById(R.id.edtComment);
        rgType = findViewById(R.id.rgType);
        gridCategories = findViewById(R.id.gridCategories);
        Button btnSave = findViewById(R.id.btnSave);

        int[] digitIds = {R.id.n0, R.id.n1, R.id.n2, R.id.n3, R.id.n4,
                R.id.n5, R.id.n6, R.id.n7, R.id.n8, R.id.n9};
        for (int i = 0; i < digitIds.length; i++) {
            final String digit = String.valueOf(i);
            findViewById(digitIds[i]).setOnClickListener(v -> pressDigit(digit));
        }
        findViewById(R.id.nComma).setOnClickListener(v -> pressComma());
        findViewById(R.id.nBack).setOnClickListener(v -> pressBack());

        findViewById(R.id.rowDate).setOnClickListener(v -> pickDate());
        findViewById(R.id.btnNewCategory).setOnClickListener(v -> showNewCategoryDialog());

        rgType.setOnCheckedChangeListener((group, checkedId) -> {
            fillCategories();
            showAmount();
        });

        btnSave.setOnClickListener(v -> save());

        fillCategories();
        showAmount();
        showDate();
    }

    private int currentType() {
        if (rgType.getCheckedRadioButtonId() == R.id.rbIncome) {
            return Operation.INCOME;
        }
        return Operation.EXPENSE;
    }

    // ---------- цифровая клавиатура ----------

    private void pressDigit(String digit) {
        int comma = amount.indexOf(",");
        if (comma >= 0 && amount.length() - comma > 2) {
            return; // уже две цифры после запятой
        }
        if (amount.length() >= 10) {
            return;
        }
        if (amount.toString().equals("0")) {
            amount.setLength(0);
        }
        amount.append(digit);
        showAmount();
    }

    private void pressComma() {
        if (amount.indexOf(",") >= 0) {
            return;
        }
        if (amount.length() == 0) {
            amount.append("0");
        }
        amount.append(",");
        showAmount();
    }

    private void pressBack() {
        if (amount.length() > 0) {
            amount.deleteCharAt(amount.length() - 1);
        }
        showAmount();
    }

    private void showAmount() {
        String text = amount.length() == 0 ? "0" : amount.toString();
        txtAmount.setText(text + " ₽");
        if (currentType() == Operation.INCOME) {
            txtAmount.setTextColor(0xFF4FD1A5);
        } else {
            txtAmount.setTextColor(0xFFFFFFFF);
        }
    }

    // ---------- дата и время ----------

    private void showDate() {
        txtDate.setText(Ui.dateText(when.getTimeInMillis()));
    }

    private void pickDate() {
        new DatePickerDialog(this, (datePicker, year, month, day) -> {
            when.set(Calendar.YEAR, year);
            when.set(Calendar.MONTH, month);
            when.set(Calendar.DAY_OF_MONTH, day);
            pickTime();
        }, when.get(Calendar.YEAR), when.get(Calendar.MONTH), when.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void pickTime() {
        new TimePickerDialog(this, (timePicker, hour, minute) -> {
            when.set(Calendar.HOUR_OF_DAY, hour);
            when.set(Calendar.MINUTE, minute);
            showDate();
        }, when.get(Calendar.HOUR_OF_DAY), when.get(Calendar.MINUTE), true).show();
    }

    // ---------- категории ----------

    private void fillCategories() {
        categories = repo.getCategories(currentType());
        gridCategories.removeAllViews();
        chips.clear();

        for (int i = 0; i < categories.size(); i++) {
            final int index = i;
            Category c = categories.get(i);

            TextView chip = (TextView) getLayoutInflater().inflate(R.layout.item_chip, gridCategories, false);
            chip.setText(c.name);

            GradientDrawable dot = new GradientDrawable();
            dot.setShape(GradientDrawable.OVAL);
            dot.setColor(c.color);
            dot.setSize(28, 28);
            chip.setCompoundDrawablesWithIntrinsicBounds(dot, null, null, null);
            chip.setCompoundDrawablePadding(20);

            chip.setOnClickListener(v -> selectCategory(index));
            gridCategories.addView(chip);
            chips.add(chip);
        }

        selectCategory(0);
    }

    private void selectCategory(int index) {
        selectedIndex = index;
        for (int i = 0; i < chips.size(); i++) {
            chips.get(i).setSelected(i == index);
        }
    }

    // ---------- своя категория ----------

    private void showNewCategoryDialog() {
        View view = getLayoutInflater().inflate(R.layout.dialog_category, null);
        EditText edtName = view.findViewById(R.id.edtCatName);
        ColorPickerView picker = view.findViewById(R.id.colorPicker);
        View preview = view.findViewById(R.id.colorPreview);

        preview.getBackground().mutate().setTint(picker.getColor());
        picker.setOnColorChangedListener(color -> preview.getBackground().mutate().setTint(color));

        String title = currentType() == Operation.INCOME
                ? "Новая категория дохода" : "Новая категория расхода";

        new AlertDialog.Builder(this, R.style.AppDialog)
                .setTitle(title)
                .setView(view)
                .setPositiveButton("Создать", (dialog, which) -> {
                    String name = edtName.getText().toString().trim();
                    if (name.isEmpty()) {
                        Toast.makeText(this, "Введите название", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    Category category = new Category(
                            UUID.randomUUID().toString(), name, picker.getColor(), currentType());
                    repo.addCategory(category);
                    fillCategories();
                    selectCategory(categories.size() - 1);
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    // ---------- сохранение ----------

    private void save() {
        if (amount.length() == 0) {
            Toast.makeText(this, "Введите сумму", Toast.LENGTH_SHORT).show();
            return;
        }

        double value;
        try {
            value = Double.parseDouble(amount.toString().replace(',', '.'));
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Неверная сумма", Toast.LENGTH_SHORT).show();
            return;
        }

        if (value <= 0) {
            Toast.makeText(this, "Сумма должна быть больше нуля", Toast.LENGTH_SHORT).show();
            return;
        }

        if (categories.isEmpty()) {
            Toast.makeText(this, "Нет категорий", Toast.LENGTH_SHORT).show();
            return;
        }

        Category category = categories.get(selectedIndex);
        String comment = edtComment.getText().toString().trim();

        Operation operation = new Operation(
                UUID.randomUUID().toString(),
                currentType(),
                value,
                category.id,
                comment,
                when.getTimeInMillis());
        repo.addOperation(operation);

        finish();
    }
}
