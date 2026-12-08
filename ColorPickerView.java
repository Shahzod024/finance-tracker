package com.example.expensetracker;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import java.util.Random;

// Выбор цвета на градиенте: слева направо меняется оттенок,
// сверху вниз цвет становится бледнее или темнее.
public class ColorPickerView extends View {

    public interface OnColorChangedListener {
        void onColorChanged(int color);
    }

    private static final int BMP_W = 360;
    private static final int BMP_H = 100;

    private final Bitmap bitmap;
    private final Paint bitmapPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path clipPath = new Path();
    private final RectF rect = new RectF();
    private final float density;

    private float markerX; // положение метки, от 0 до 1
    private float markerY;
    private int color;
    private OnColorChangedListener listener;

    public ColorPickerView(Context context, AttributeSet attrs) {
        super(context, attrs);
        density = context.getResources().getDisplayMetrics().density;

        bitmap = Bitmap.createBitmap(BMP_W, BMP_H, Bitmap.Config.ARGB_8888);
        for (int x = 0; x < BMP_W; x++) {
            for (int y = 0; y < BMP_H; y++) {
                bitmap.setPixel(x, y, colorAt(x / (float) (BMP_W - 1), y / (float) (BMP_H - 1)));
            }
        }

        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setColor(0xFFFFFFFF);
        strokePaint.setStrokeWidth(3 * density);

        // сначала выбран случайный яркий цвет, чтобы у новых категорий цвета отличались
        markerX = new Random().nextFloat();
        markerY = 0.5f;
        color = colorAt(markerX, markerY);
    }

    public int getColor() {
        return color;
    }

    public void setOnColorChangedListener(OnColorChangedListener listener) {
        this.listener = listener;
    }

    private static int colorAt(float fx, float fy) {
        float hue = fx * 359f;
        float saturation;
        float value;

        if (fy < 0.5f) {
            saturation = 0.35f + 0.65f * (fy / 0.5f);
            value = 1f;
        } else {
            saturation = 1f;
            value = 1f - 0.6f * ((fy - 0.5f) / 0.5f);
        }
        return Color.HSVToColor(new float[]{hue, saturation, value});
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        rect.set(0, 0, getWidth(), getHeight());
        clipPath.reset();
        clipPath.addRoundRect(rect, 12 * density, 12 * density, Path.Direction.CW);

        canvas.save();
        canvas.clipPath(clipPath);
        canvas.drawBitmap(bitmap, null, rect, bitmapPaint);
        canvas.restore();

        float cx = markerX * getWidth();
        float cy = markerY * getHeight();
        fillPaint.setColor(color);
        canvas.drawCircle(cx, cy, 12 * density, fillPaint);
        canvas.drawCircle(cx, cy, 12 * density, strokePaint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        int action = event.getAction();
        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE) {
            // чтобы список или окно не перехватывали движение пальца
            getParent().requestDisallowInterceptTouchEvent(true);

            markerX = Math.max(0f, Math.min(1f, event.getX() / getWidth()));
            markerY = Math.max(0f, Math.min(1f, event.getY() / getHeight()));
            color = colorAt(markerX, markerY);
            invalidate();

            if (listener != null) {
                listener.onColorChanged(color);
            }
        }
        return true;
    }
}
