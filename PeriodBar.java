package com.example.expensetracker;

import android.view.View;
import android.widget.RadioGroup;
import android.widget.TextView;

// Переключатель периода (День / Неделя / Месяц / Год) и стрелки назад-вперёд.
// Нужен на экранах «Аналитика» и «История».
public class PeriodBar {

    private final Period period;
    private final TextView txtPeriod;
    private final TextView btnNext;

    public PeriodBar(View root, Period period, Runnable onChange) {
        this.period = period;

        RadioGroup rgPeriod = root.findViewById(R.id.rgPeriod);
        txtPeriod = root.findViewById(R.id.txtPeriod);
        TextView btnPrev = root.findViewById(R.id.btnPrev);
        btnNext = root.findViewById(R.id.btnNext);

        rgPeriod.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.rbDay) {
                period.type = Period.DAY;
            } else if (checkedId == R.id.rbWeek) {
                period.type = Period.WEEK;
            } else if (checkedId == R.id.rbMonth) {
                period.type = Period.MONTH;
            } else {
                period.type = Period.YEAR;
            }
            period.offset = 0;
            update();
            onChange.run();
        });

        btnPrev.setOnClickListener(v -> {
            period.offset--;
            update();
            onChange.run();
        });

        btnNext.setOnClickListener(v -> {
            if (period.offset < 0) {
                period.offset++;
                update();
                onChange.run();
            }
        });

        update();
    }

    private void update() {
        txtPeriod.setText(period.getLabel());
        btnNext.setAlpha(period.offset < 0 ? 1f : 0.3f);
    }
}
