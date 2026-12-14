package com.valentin.despertador;

import android.Manifest;
import android.app.Dialog;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.valentin.despertador.alarm.Scheduler;
import com.valentin.despertador.audio.Voices;
import com.valentin.despertador.audio.VoicePreview;
import com.valentin.despertador.data.Alarm;
import com.valentin.despertador.data.AlarmStore;
import com.valentin.despertador.data.AppSettings;
import com.valentin.despertador.ui.BaseActivity;
import com.valentin.despertador.ui.Dialogs;
import com.valentin.despertador.ui.EditActivity;
import com.valentin.despertador.ui.Format;
import com.valentin.despertador.ui.SettingsActivity;
import com.valentin.despertador.ui.Ui;
import com.valentin.despertador.ui.widget.SkyView;
import com.valentin.despertador.ui.widget.ToggleView;
import com.valentin.despertador.ui.widget.WheelView;

import java.util.List;

/** Lista de alarmas. Al tocar una se despliega con la hora, la alarma rápida y el interruptor. */
public class MainActivity extends BaseActivity {
    private LinearLayout list;
    private TextView empty;
    private SkyView sky;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable refresh = this::render;
    /** Lo que falta para la próxima alarma se actualiza mientras se ve la pantalla. */
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            renderNext();
            handler.postDelayed(this, 10_000);
        }
    };

    private final ActivityResultLauncher<String> askNotifications =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        // El cielo llega hasta arriba del todo; el resto deja sitio a las barras del sistema
        View root = findViewById(R.id.raiz), header = findViewById(R.id.cabecera);
        View summary = findViewById(R.id.resumen), settings = findViewById(R.id.ajustes);
        root.setBackgroundColor(palette.hillFront);
        int headerHeight = Math.min(Ui.dp(this, 300), Math.round(getResources().getDisplayMetrics().heightPixels * 0.36f));
        int summaryTop = summary.getPaddingTop();
        int settingsTop = ((ViewGroup.MarginLayoutParams) settings.getLayoutParams()).topMargin;
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            root.setPadding(bars.left, 0, bars.right, bars.bottom);
            header.getLayoutParams().height = headerHeight + bars.top;
            summary.setPadding(summary.getPaddingLeft(), summaryTop + bars.top, summary.getPaddingRight(), 0);
            ((ViewGroup.MarginLayoutParams) settings.getLayoutParams()).topMargin = settingsTop + bars.top;
            header.requestLayout();
            return WindowInsetsCompat.CONSUMED;
        });
        sky = findViewById(R.id.cielo);
        list = findViewById(R.id.lista);
        empty = findViewById(R.id.vacia);

        settings.setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
        findViewById(R.id.anadir).setOnClickListener(v -> {
            // Las alarmas nuevas empiezan sonando todos los días
            Alarm alarm = new Alarm(AlarmStore.newId());
            for (int d = 1; d <= 7; d++) alarm.days.add(d);
            EditActivity.open(this, alarm, true);
        });

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
        Voices.load(this);
        askFullScreen();

        AlarmStore.changed.add(refresh);
        render();
    }

    @Override
    protected void onStart() {
        super.onStart();
        handler.post(tick);
    }

    @Override
    protected void onStop() {
        handler.removeCallbacks(tick);
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        AlarmStore.changed.remove(refresh);
        super.onDestroy();
    }

    /** Desde Android 14 hay que permitir que la alarma salga a pantalla completa. */
    private void askFullScreen() {
        if (Build.VERSION.SDK_INT < 34) return;
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm.canUseFullScreenIntent()) return;
        Dialogs.confirm(this, "Permiso necesario",
                "Para que la alarma aparezca en pantalla aunque el móvil esté bloqueado, "
                        + "activa las notificaciones a pantalla completa para VoiceAlarm.",
                "Activar",
                () -> startActivity(new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                        Uri.parse("package:" + getPackageName()))));
    }

    /** Arriba: cuánto falta para la próxima alarma y cuál es. */
    private void renderNext() {
        TextView label = findViewById(R.id.suena), left = findViewById(R.id.falta), which = findViewById(R.id.cual);
        Alarm next = null;
        long at = Long.MAX_VALUE;
        for (Alarm a : AlarmStore.alarms()) {
            Long trigger = Scheduler.nextTrigger(a);
            if (trigger != null && trigger < at) {
                at = trigger;
                next = a;
            }
        }
        label.setVisibility(next == null ? View.GONE : View.VISIBLE);
        which.setVisibility(next == null ? View.GONE : View.VISIBLE);
        left.setTextSize(next == null ? 30 : 44);
        if (next == null) {
            left.setText("Ninguna alarma encendida");
            sky.setDawn(0);
            return;
        }
        label.setText("Tu próxima alarma suena en:");
        left.setText(Format.until(at));
        which.setText("A las " + Format.timeOf(at) + (next.spoken().isEmpty() ? "" : ": " + next.spoken()));
        // El sol empieza a asomar 12 horas antes
        sky.setDawn(1 - (at - System.currentTimeMillis()) / (12 * 3_600_000f));
    }

    private void render() {
        renderNext();
        list.removeAllViews();
        List<Alarm> alarms = AlarmStore.alarms();
        empty.setVisibility(alarms.isEmpty() ? View.VISIBLE : View.GONE);
        LayoutInflater inflater = LayoutInflater.from(this);
        for (Alarm a : alarms) {
            View card = inflater.inflate(R.layout.item_alarma, list, false);
            ((TextView) card.findViewById(R.id.hora)).setText(Format.time(a.hour, a.minute));
            String alarmName = a.name.trim();
            ((TextView) card.findViewById(R.id.nombre)).setText(alarmName);
            ((TextView) card.findViewById(R.id.dias)).setText(Format.days(a.days));
            TextView says = card.findViewById(R.id.dice);
            says.setText(a.spoken());
            // Sin mensaje, la voz dice el título (si hay): no hace falta repetirlo debajo
            says.setVisibility(alarmName.equals(a.spoken()) ? View.GONE : View.VISIBLE);
            for (int id : new int[]{R.id.hora, R.id.nombre, R.id.textos}) card.findViewById(id).setAlpha(a.enabled ? 1f : 0.6f);
            TextView quick = card.findViewById(R.id.rapida);
            if (a.enabled && a.quickAt != null && a.quickAt > System.currentTimeMillis()) {
                quick.setText("Solo esta vez, a las " + Format.timeOf(a.quickAt));
                quick.setVisibility(View.VISIBLE);
            }
            ToggleView toggle = card.findViewById(R.id.interruptor);
            toggle.setChecked(a.enabled);
            toggle.setContentDescription("Alarma de las " + Format.time(a.hour, a.minute));
            toggle.setOnChange(on -> {
                Alarm updated = on ? a.copy() : a.withoutOverrides();
                updated.enabled = on;
                Scheduler.saveAndSchedule(this, updated);
                Ui.announce(this, updated);
            });
            card.setOnClickListener(v -> openPanel(a));
            list.addView(card);
        }
    }

    /** La alarma desplegada al tocarla: hora, alarma rápida, interruptor y botones. */
    private void openPanel(Alarm alarm) {
        AppSettings settings = AlarmStore.settings();
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_panel, null, false);
        Dialog dialog = Dialogs.panel(this, view);
        int[] time = {alarm.hour, alarm.minute};
        boolean[] enabled = {alarm.enabled};

        TextView hour = view.findViewById(R.id.hora);
        hour.setText(Format.time(alarm.hour, alarm.minute));
        ((TextView) view.findViewById(R.id.nombre)).setText(alarm.name);
        ((TextView) view.findViewById(R.id.dias)).setText(Format.days(alarm.days));

        ((TextView) view.findViewById(R.id.dice)).setText(alarm.spoken());
        if (alarm.spoken().isEmpty()) view.findViewById(R.id.fila_dice).setVisibility(View.GONE);
        ImageView listen = view.findViewById(R.id.escuchar);
        listen.setBackground(Ui.pill(this, palette.accent, 0));
        listen.setImageTintList(Ui.tint(palette.onAccent()));
        VoicePreview[] preview = new VoicePreview[1];
        preview[0] = new VoicePreview(this, () -> listen.setImageResource(
                preview[0].isPlaying("mensaje") ? R.drawable.ic_pause : R.drawable.ic_voz));
        listen.setOnClickListener(v -> preview[0].toggle("mensaje",
                alarm.voices != null ? alarm.voices : settings.voices, alarm.spoken()));
        dialog.setOnDismissListener(d -> preview[0].release());

        View quick = view.findViewById(R.id.rapida);
        quick.setBackground(Ui.pill(this, palette.border, 0));
        ((TextView) view.findViewById(R.id.rapida_texto)).setText("Sonar en " + Format.duration(settings.quickMinutes));

        ToggleView toggle = view.findViewById(R.id.interruptor);
        toggle.setChecked(alarm.enabled);
        toggle.setOnChange(on -> enabled[0] = on);

        WheelView hours = view.findViewById(R.id.horas);
        WheelView minutes = view.findViewById(R.id.minutos);
        hours.setStyle(60, 48, 22);
        minutes.setStyle(60, 48, 22);
        hours.setRange(24, true);
        minutes.setRange(60, true);
        hours.setValue(alarm.hour);
        minutes.setValue(alarm.minute);
        hours.setOnChange(h -> {
            time[0] = h;
            hour.setText(Format.time(time[0], time[1]));
        });
        minutes.setOnChange(m -> {
            time[1] = m;
            hour.setText(Format.time(time[0], time[1]));
        });

        view.findViewById(R.id.mas).setOnClickListener(v -> {
            dialog.dismiss();
            EditActivity.open(this, pending(alarm, time, enabled[0]), false);
        });
        view.findViewById(R.id.listo).setOnClickListener(v -> {
            Alarm updated = pending(alarm, time, enabled[0]);
            Scheduler.saveAndSchedule(this, updated);
            Ui.announce(this, updated);
            dialog.dismiss();
        });
        quick.setOnClickListener(v -> {
            long at = System.currentTimeMillis() + settings.quickMinutes * 60_000L;
            Dialogs.confirm(this, "Alarma rápida",
                    "Sonará en " + Format.duration(settings.quickMinutes) + ", a las " + Format.timeOf(at)
                            + ". ¿Programar esta alarma?",
                    "Programar",
                    () -> {
                        Alarm base = alarm.copy();
                        base.hour = time[0];
                        base.minute = time[1];
                        Scheduler.saveAndSchedule(this, Scheduler.withQuick(base, settings.quickMinutes));
                        dialog.dismiss();
                    });
        });
        dialog.show();
    }

    /** La alarma con los cambios del panel. Si cambia la hora o se apaga, se quita lo pendiente. */
    private static Alarm pending(Alarm alarm, int[] time, boolean enabled) {
        boolean changed = time[0] != alarm.hour || time[1] != alarm.minute;
        Alarm a = changed || !enabled ? alarm.withoutOverrides() : alarm.withOverridesOf(AlarmStore.get(alarm.id));
        a.hour = time[0];
        a.minute = time[1];
        a.enabled = enabled;
        return a;
    }
}
