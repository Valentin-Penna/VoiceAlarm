package com.valentin.despertador.ui;

import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.valentin.despertador.R;
import com.valentin.despertador.audio.Tracks;
import com.valentin.despertador.data.AlarmStore;

import java.util.ArrayList;
import java.util.List;

/** Elegir la música. Al tocar una canción se escucha y queda marcada; se confirma con el botón de abajo. */
public class MusicActivity extends BaseActivity {
    /** La música elegida; sin valor = la de Configuración. */
    public static final String EXTRA_MUSIC = "musica";
    private static final String EXTRA_DEFAULT = "con_predeterminada";
    private static final String[] GROUPS = {"Alegre", "Clásica", "Meditación", "Del móvil"};

    private String selected;
    private boolean allowDefault;
    private int group;
    private MediaPlayer player;
    /** La canción que se está escuchando (o null). */
    private String playing;

    private LinearLayout tabs;
    private LinearLayout list;
    private ScrollView scroll;
    private TextView use;
    private final Runnable refresh = this::render;

    /** @param allowDefault si se puede elegir "la de Configuración" (solo al editar una alarma) */
    public static Intent intent(Context c, String current, boolean allowDefault) {
        return new Intent(c, MusicActivity.class).putExtra(EXTRA_MUSIC, current).putExtra(EXTRA_DEFAULT, allowDefault);
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_musica);
        Ui.padForSystemBars(findViewById(R.id.raiz));
        allowDefault = getIntent().getBooleanExtra(EXTRA_DEFAULT, false);
        selected = state != null ? state.getString("elegida") : getIntent().getStringExtra(EXTRA_MUSIC);
        group = state != null ? state.getInt("grupo") : groupOf(selected);

        View bar = findViewById(R.id.barra);
        bar.findViewById(R.id.volver).setOnClickListener(v -> finish());
        ((TextView) bar.findViewById(R.id.titulo)).setText("Música");
        tabs = findViewById(R.id.pestanas);
        list = findViewById(R.id.lista);
        scroll = findViewById(R.id.scroll);
        use = findViewById(R.id.usar);
        use.setOnClickListener(v -> {
            setResult(RESULT_OK, new Intent().putExtra(EXTRA_MUSIC, selected));
            finish();
        });
        Tracks.changed.add(refresh);
        render();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putString("elegida", selected);
        out.putInt("grupo", group);
    }

    @Override
    protected void onStop() {
        stop();
        render();
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        Tracks.changed.remove(refresh);
        super.onDestroy();
    }

    private static List<Tracks.Track> tracks(int group) {
        if (group == Tracks.MOVIL) return Tracks.phoneTones();
        List<Tracks.Track> out = new ArrayList<>();
        for (Tracks.Track t : Tracks.SONGS) if (t.group == group) out.add(t);
        return out;
    }

    private static int groupOf(String id) {
        if (id == null) return 0;
        for (int g = 0; g < GROUPS.length; g++) for (Tracks.Track t : tracks(g)) if (Tracks.same(t.id, id)) return g;
        return 0;
    }

    private void render() {
        tabs.removeAllViews();
        for (int g = 0; g < GROUPS.length; g++) {
            int index = g;
            TextView tab = new TextView(this);
            tab.setText(GROUPS[g]);
            tab.setTextSize(14);
            tab.setGravity(Gravity.CENTER);
            tab.setTypeface(Ui.MEDIUM);
            tab.setTextColor(g == group ? palette.onAccent() : Palette.TEXT_DIM);
            tab.setBackground(g == group ? Ui.pill(this, palette.accent, 0) : null);
            tab.setSelected(g == group);
            tab.setOnClickListener(v -> {
                group = index;
                render();
                scroll.scrollTo(0, 0);
            });
            tabs.addView(tab, new LinearLayout.LayoutParams(0, Ui.dp(this, 48), 1));
        }
        list.removeAllViews();
        if (allowDefault) {
            String def = AlarmStore.settings().music;
            addRow(null, "La de Configuración", Tracks.title(def));
        }
        for (Tracks.Track t : tracks(group)) {
            // "La mañana (Grieg)" se enseña en dos líneas
            int cut = t.group != Tracks.MOVIL ? t.title.lastIndexOf(" (") : -1;
            if (cut > 0) addRow(t.id, t.title.substring(0, cut), t.title.substring(cut + 2, t.title.length() - 1));
            else addRow(t.id, t.title, null);
        }
        String title = selected == null ? "la de Configuración" : Tracks.title(selected).replaceAll(" \\([^)]*\\)$", "");
        use.setText("Usar " + title);
    }

    private boolean isSelected(String id) {
        return id == null || selected == null ? id == selected : Tracks.same(id, selected);
    }

    private void addRow(String id, String title, String sub) {
        View row = getLayoutInflater().inflate(R.layout.item_musica, list, false);
        boolean on = isSelected(id);
        boolean sounding = on && playing != null;
        ((TextView) row.findViewById(R.id.titulo)).setText(title);
        TextView subtitle = row.findViewById(R.id.autor);
        subtitle.setText(sub);
        subtitle.setVisibility(sub == null ? View.GONE : View.VISIBLE);
        ImageView icon = row.findViewById(R.id.icono);
        icon.setImageResource(sounding ? R.drawable.ic_pause : R.drawable.ic_play);
        icon.setBackground(Ui.pill(this, on ? palette.accent : palette.card, 0));
        icon.setImageTintList(Ui.tint(on ? palette.onAccent() : Palette.TEXT_MAIN));
        ImageView check = row.findViewById(R.id.elegida);
        check.setVisibility(on ? View.VISIBLE : View.GONE);
        check.setImageTintList(Ui.tint(palette.accent));
        row.setSelected(on);
        row.setOnClickListener(v -> {
            boolean pause = sounding;
            selected = id;
            stop();
            if (!pause) play(id != null ? id : AlarmStore.settings().music);
            render();
        });
        list.addView(row);
    }

    /** Se escucha con el volumen normal del móvil, no con el de alarma: elegir música no debe despertar a nadie. */
    private void play(String id) {
        MediaPlayer p = new MediaPlayer();
        try {
            p.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());
            p.setDataSource(this, Tracks.uri(id));
            p.setLooping(true);
            p.setOnPreparedListener(MediaPlayer::start);
            p.setOnErrorListener((mp, what, extra) -> {
                failed();
                return true;
            });
            p.prepareAsync();
            player = p;
            playing = id;
        } catch (Exception e) {
            p.release();
            failed();
        }
    }

    private void failed() {
        stop();
        render();
        Toast.makeText(this, "No se puede escuchar este sonido", Toast.LENGTH_SHORT).show();
    }

    private void stop() {
        if (player != null) player.release();
        player = null;
        playing = null;
    }
}
