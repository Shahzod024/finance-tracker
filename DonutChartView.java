package com.example.expensetracker;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;

import java.util.List;

// Кольцевая диаграмма с суммой в центре
public class DonutChartView extends View {

    private int[] colors = new int[0];
    private double[] totals = new double[0];
    private String centerTop = "";
    private String centerBottom = "";

    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint topPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bottomPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public DonutChartView(Context context, AttributeSet attrs) {
        super(context, attrs);

        ringPaint.setStyle(Paint.Style.STROKE);

        topPaint.setColor(0xFFFFFFFF);
        topPaint.setTextAlign(Paint.Align.CENTER);
        topPaint.setTypeface(Typeface.DEFAULT_BOLD);

        bottomPaint.setColor(0xFF8A9AA3);
        bottomPaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setCategories(List<Stats.CategoryTotal> cats, double total, String caption) {
        colors = new int[cats.size()];
        totals = new double[cats.size()];
        for (int i = 0; i < cats.size(); i++) {
            colors[i] = cats.get(i).color;
            totals[i] = cats.get(i).total;
        }
        centerTop = Ui.money(total);
        centerBottom = caption;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        float w = getWidth();
        float h = getHeight();
        float size = Math.min(w, h);
        float stroke = size * 0.16f;
        float pad = stroke / 2f + 2f;
        float cx = w / 2f;
        float cy = h / 2f;

        RectF oval = new RectF(cx - size / 2f + pad, cy - size / 2f + pad,
                cx + size / 2f - pad, cy + size / 2f - pad);

        ringPaint.setStrokeWidth(stroke);

        double sum = 0;
        int count = 0;
        for (int i = 0; i < totals.length; i++) {
            if (totals[i] > 0) {
                sum += totals[i];
                count++;
            }
        }

        if (sum == 0) {
            ringPaint.setColor(0xFF212E35);
            canvas.drawArc(oval, 0, 360, false, ringPaint);
        } else {
            float gap = (count > 1) ? 3f : 0f;
            float start = -90f;
            for (int i = 0; i < totals.length; i++) {
                if (totals[i] <= 0) {
                    continue;
                }
                float sweep = (float) (totals[i] / sum * 360.0);
                ringPaint.setColor(colors[i]);
                canvas.drawArc(oval, start + gap / 2f, Math.max(sweep - gap, 0.5f), false, ringPaint);
                start += sweep;
            }
        }

        // текст в центре
        float innerWidth = (size - 2 * stroke) * 0.85f;
        float textSize = size * 0.12f;
        topPaint.setTextSize(textSize);
        while (topPaint.measureText(centerTop) > innerWidth && textSize > 10f) {
            textSize -= 2f;
            topPaint.setTextSize(textSize);
        }

        float smallSize = size * 0.075f;
        bottomPaint.setTextSize(smallSize);

        canvas.drawText(centerTop, cx, cy, topPaint);
        canvas.drawText(centerBottom, cx, cy + smallSize * 1.5f, bottomPaint);
    }
}
