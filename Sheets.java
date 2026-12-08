package com.example.expensetracker;

import android.app.Dialog;
import android.content.Context;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.TextView;

// Нижние панели («шторки») вместо стандартных диалогов Android
public class Sheets {

    public static Dialog create(Context context, View content) {
        Dialog dialog = new Dialog(context, R.style.SheetDialog);
        dialog.setContentView(content);

        Window window = dialog.getWindow();
        if (window != null) {
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            window.setGravity(Gravity.BOTTOM);
            window.setBackgroundDrawableResource(android.R.color.transparent);
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
        return dialog;
    }

    public static void confirm(Context context, String title, String message, String yesText, Runnable onYes) {
        View view = LayoutInflater.from(context).inflate(R.layout.sheet_confirm, null);
        TextView txtTitle = view.findViewById(R.id.confirmTitle);
        TextView txtMessage = view.findViewById(R.id.confirmMessage);
        TextView btnYes = view.findViewById(R.id.confirmYes);
        TextView btnNo = view.findViewById(R.id.confirmNo);

        txtTitle.setText(title);
        txtMessage.setText(message);
        btnYes.setText(yesText);

        final Dialog dialog = create(context, view);
        btnNo.setOnClickListener(v -> dialog.dismiss());
        btnYes.setOnClickListener(v -> {
            dialog.dismiss();
            onYes.run();
        });
        dialog.show();
    }
}
