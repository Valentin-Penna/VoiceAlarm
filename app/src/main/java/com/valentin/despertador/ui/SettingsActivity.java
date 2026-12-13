package com.valentin.despertador.ui;

import android.app.Dialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import com.valentin.despertador.R;
import com.valentin.despertador.audio.AlarmSound;
import com.valentin.despertador.audio.Tracks;
import com.valentin.despertador.audio.VoiceCache;
import com.valentin.despertador.audio.Voices;
import com.valentin.despertador.data.AlarmStore;
import com.valentin.despertador.data.AppSettings;
import com.valentin.despertador.ui.widget.LineSlider;
import com.valentin.despertador.ui.widget.Stepper;
import com.valentin.despertador.ui.widget.WheelView;

import java.util.ArrayList;
import java.util.List;

/** Configuración: tiempos, alarma rápida, música y voces de serie, volúmenes y "Probar sonido". Se guarda sola al salir. */
public class SettingsActivity extends BaseActivity {
    private AppSettings saved;
    private int quick;
    private String music;
    private List<String> voices;
    private float musicVolume;
    private float voiceVolume;

    private Stepper duration;
    private Stepper interval;
    private Stepper snooze;
    private TextView quickText;
    private TextView musicText;
    private TextView voiceText;
    private TextView test;
    private AlarmSound preview;
    private final Runnable refreshTexts = this::refreshTexts;
    private final ActivityResultLauncher<Intent> pickVoices =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() != RESULT_OK || result.getData() == null) return;
                voices = result.getData().getStringArrayListExtra(VoiceActivity.EXTRA_VOICES);
                if (voices == null) voices = new ArrayList<>();
                refreshTexts();
            });
    private final ActivityResultLauncher<Intent> pickMusic =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() != RESULT_OK || result.getData() == null) return;
                music = result.getData().getStringExtra(MusicActivity.EXTRA_MUSIC);
                refreshTexts();
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ajustes);
        Ui.padForSystemBars(findViewById(R.id.raiz));
        saved = AlarmStore.settings();
        quick = saved.quickMinutes;
        music = saved.music;
        voices = new ArrayList<>(saved.voices);
        musicVolume = saved.musicVolume;
        voiceVolume = saved.voiceVolume;

        findViewById(R.id.barra).findViewById(R.id.volver).setOnClickListener(v -> finish());
        ((TextView) findViewById(R.id.barra).findViewById(R.id.titulo)).setText("Configuración");
        Ui.row(findViewById(R.id.disenos), "Colores", v -> startActivity(new Intent(this, DesignsActivity.class)))
                .setText(palette.name);

        snooze = findViewById(R.id.posponer);
        snooze.setUp(saved.snoozeMin, 1, 120, 1, "min");
        duration = findViewById(R.id.duracion);
        duration.setUp(saved.durationMin, 1, 180, 5, "min");
        interval = findViewById(R.id.intervalo);
        interval.setUp(saved.voiceIntervalSec, 1, 600, 5, "s");

        quickText = Ui.row(findViewById(R.id.rapida), "Alarma rápida", v -> editQuick());
        musicText = Ui.row(findViewById(R.id.musica), "Música", v -> pickMusic.launch(MusicActivity.intent(this, music, false)));
        voiceText = Ui.row(findViewById(R.id.voz), "Voz", v -> pickVoices.launch(VoiceActivity.intent(this, voices, false, VoiceCache.PREVIEW)));

        LineSlider musicSlider = findViewById(R.id.volumen_musica);
        musicSlider.setValue(musicVolume);
        musicSlider.setOnChange(value -> {
            musicVolume = value;
            if (preview != null) preview.setVolumes(musicVolume, voiceVolume);
        });
        LineSlider voiceSlider = findViewById(R.id.volumen_voz);
        voiceSlider.setValue(voiceVolume);
        voiceSlider.setOnChange(value -> {
            voiceVolume = value;
            if (preview != null) preview.setVolumes(musicVolume, voiceVolume);
        });

        test = findViewById(R.id.probar);
        test.setOnClickListener(v -> {
            if (preview != null) {
                stopPreview();
                return;
            }
            // Como la alarma de verdad: la música elegida y la frase con las voces
            // elegidas cada X segundos, hasta pulsar "Detener" o salir
            preview = new AlarmSound(this);
            preview.start(music, musicVolume, VoiceCache.PREVIEW, voices, voiceVolume,
                    interval.getValue());
            test.setText("Detener");
        });

        Voices.changed.add(refreshTexts);
        Tracks.changed.add(refreshTexts);
        refreshTexts();
    }

    /** Guarda los cambios al salir o al abrir otra pantalla. */
    @Override
    protected void onPause() {
        AppSettings s = AlarmStore.settings();
        s.durationMin = duration.getValue();
        s.voiceIntervalSec = interval.getValue();
        s.snoozeMin = snooze.getValue();
        s.quickMinutes = quick;
        s.music = music;
        boolean newVoices = !s.voices.equals(voices);
        s.voices = new ArrayList<>(voices);
        s.musicVolume = musicVolume;
        s.voiceVolume = voiceVolume;
        AlarmStore.saveSettings(s);
        if (newVoices) VoiceCache.prepareAll(this);
        super.onPause();
    }

    @Override
    protected void onStop() {
        stopPreview();
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        Voices.changed.remove(refreshTexts);
        Tracks.changed.remove(refreshTexts);
        super.onDestroy();
    }

    private void stopPreview() {
        if (preview != null) preview.release();
        preview = null;
        if (test != null) test.setText("Probar sonido");
    }

    private void refreshTexts() {
        quickText.setText(Format.duration(quick));
        musicText.setText(Tracks.title(music));
        voiceText.setText(Voices.labels(voices));
    }

    private void editQuick() {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_rapida, null, false);
        Dialog dialog = Dialogs.panel(this, view);
        WheelView hours = view.findViewById(R.id.horas);
        WheelView minutes = view.findViewById(R.id.minutos);
        hours.setStyle(56, 42, 22);
        minutes.setStyle(56, 42, 22);
        hours.setRange(24, false);
        minutes.setRange(60, true);
        hours.setValue(quick / 60);
        minutes.setValue(quick % 60);
        view.findViewById(R.id.cancelar).setOnClickListener(v -> dialog.dismiss());
        view.findViewById(R.id.aceptar).setOnClickListener(v -> {
            quick = Math.max(1, hours.getValue() * 60 + minutes.getValue());
            refreshTexts();
            dialog.dismiss();
        });
        dialog.show();
    }
}
