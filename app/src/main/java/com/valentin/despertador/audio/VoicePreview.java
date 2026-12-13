package com.valentin.despertador.audio;

import android.content.Context;
import android.media.AudioAttributes;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.speech.tts.Voice;
import android.widget.Toast;

import java.util.List;
import java.util.Locale;

/**
 * Escuchar un mensaje antes de guardarlo. Suena con el volumen normal del móvil, no con el de alarma.
 * Con varias voces, lo dice una detrás de otra.
 */
public class VoicePreview {
    private final Context context;
    private final Runnable onChange;
    private final Handler main = new Handler(Looper.getMainLooper());
    private TextToSpeech tts;
    private boolean ready;
    /** Lo que se está escuchando (o null) */
    private String playing;
    private Runnable waiting;
    /** Cada vez que se escucha algo cambia, para no hacer caso a los avisos de lo anterior */
    private int turn;

    public VoicePreview(Context context, Runnable onChange) {
        this.context = context;
        this.onChange = onChange;
    }

    public boolean isPlaying(String key) {
        return key.equals(playing);
    }

    /** Empieza a decirlo o, si ya lo estaba diciendo, se calla. */
    public void toggle(String key, List<String> voiceIds, String text) {
        boolean wasPlaying = isPlaying(key);
        stop();
        if (wasPlaying) return;
        playing = key;
        onChange.run();
        Runnable say = () -> say(voiceIds, text);
        if (ready) {
            say.run();
            return;
        }
        waiting = say;
        if (tts != null) return;
        tts = new TextToSpeech(context.getApplicationContext(), status -> main.post(() -> {
            if (tts == null) return;
            if (status != TextToSpeech.SUCCESS) {
                tts.shutdown();
                tts = null;
                failed();
                return;
            }
            ready = true;
            tts.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build());
            tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                @Override
                public void onStart(String id) {
                }

                @Override
                public void onDone(String id) {
                    main.post(() -> {
                        if (id.equals("fin" + turn)) stop();
                    });
                }

                @Override
                @SuppressWarnings("deprecation")
                public void onError(String id) {
                    main.post(() -> {
                        if (id.endsWith("" + turn)) failed();
                    });
                }
            });
            if (waiting != null) waiting.run();
            waiting = null;
        }));
    }

    private void say(List<String> voiceIds, String text) {
        turn++;
        List<String> ids = VoiceCache.ids(voiceIds);
        for (int i = 0; i < ids.size(); i++) {
            Voice voice = Voices.find(tts, ids.get(i));
            if (voice != null) tts.setVoice(voice);
            else if (tts.setLanguage(Locale.forLanguageTag("es-ES")) < TextToSpeech.LANG_AVAILABLE) {
                failed();
                return;
            }
            String id = (i == ids.size() - 1 ? "fin" : "voz" + i + "-") + turn;
            if (tts.speak(text, TextToSpeech.QUEUE_ADD, new Bundle(), id) != TextToSpeech.SUCCESS) {
                failed();
                return;
            }
        }
    }

    private void failed() {
        stop();
        Toast.makeText(context, "El móvil no tiene ninguna voz en español instalada", Toast.LENGTH_LONG).show();
    }

    public void stop() {
        turn++;
        waiting = null;
        if (ready) tts.stop();
        if (playing == null) return;
        playing = null;
        onChange.run();
    }

    public void release() {
        stop();
        if (tts != null) tts.shutdown();
        tts = null;
        ready = false;
    }
}
