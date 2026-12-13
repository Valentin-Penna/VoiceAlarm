package com.valentin.despertador.ui.widget;

import android.annotation.SuppressLint;
import android.content.Context;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.MotionEvent;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.valentin.despertador.ui.Palette;
import com.valentin.despertador.ui.Ui;

/** Número con botones de menos y más. Si se deja pulsado, sigue cambiando. */
public class Stepper extends LinearLayout {
    private final TextView text;
    private int value, min, max, step;
    private String unit = "";

    public Stepper(Context context, AttributeSet attrs) {
        super(context, attrs);
        setGravity(Gravity.CENTER_VERTICAL);
        text = new TextView(context);
        text.setTextColor(Palette.TEXT_MAIN);
        text.setTextSize(17);
        text.setGravity(Gravity.CENTER);
        addView(button("−", "Menos", -1));
        addView(text, new LayoutParams(Ui.dp(context, 74), LayoutParams.WRAP_CONTENT));
        addView(button("+", "Más", 1));
    }

    public void setUp(int value, int min, int max, int step, String unit) {
        this.value = value;
        this.min = min;
        this.max = max;
        this.step = step;
        this.unit = unit;
        show();
    }

    public int getValue() {
        return value;
    }

    private void show() {
        text.setText(value + " " + unit);
    }

    private void move(int direction) {
        // De 5 en 5 pasa siempre por 5, 10, 15… aunque se parta de un número suelto
        int next = direction > 0 ? (value / step + 1) * step : ((value + step - 1) / step - 1) * step;
        value = Math.max(min, Math.min(max, next));
        show();
    }

    @SuppressLint("ClickableViewAccessibility")
    private TextView button(String sign, String description, int direction) {
        TextView b = new TextView(getContext());
        b.setText(sign);
        b.setTextSize(24);
        b.setTextColor(Palette.TEXT_MAIN);
        b.setGravity(Gravity.CENTER);
        b.setIncludeFontPadding(false);
        b.setContentDescription(description);
        b.setBackground(Ui.pill(getContext(), Palette.current().card, 0));
        b.setLayoutParams(new LayoutParams(Ui.dp(getContext(), 48), Ui.dp(getContext(), 48)));
        Runnable repeat = new Runnable() {
            @Override
            public void run() {
                move(direction);
                b.postDelayed(this, 90);
            }
        };
        b.setOnClickListener(v -> move(direction));
        b.setOnLongClickListener(v -> {
            b.post(repeat);
            return true;
        });
        b.setOnTouchListener((v, e) -> {
            if (e.getAction() == MotionEvent.ACTION_UP || e.getAction() == MotionEvent.ACTION_CANCEL) b.removeCallbacks(repeat);
            return false;
        });
        return b;
    }
}
