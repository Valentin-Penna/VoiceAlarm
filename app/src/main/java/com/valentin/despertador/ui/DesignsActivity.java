package com.valentin.despertador.ui;

import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.valentin.despertador.R;
import com.valentin.despertador.data.AlarmStore;
import com.valentin.despertador.data.AppSettings;
import com.valentin.despertador.ui.widget.SkyView;

/** Elegir el diseño (tema de color). Cada fila enseña su propio paisaje. */
public class DesignsActivity extends BaseActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_disenos);
        Ui.padForSystemBars(findViewById(R.id.raiz));
        findViewById(R.id.barra).findViewById(R.id.volver).setOnClickListener(v -> finish());
        ((TextView) findViewById(R.id.barra).findViewById(R.id.titulo)).setText("Colores");
        LinearLayout list = findViewById(R.id.lista);
        String current = AlarmStore.settings().theme;
        for (Palette p : Palette.ALL) list.addView(row(p, p.id.equals(current)));
    }

    private View row(Palette p, boolean selected) {
        FrameLayout row = new FrameLayout(this);
        GradientDrawable shape = new GradientDrawable();
        shape.setCornerRadius(Ui.dp(this, 24));
        row.setBackground(shape);
        row.setClipToOutline(true);
        row.setContentDescription(p.name + (selected ? ", elegido" : ""));
        row.setOnClickListener(v -> {
            AppSettings s = AlarmStore.settings();
            s.theme = p.id;
            AlarmStore.saveSettings(s);
            recreate();
        });
        row.addView(new SkyView(this, p), new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        TextView name = new TextView(this);
        name.setText(p.name);
        name.setTextSize(20);
        name.setTypeface(Ui.MEDIUM);
        name.setTextColor(Palette.TEXT_MAIN);
        FrameLayout.LayoutParams nlp = new FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        nlp.setMargins(Ui.dp(this, 20), Ui.dp(this, 14), 0, 0);
        row.addView(name, nlp);

        if (selected) {
            ImageView check = new ImageView(this);
            check.setImageResource(R.drawable.ic_check);
            check.setImageTintList(Ui.tint(p.onAccent()));
            check.setBackground(Ui.pill(this, p.accent, 0));
            int pad = Ui.dp(this, 5);
            check.setPadding(pad, pad, pad, pad);
            FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(Ui.dp(this, 30), Ui.dp(this, 30), Gravity.TOP | Gravity.END);
            clp.setMargins(0, Ui.dp(this, 13), Ui.dp(this, 16), 0);
            row.addView(check, clp);
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 120));
        lp.bottomMargin = Ui.dp(this, 14);
        row.setLayoutParams(lp);
        return row;
    }
}
