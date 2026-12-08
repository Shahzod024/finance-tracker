package com.example.expensetracker;

import android.view.View;

// Цифровая клавиатура для ввода суммы. Кнопки лежат в разметке part_numpad.xml.
public class Numpad {

    public interface Listener {
        void onChanged(String text);
    }

    private final StringBuilder amount = new StringBuilder();
    private final Listener listener;

    public Numpad(View root, Listener listener) {
        this.listener = listener;

        int[] digitIds = {R.id.n0, R.id.n1, R.id.n2, R.id.n3, R.id.n4,
                R.id.n5, R.id.n6, R.id.n7, R.id.n8, R.id.n9};
        for (int i = 0; i < digitIds.length; i++) {
            final String digit = String.valueOf(i);
            root.findViewById(digitIds[i]).setOnClickListener(v -> pressDigit(digit));
        }
        root.findViewById(R.id.nComma).setOnClickListener(v -> pressComma());
        root.findViewById(R.id.nBack).setOnClickListener(v -> pressBack());
    }

    public String getText() {
        return amount.length() == 0 ? "0" : amount.toString();
    }

    public double getValue() {
        return Ui.parseAmount(amount.toString());
    }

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
        listener.onChanged(getText());
    }

    private void pressComma() {
        if (amount.indexOf(",") >= 0) {
            return;
        }
        if (amount.length() == 0) {
            amount.append("0");
        }
        amount.append(",");
        listener.onChanged(getText());
    }

    private void pressBack() {
        if (amount.length() > 0) {
            amount.deleteCharAt(amount.length() - 1);
        }
        listener.onChanged(getText());
    }
}
