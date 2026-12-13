package com.valentin.despertador.ui.widget;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;

import androidx.core.graphics.ColorUtils;

import com.valentin.despertador.ui.Palette;
import com.valentin.despertador.ui.Ui;

/**
 * El cielo de la app: degradado, sol y dos montañas.
 * En el inicio es de noche y el sol asoma más cuanto menos falta para la alarma.
 * Cuando suena, amanece: el cielo pasa de noche a día y el sol sube.
 */
public class SkyView extends View {
    public interface OnLight {
        /** light: 0 = noche, 1 = día */
        void changed(float light);
    }

    private static final float[] STOPS = {0f, 0.48f, 0.8f, 1f};

    private final Paint sky = new Paint();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path hill = new Path();
    private final Palette p;
    /** Muestra pequeña de un diseño en la pantalla de colores */
    private final boolean sample;
    private ValueAnimator animator;
    private OnLight listener;
    private float light;
    private float lightTarget;
    /** Cuánto asoma el sol en el inicio (0 = escondido, 1 = fuera) */
    private float dawn;
    /** A pantalla completa (alarma sonando) las montañas ocupan la parte de los botones. */
    private boolean full;

    public SkyView(Context context, AttributeSet attrs) {
        super(context, attrs);
        p = Palette.current();
        sample = false;
    }

    /** Muestra de un diseño. */
    public SkyView(Context context, Palette palette) {
        super(context);
        p = palette;
        sample = true;
        dawn = 0.7f;
    }

    public void setFull(boolean full) {
        this.full = full;
        invalidate();
    }

    public void setDawn(float dawn) {
        this.dawn = Math.max(0, Math.min(1, dawn));
        invalidate();
    }

    public void setOnLight(OnLight listener) {
        this.listener = listener;
    }

    /** Amanece o anochece poco a poco. */
    public void animateLight(float target) {
        if (target == lightTarget) return;
        lightTarget = target;
        if (animator != null) animator.cancel();
        animator = ValueAnimator.ofFloat(light, target).setDuration(target > light ? 2500 : 900);
        animator.addUpdateListener(a -> {
            light = (float) a.getAnimatedValue();
            buildSky();
            invalidate();
            if (listener != null) listener.changed(light);
        });
        animator.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        if (animator != null) animator.cancel();
        super.onDetachedFromWindow();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        buildSky();
    }

    private void buildSky() {
        if (getHeight() == 0) return;
        int[] colors = new int[STOPS.length];
        for (int i = 0; i < colors.length; i++) colors[i] = ColorUtils.blendARGB(p.night[i], p.day[i], light);
        sky.setShader(new LinearGradient(0, 0, 0, getHeight(), colors, STOPS, Shader.TileMode.CLAMP));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth(), h = getHeight();
        canvas.drawRect(0, 0, w, h, sky);
        float hills = full ? h * 0.4f : sample ? h * 0.5f : Ui.dp(getContext(), 92);
        float top = h - hills;
        float r = Ui.dp(getContext(), sample ? 20 : 34);
        float x = full ? w / 2 : w * 0.74f;
        float y = full ? top + r - light * r * 1.9f : top + r * 1.5f - dawn * r * 1.9f;
        paint.setColor(ColorUtils.blendARGB(p.sun, p.dayPaper, light));
        canvas.drawCircle(x, y, r, paint);

        // Montaña de atrás y montaña de delante
        float amp = Math.min(hills, Ui.dp(getContext(), 92));
        paint.setColor(ColorUtils.blendARGB(p.hillBack, p.dayHillBack, light));
        hill.reset();
        hill.moveTo(0, top + amp * 0.5f);
        hill.cubicTo(w * 0.15f, top + amp * 0.1f, w * 0.3f, top + amp * 0.25f, w * 0.48f, top + amp * 0.5f);
        hill.cubicTo(w * 0.66f, top + amp * 0.75f, w * 0.78f, top, w, top + amp * 0.42f);
        close(canvas, w, h);
        paint.setColor(ColorUtils.blendARGB(p.hillFront, p.dayHillFront, light));
        hill.reset();
        hill.moveTo(0, top + amp * 0.82f);
        hill.cubicTo(w * 0.22f, top + amp * 0.5f, w * 0.42f, top + amp * 0.66f, w * 0.6f, top + amp * 0.8f);
        hill.cubicTo(w * 0.75f, top + amp * 0.92f, w * 0.9f, top + amp * 0.75f, w, top + amp * 0.7f);
        close(canvas, w, h);
    }

    private void close(Canvas canvas, float w, float h) {
        hill.lineTo(w, h);
        hill.lineTo(0, h);
        hill.close();
        canvas.drawPath(hill, paint);
    }
}
