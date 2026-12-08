package com.example.expensetracker;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

public class MainActivity extends AppCompatActivity {

    // Android 17+: без этого разрешения приложение не может обратиться к серверу в локальной сети
    private static final String LOCAL_NETWORK = "android.permission.ACCESS_LOCAL_NETWORK";

    private ImageView[] icons;
    private TextView[] labels;
    private int current = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // при запуске пробуем синхронизироваться с сервером
        if (Build.VERSION.SDK_INT >= 37
                && checkSelfPermission(LOCAL_NETWORK) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{LOCAL_NETWORK}, 1);
        } else {
            OperationRepository.getInstance(this).sync();
        }

        icons = new ImageView[]{
                findViewById(R.id.icHome),
                findViewById(R.id.icAnalytics),
                findViewById(R.id.icHistory),
                findViewById(R.id.icBudget),
                findViewById(R.id.icGoals)
        };
        labels = new TextView[]{
                findViewById(R.id.lblHome),
                findViewById(R.id.lblAnalytics),
                findViewById(R.id.lblHistory),
                findViewById(R.id.lblBudget),
                findViewById(R.id.lblGoals)
        };

        findViewById(R.id.tabHome).setOnClickListener(v -> openTab(0));
        findViewById(R.id.tabAnalytics).setOnClickListener(v -> openTab(1));
        findViewById(R.id.tabHistory).setOnClickListener(v -> openTab(2));
        findViewById(R.id.tabBudget).setOnClickListener(v -> openTab(3));
        findViewById(R.id.tabGoals).setOnClickListener(v -> openTab(4));

        findViewById(R.id.fabAdd).setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, AddExpenseActivity.class);
            startActivity(intent);
        });

        if (savedInstanceState == null) {
            openTab(0);
        } else {
            current = savedInstanceState.getInt("tab", 0);
            highlight();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        // ответ на запрос получен, пробуем синхронизироваться
        OperationRepository.getInstance(this).sync();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt("tab", current);
    }

    public void openTab(int index) {
        Fragment fragment;
        if (index == 0) {
            fragment = new OverviewFragment();
        } else if (index == 1) {
            fragment = new AnalyticsFragment();
        } else if (index == 2) {
            fragment = new HistoryFragment();
        } else if (index == 3) {
            fragment = new BudgetFragment();
        } else {
            fragment = new GoalsFragment();
        }

        getSupportFragmentManager().beginTransaction()
                .replace(R.id.container, fragment)
                .commit();

        current = index;
        highlight();
    }

    private void highlight() {
        int active = ContextCompat.getColor(this, R.color.accent);
        int inactive = ContextCompat.getColor(this, R.color.subtext);

        for (int i = 0; i < icons.length; i++) {
            int color = (i == current) ? active : inactive;
            icons[i].setColorFilter(color);
            labels[i].setTextColor(color);
        }
    }
}
