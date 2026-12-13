package com.valentin.despertador.ui;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.valentin.despertador.R;
import com.valentin.despertador.audio.VoiceCache;
import com.valentin.despertador.audio.VoicePreview;
import com.valentin.despertador.audio.Voices;
import com.valentin.despertador.data.AlarmStore;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Elegir una o varias voces, oyendo con cada una el mensaje de la alarma. */
public class VoiceActivity extends BaseActivity {
    /** Las voces elegidas; sin valor = las de Configuración. */
    public static final String EXTRA_VOICES = "voces";
    private static final String EXTRA_DEFAULT = "con_predeterminada";
    private static final String EXTRA_TEXT = "mensaje";
    /** La fila de arriba: la voz de Configuración o la del sistema */
    private static final String FIRST = "";

    /** Vacía = la fila de arriba */
    private ArrayList<String> selected;
    private boolean allowDefault;
    private String text;
    private VoicePreview preview;
    private LinearLayout list;
    private TextView use;
    private final Runnable refresh = this::render;

    /** @param allowDefault si se puede elegir "la de Configuración" (solo al editar una alarma) */
    public static Intent intent(Context c, List<String> current, boolean allowDefault, String text) {
        return new Intent(c, VoiceActivity.class).putExtra(EXTRA_DEFAULT, allowDefault).putExtra(EXTRA_TEXT, text)
                .putStringArrayListExtra(EXTRA_VOICES, current == null ? null : new ArrayList<>(current));
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_musica);
        Ui.padForSystemBars(findViewById(R.id.raiz));
        findViewById(R.id.pestanas).setVisibility(View.GONE);
        allowDefault = getIntent().getBooleanExtra(EXTRA_DEFAULT, false);
        text = getIntent().getStringExtra(EXTRA_TEXT);
        // Si aún no hay mensaje, se oye la frase de prueba
        if (text == null || text.isEmpty()) text = VoiceCache.PREVIEW;
        selected = state != null ? state.getStringArrayList(EXTRA_VOICES) : getIntent().getStringArrayListExtra(EXTRA_VOICES);
        if (selected == null) selected = new ArrayList<>();

        View bar = findViewById(R.id.barra);
        bar.findViewById(R.id.volver).setOnClickListener(v -> finish());
        ((TextView) bar.findViewById(R.id.titulo)).setText("Voz");
        list = findViewById(R.id.lista);
        use = findViewById(R.id.usar);
        use.setOnClickListener(v -> {
            setResult(RESULT_OK, new Intent().putStringArrayListExtra(EXTRA_VOICES, selected.isEmpty() && allowDefault ? null : selected));
            finish();
        });
        preview = new VoicePreview(this, refresh);
        Voices.changed.add(refresh);
        Voices.load(this);
        render();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putStringArrayList(EXTRA_VOICES, selected);
    }

    @Override
    protected void onStop() {
        preview.stop();
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        Voices.changed.remove(refresh);
        preview.release();
        super.onDestroy();
    }

    private void render() {
        list.removeAllViews();
        TextView hint = new TextView(this);
        hint.setText("Toca una voz para oír cómo dice tu mensaje. Si eliges varias, se van turnando.");
        hint.setTextSize(16);
        hint.setTextColor(Palette.TEXT_DIM);
        hint.setPadding(Ui.dp(this, 24), Ui.dp(this, 4), Ui.dp(this, 24), Ui.dp(this, 12));
        list.addView(hint);
        List<String> general = AlarmStore.settings().voices;
        if (allowDefault) addRow(FIRST, "La de Configuración", Voices.labels(general), general);
        else addRow(FIRST, "Voz del sistema", "La que tenga puesta el móvil", Collections.emptyList());
        for (Voices.VoiceOption v : Voices.list()) addRow(v.id, v.label, v.region, Collections.singletonList(v.id));
        use.setText(selected.size() > 1 ? "Usar estas " + selected.size() + " voces" : "Usar esta voz");
    }

    private void addRow(String id, String title, String sub, List<String> voices) {
        View row = getLayoutInflater().inflate(R.layout.item_musica, list, false);
        boolean on = id.equals(FIRST) ? selected.isEmpty() : selected.contains(id);
        boolean sounding = preview != null && preview.isPlaying(id);
        ((TextView) row.findViewById(R.id.titulo)).setText(title);
        TextView subtitle = row.findViewById(R.id.autor);
        subtitle.setText(sub);
        subtitle.setVisibility(sub == null || sub.isEmpty() ? View.GONE : View.VISIBLE);
        ImageView icon = row.findViewById(R.id.icono);
        icon.setImageResource(sounding ? R.drawable.ic_pause : R.drawable.ic_play);
        icon.setBackground(Ui.pill(this, sounding ? palette.accent : palette.card, 0));
        icon.setImageTintList(Ui.tint(sounding ? palette.onAccent() : Palette.TEXT_MAIN));
        icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        icon.setContentDescription((sounding ? "Parar " : "Escuchar ") + title);
        // El botón redondo solo la escucha; el resto de la fila la elige (y la escucha) o la quita
        icon.setOnClickListener(v -> preview.toggle(id, voices, text));
        ImageView check = row.findViewById(R.id.elegida);
        check.setVisibility(on ? View.VISIBLE : View.GONE);
        check.setImageTintList(Ui.tint(palette.accent));
        row.setSelected(on);
        row.setOnClickListener(v -> {
            preview.stop();
            boolean removed = selected.remove(id);
            if (id.equals(FIRST)) selected.clear();
            else if (!removed) selected.add(id);
            if (!removed) preview.toggle(id, voices, text);
            render();
        });
        list.addView(row);
    }
}
