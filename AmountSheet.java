package com.example.expensetracker;

import android.app.Dialog;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

// Нижняя панель для ввода суммы с цифровой клавиатурой и комментарием
public class AmountSheet {

    public interface Listener {
        // Вернуть null, если всё хорошо (панель закроется), или текст ошибки (панель останется)
        String onConfirm(double amount, String comment);
    }

    public static void show(Context context, String title, String hint, String confirmText,
                            boolean negative, Listener listener) {
        View view = LayoutInflater.from(context).inflate(R.layout.sheet_amount, null);
        TextView txtTitle = view.findViewById(R.id.sheetTitle);
        TextView txtHint = view.findViewById(R.id.sheetHint);
        final TextView txtAmount = view.findViewById(R.id.sheetAmount);
        final TextView txtError = view.findViewById(R.id.sheetError);
        final EditText edtComment = view.findViewById(R.id.sheetComment);
        TextView btnConfirm = view.findViewById(R.id.sheetConfirm);

        txtTitle.setText(title);
        txtHint.setText(hint);
        btnConfirm.setText(confirmText);
        btnConfirm.getBackground().mutate().setTint(negative ? 0xFFFF6B6B : 0xFF4FD1A5);

        final Dialog dialog = Sheets.create(context, view);
        final Numpad numpad = new Numpad(view, text -> {
            txtAmount.setText(text + " ₽");
            txtError.setVisibility(View.GONE);
        });

        btnConfirm.setOnClickListener(v -> {
            double value = numpad.getValue();
            if (value <= 0) {
                txtError.setText("Введите сумму");
                txtError.setVisibility(View.VISIBLE);
                return;
            }

            String error = listener.onConfirm(value, edtComment.getText().toString().trim());
            if (error != null) {
                txtError.setText(error);
                txtError.setVisibility(View.VISIBLE);
            } else {
                dialog.dismiss();
            }
        });

        dialog.show();
    }
}
