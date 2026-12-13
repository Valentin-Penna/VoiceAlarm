package com.valentin.despertador.ui.widget;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;

import androidx.core.graphics.ColorUtils;

import com.valentin.despertador.ui.Palette;
import com.valentin.despertador.ui.Ui;

/** Interruptor: carril de color con la bola dentro. */
public class ToggleView extends View {
    public interface OnChange {
        void changed(boolean checked);
    }

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final Palette palette = Palette.current();
    private boolean checked;
    /** 0 = apagado, 1 = encendido (para la animación) */
    private float position;
    private OnChange listener;

    public ToggleView(Context context, AttributeSet attrs) {
        super(context, attrs);
        setOnClickListener(v -> setChecked(!checked, true));
    }

    public void setOnChange(OnChange listener) {
        this.listener = listener;
    }

    public boolean isChecked() {
        return checked;
    }

    public void setChecked(boolean value) {
        checked = value;
        position = value ? 1 : 0;
        invalidate();
    }

    private void setChecked(boolean value, boolean fromUser) {
        checked = value;
        ValueAnimator anim = ValueAnimator.ofFloat(position, value ? 1 : 0).setDuration(150);
        anim.addUpdateListener(a -> {
            position = (float) a.getAnimatedValue();
            invalidate();
        });
        anim.start();
        if (fromUser && listener != null) listener.changed(value);
    }

    @Override
    public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        info.setClassName("android.widget.Switch");
        info.setCheckable(true);
        info.setChecked(checked);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        // Más alto que el dibujo para que sea fácil de acertar
        setMeasuredDimension(Ui.dp(getContext(), 52), Ui.dp(getContext(), 48));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        Context c = getContext();
        float cy = getHeight() / 2f;
        float r = Ui.dp(c, 15);
        rect.set(0, cy - r, getWidth(), cy + r);
        paint.setColor(ColorUtils.blendARGB(palette.card, palette.accent, position));
        canvas.drawRoundRect(rect, r, r, paint);
        paint.setColor(ColorUtils.blendARGB(Palette.TEXT_FAINT, palette.onAccent(), position));
        canvas.drawCircle(r + position * (getWidth() - 2 * r), cy, r - Ui.dp(c, 4), paint);
    }
}
