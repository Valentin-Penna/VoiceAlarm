package com.valentin.despertador.ui;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import com.valentin.despertador.R;
import com.valentin.despertador.alarm.Scheduler;
import com.valentin.despertador.audio.Tracks;
import com.valentin.despertador.audio.VoicePreview;
import com.valentin.despertador.audio.Voices;
import com.valentin.despertador.data.Alarm;
import com.valentin.despertador.data.AlarmStore;
import com.valentin.despertador.ui.widget.ToggleView;
import com.valentin.despertador.ui.widget.WheelView;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.TreeSet;

/** Editar una alarma ("Más opciones") o crear una nueva. */
public class EditActivity extends BaseActivity {
    private static final String DEFAULT = "La de Configuración";

    private Alarm initial;
    private boolean isNew;
    private int hour;
    private int minute;
    private TreeSet<Integer> days;
    private boolean shake;
    private String music;
    private List<String> voices;

    private EditText name;
    private EditText message;
    private TextView next;
    private TextView daysText;
    private TextView musicText;
    private TextView voiceText;
    private LinearLayout dayRow;
    private final Runnable refreshTexts = this::refreshTexts;
    private VoicePreview preview;
    private final ActivityResultLauncher<Intent> pickVoices =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() != RESULT_OK || result.getData() == null) return;
                voices = result.getData().getStringArrayListExtra(VoiceActivity.EXTRA_VOICES);
                refreshTexts();
            });
    private final ActivityResultLauncher<Intent> pickMusic =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() != RESULT_OK || result.getData() == null) return;
                music = result.getData().getStringExtra(MusicActivity.EXTRA_MUSIC);
                refreshTexts();
            });

    /** Abre la pantalla con una alarma (la guardada o la que viene del panel con cambios). */
    public static void open(Activity from, Alarm alarm, boolean isNew) {
        try {
            from.startActivity(new Intent(from, EditActivity.class)
                    .putExtra("alarma", alarm.toJson().toString())
                    .putExtra("nueva", isNew));
        } catch (Exception ignored) {
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_editar);
        Ui.padForSystemBars(findViewById(R.id.raiz));
        try {
            initial = Alarm.fromJson(new JSONObject(getIntent().getStringExtra("alarma")));
        } catch (Exception e) {
            finish();
            return;
        }
        isNew = getIntent().getBooleanExtra("nueva", false);
        // Si Android cerró la pantalla a medias, se sigue con lo que había escrito
        Alarm draft = initial;
        try {
            if (savedInstanceState != null) draft = Alarm.fromJson(new JSONObject(savedInstanceState.getString("borrador")));
        } catch (Exception ignored) {
        }
        hour = draft.hour;
        minute = draft.minute;
        days = new TreeSet<>(draft.days);
        shake = draft.shakeToSnooze;
        music = draft.music;
        voices = draft.voices != null ? new ArrayList<>(draft.voices) : null;

        OnBackPressedCallback back = new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                leave();
            }
        };
        getOnBackPressedDispatcher().addCallback(this, back);
        findViewById(R.id.volver).setOnClickListener(v -> leave());
        View delete = findViewById(R.id.eliminar);
        if (!isNew) {
            delete.setVisibility(View.VISIBLE);
            delete.setOnClickListener(v -> Dialogs.confirm(this, "Eliminar alarma",
                    "¿Seguro que quieres eliminar esta alarma?", "Eliminar", () -> {
                        Scheduler.cancel(this, initial.id);
                        AlarmStore.delete(initial.id);
                        finish();
                    }));
        }

        name = findViewById(R.id.nombre);
        name.setText(draft.name);
        Ui.tintCursor(name, palette.accent);
        message = findViewById(R.id.mensaje);
        message.setText(draft.message);
        Ui.tintCursor(message, palette.accent);
        ImageView listen = findViewById(R.id.escuchar);
        listen.setBackground(Ui.pill(this, palette.accent, 0));
        listen.setImageTintList(Ui.tint(palette.onAccent()));
        preview = new VoicePreview(this, () -> {
            boolean on = preview.isPlaying("mensaje");
            listen.setImageResource(on ? R.drawable.ic_pause : R.drawable.ic_voz);
            listen.setContentDescription(on ? "Parar" : "Escuchar el mensaje");
        });
        listen.setOnClickListener(v -> {
            String text = build().spoken();
            if (text.isEmpty()) Toast.makeText(this, "Escribe primero qué quieres que te diga", Toast.LENGTH_SHORT).show();
            else preview.toggle("mensaje", voices != null ? voices : AlarmStore.settings().voices, text);
        });

        WheelView hours = findViewById(R.id.horas);
        WheelView minutes = findViewById(R.id.minutos);
        hours.setStyle(58, 58, 26);
        minutes.setStyle(58, 58, 26);
        hours.setRange(24, true);
        minutes.setRange(60, true);
        hours.setValue(hour);
        minutes.setValue(minute);
        hours.setOnChange(h -> {
            hour = h;
            refreshTexts();
        });
        minutes.setOnChange(m -> {
            minute = m;
            refreshTexts();
        });
        next = findViewById(R.id.proxima);
        daysText = findViewById(R.id.repetir_texto);
        dayRow = findViewById(R.id.dias);
        drawDays();

        ToggleView shakeToggle = findViewById(R.id.movimiento_interruptor);
        shakeToggle.setChecked(shake);
        shakeToggle.setOnChange(on -> shake = on);
        findViewById(R.id.movimiento).setOnClickListener(v -> shakeToggle.performClick());

        musicText = Ui.row(findViewById(R.id.musica), "Música", v -> pickMusic.launch(MusicActivity.intent(this, music, true)));
        voiceText = Ui.row(findViewById(R.id.voz), "Voz", v -> pickVoices.launch(VoiceActivity.intent(this, voices, true, build().spoken())));

        findViewById(R.id.guardar).setOnClickListener(v -> {
            Alarm a = build().withOverridesOf(AlarmStore.get(initial.id));
            Scheduler.saveAndSchedule(this, a);
            Ui.announce(this, a);
            finish();
        });

        Voices.changed.add(refreshTexts);
        Tracks.changed.add(refreshTexts);
        refreshTexts();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        try {
            out.putString("borrador", build().toJson().toString());
        } catch (Exception ignored) {
        }
    }

    /** Al volver atrás con cambios, pregunta antes de perderlos. */
    private void leave() {
        Alarm a = build();
        boolean same = a.name.equals(initial.name.trim()) && a.message.equals(initial.message.trim())
                && a.hour == initial.hour && a.minute == initial.minute && a.days.equals(initial.days)
                && a.shakeToSnooze == initial.shakeToSnooze
                && Objects.equals(a.music, initial.music) && Objects.equals(a.voices, initial.voices);
        if (same) finish();
        else Dialogs.confirm(this, "Salir sin guardar", "Se perderán los cambios de esta alarma.", "Salir", this::finish);
    }

    @Override
    protected void onStop() {
        if (preview != null) preview.stop();
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        if (preview != null) preview.release();
        Voices.changed.remove(refreshTexts);
        Tracks.changed.remove(refreshTexts);
        super.onDestroy();
    }

    private Alarm build() {
        Alarm a = initial.copy();
        a.name = name.getText().toString().trim();
        a.hour = hour;
        a.minute = minute;
        a.message = message.getText().toString().trim();
        a.days = new TreeSet<>(days);
        a.shakeToSnooze = shake;
        a.music = music;
        a.voices = voices != null ? new ArrayList<>(voices) : null;
        a.enabled = true;
        boolean timeChanged = hour != initial.hour || minute != initial.minute || !days.equals(initial.days);
        if (timeChanged || isNew) {
            a = a.withoutOverrides();
            a.enabled = true;
        }
        return a;
    }

    private void refreshTexts() {
        Long trigger = Scheduler.nextTrigger(build());
        if (trigger != null) {
            next.setText("Suena en " + Format.until(trigger));
        }
        daysText.setText(Format.days(days));
        musicText.setText(music != null ? Tracks.title(music) : DEFAULT);
        voiceText.setText(voices != null ? Voices.labels(voices) : DEFAULT);
    }

    /** Los siete días: se tocan para marcarlos. Sin ninguno, la alarma suena una sola vez. */
    private void drawDays() {
        String[] letters = {"L", "M", "X", "J", "V", "S", "D"};
        String[] names = {"Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo"};
        dayRow.removeAllViews();
        for (int i = 0; i < 7; i++) {
            int day = i + 1;
            boolean on = days.contains(day);
            TextView circle = new TextView(this);
            circle.setText(letters[i]);
            circle.setTextSize(17);
            circle.setTypeface(Ui.MEDIUM);
            circle.setGravity(Gravity.CENTER);
            circle.setTextColor(on ? palette.onAccent() : Palette.TEXT_DIM);
            circle.setBackground(Ui.pill(this, on ? palette.accent : palette.card, 0));
            circle.setContentDescription(names[i]);
            circle.setSelected(on);
            circle.setOnClickListener(v -> {
                if (!days.remove(day)) days.add(day);
                drawDays();
                refreshTexts();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Ui.dp(this, 46), 1);
            lp.leftMargin = lp.rightMargin = Ui.dp(this, 3);
            dayRow.addView(circle, lp);
        }
    }
}
