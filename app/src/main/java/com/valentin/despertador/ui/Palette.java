package com.valentin.despertador.ui;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;

import androidx.core.graphics.ColorUtils;

import com.valentin.despertador.data.AlarmStore;

import java.util.Arrays;
import java.util.List;

/** Un diseño (tema de color) de la app. */
public final class Palette {
    public static final int TEXT_MAIN = 0xFFF2F4F8;
    public static final int TEXT_DIM = 0xFFB5C2D3;
    public static final int TEXT_FAINT = 0xFF8FA0B6;
    /** Línea de debajo de los campos */
    public static final int LINE = 0x66B5C2D3;

    public static final List<Palette> ALL = Arrays.asList(
            new Palette("amanecer", "Amanecer", 0xFFFFB37A, 0xFF0F2036, 0xFF12263A, 0xFF28425F, 0xFF3F5B7C,
                    new int[]{0xFF0C1A30, 0xFF1D3A5C, 0xFF7D6F83, 0xFFF2A272}, 0xFF24405A, 0xFFFFD9A3,
                    new int[]{0xFF78B4DC, 0xFFBFDCEA, 0xFFFFE3B8, 0xFFFFE3B8}, 0xFF5D8F7B, 0xFF2F5F52, 0xFFFFF3CF, 0xFF10283A),
            new Palette("cian", "Mar", 0xFF7FDCE6,
                    new int[]{0xFF061A2B, 0xFF0B3F5C, 0xFF2C7F93, 0xFFA8DCCB}, 0xFF14495C, 0xFF0B2433, 0xFFEAF7E4,
                    new int[]{0xFF5FB8D6, 0xFFA5DDE3, 0xFFFBF0D0, 0xFFFBF0D0}, 0xFF3E8F97, 0xFF1F5C68, 0xFFFFF6DA, 0xFF0A2733),
            new Palette("violeta", "Crepúsculo", 0xFFD0A8FF,
                    new int[]{0xFF150F33, 0xFF3A2468, 0xFF8C4F95, 0xFFF2A0A8}, 0xFF3A2A63, 0xFF1A1438, 0xFFFFD3C4,
                    new int[]{0xFFA99BE0, 0xFFD9C4EC, 0xFFFFDCD2, 0xFFFFDCD2}, 0xFF7D6AAE, 0xFF4A3C7A, 0xFFFFEDE4, 0xFF21173F),
            new Palette("esmeralda", "Bosque", 0xFF8FE0A8,
                    new int[]{0xFF07181C, 0xFF0F3B3C, 0xFF2F7A62, 0xFFC9DC9A}, 0xFF1B4A41, 0xFF0C2622, 0xFFF6F0B8,
                    new int[]{0xFF84C7BD, 0xFFCBE6CE, 0xFFFBF3C8, 0xFFFBF3C8}, 0xFF4F9470, 0xFF28604A, 0xFFFFF9D6, 0xFF0D2B24),
            new Palette("ambar", "Desierto", 0xFFFFC162,
                    new int[]{0xFF1E1320, 0xFF55283A, 0xFFB5583F, 0xFFF9B55C}, 0xFF5A2F33, 0xFF2A171C, 0xFFFFE7A8,
                    new int[]{0xFF8CC0CF, 0xFFF4DDB4, 0xFFFFE6B0, 0xFFFFE6B0}, 0xFFC07A4A, 0xFF7E4630, 0xFFFFF4D2, 0xFF33191A),
            new Palette("rosa", "Cerezo", 0xFFFF9EBF,
                    new int[]{0xFF23122B, 0xFF5A2A55, 0xFFB85C86, 0xFFFFC0B5}, 0xFF512B50, 0xFF28162F, 0xFFFFE3D6,
                    new int[]{0xFFEBA9C5, 0xFFF9CCD6, 0xFFFFEBDD, 0xFFFFEBDD}, 0xFFB5688C, 0xFF743F63, 0xFFFFF3EA, 0xFF351A35),
            new Palette("azul", "Medianoche", 0xFF8DB4FF,
                    new int[]{0xFF060B20, 0xFF10245A, 0xFF2F55A0, 0xFF8FB4E8}, 0xFF1B3268, 0xFF0C1636, 0xFFEEF3FF,
                    new int[]{0xFF7FADEC, 0xFFB3D0F7, 0xFFEEF4FF, 0xFFEEF4FF}, 0xFF4870B0, 0xFF274577, 0xFFF4F8FF, 0xFF0C1A3A),
            new Palette("rojo", "Atardecer", 0xFFFF8E78,
                    new int[]{0xFF1D0F1E, 0xFF5B1E35, 0xFFC0413F, 0xFFFF9A5A}, 0xFF4F2034, 0xFF25121F, 0xFFFFCF8A,
                    new int[]{0xFFF3A48E, 0xFFFBCDB0, 0xFFFFE9C9, 0xFFFFE9C9}, 0xFFA8504E, 0xFF6B2F3B, 0xFFFFF0D8, 0xFF351420),
            new Palette("grafito", "Niebla", 0xFFE3E7E8,
                    new int[]{0xFF101418, 0xFF2A3239, 0xFF66727A, 0xFFC3C9C9}, 0xFF343D44, 0xFF191F24, 0xFFF4F2EA,
                    new int[]{0xFFA9B7BF, 0xFFD3DBDD, 0xFFF2F1EA, 0xFFF2F1EA}, 0xFF7C8A8E, 0xFF4B575C, 0xFFFAF8F0, 0xFF1A2126)
    );

    public final String id;
    public final String name;
    public final int accent;
    public final int bgTop;
    public final int bgBottom;
    public final int card;
    public final int border;
    /** Cielo de noche y de día, de arriba abajo */
    public final int[] night;
    public final int[] day;
    public final int sun;
    public final int hillBack;
    /** Montaña de delante: también es el fondo de la lista */
    public final int hillFront;
    public final int dayHillBack;
    public final int dayHillFront;
    /** Sol y botón de retrasar cuando es de día, y el texto de encima */
    public final int dayPaper;
    public final int dayInk;

    /** Cada diseño es un paisaje; el fondo, las fichas y los bordes salen de sus montañas. */
    private Palette(String id, String name, int accent, int[] night, int hillBack, int hillFront, int sun,
                    int[] day, int dayHillBack, int dayHillFront, int dayPaper, int dayInk) {
        this(id, name, accent, mix(hillFront, Color.BLACK, 0.15f), hillFront, mix(hillBack, Color.WHITE, 0.05f),
                mix(hillBack, Color.WHITE, 0.18f), night, hillBack, sun, day, dayHillBack, dayHillFront, dayPaper, dayInk);
    }

    private static int mix(int a, int b, float amount) {
        return ColorUtils.blendARGB(a, b, amount);
    }

    private Palette(String id, String name, int accent, int bgTop, int bgBottom, int card, int border,
                    int[] night, int hillBack, int sun, int[] day, int dayHillBack, int dayHillFront, int dayPaper, int dayInk) {
        this.id = id;
        this.name = name;
        this.accent = accent;
        this.bgTop = bgTop;
        this.bgBottom = bgBottom;
        this.card = card;
        this.border = border;
        this.night = night;
        this.day = day;
        this.sun = sun;
        this.hillBack = hillBack;
        this.hillFront = bgBottom;
        this.dayHillBack = dayHillBack;
        this.dayHillFront = dayHillFront;
        this.dayPaper = dayPaper;
        this.dayInk = dayInk;
    }

    /** Texto sobre el color principal: oscuro, porque todos los colores son claros. */
    public int onAccent() {
        return ColorUtils.calculateLuminance(accent) > 0.18 ? 0xFF1A1714 : Color.WHITE;
    }

    public GradientDrawable background() {
        return new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{bgTop, bgBottom});
    }

    public static Palette of(String id) {
        for (Palette p : ALL) if (p.id.equals(id)) return p;
        return ALL.get(0);
    }

    public static Palette current() {
        return of(AlarmStore.settings().theme);
    }
}
