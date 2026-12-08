package com.example.expensetracker;

import android.view.View;
import android.widget.TextView;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

// Форматирование и заполнение строк списка
public class Ui {

    public static String money(double value) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols();
        symbols.setGroupingSeparator('\u00A0');
        symbols.setDecimalSeparator(',');
        DecimalFormat format = new DecimalFormat("#,##0.##", symbols);
        return format.format(value) + "\u00A0₽";
    }

    // Разбор суммы из поля ввода: принимает и запятую, и точку. При ошибке вернёт 0.
    public static double parseAmount(String text) {
        try {
            return Double.parseDouble(text.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public static String dateText(long millis) {
        Calendar now = Calendar.getInstance();
        Calendar then = Calendar.getInstance();
        then.setTimeInMillis(millis);

        String pattern = "d MMM, HH:mm";
        if (now.get(Calendar.YEAR) != then.get(Calendar.YEAR)) {
            pattern = "d MMM yyyy, HH:mm";
        }
        return new SimpleDateFormat(pattern, Locale.forLanguageTag("ru")).format(new Date(millis));
    }

    public static void bindOperation(View row, Operation o) {
        TextView txtIcon = row.findViewById(R.id.txtIcon);
        TextView txtCategory = row.findViewById(R.id.txtCategory);
        TextView txtComment = row.findViewById(R.id.txtComment);
        TextView txtAmount = row.findViewById(R.id.txtAmount);
        TextView txtDate = row.findViewById(R.id.txtDate);

        String name = o.categoryName;
        if (name != null && name.length() > 0) {
            txtIcon.setText(name.substring(0, 1).toUpperCase());
        } else {
            txtIcon.setText("?");
        }
        txtIcon.getBackground().mutate().setTint(o.categoryColor);

        txtCategory.setText(name);

        if (o.comment == null || o.comment.isEmpty()) {
            txtComment.setVisibility(View.GONE);
        } else {
            txtComment.setVisibility(View.VISIBLE);
            txtComment.setText(o.comment);
        }

        if (o.type == Operation.INCOME) {
            txtAmount.setText("+" + money(o.amount));
            txtAmount.setTextColor(0xFF4FD1A5);
        } else {
            txtAmount.setText("-" + money(o.amount));
            txtAmount.setTextColor(0xFFFF6B6B);
        }

        txtDate.setText(dateText(o.dateTime));
    }
}
