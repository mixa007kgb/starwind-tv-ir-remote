package com.misha.kgbremote;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.hardware.ConsumerIrManager;
import android.os.Bundle;
import android.os.Vibrator;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * ИК-пульт для STARWIND SW-LED43UA403.
 * Коды взяты из ir_table.bin прошивки телевизора.
 * Проверено: NEC, биты LSB-first, дополнения как в таблице.
 */
public class MainActivity extends Activity {

    private static final int C_BG      = 0xFF07070A;
    private static final int C_BTN     = 0xFF16161D;
    private static final int C_BTN_EDGE= 0xFF262632;
    private static final int C_TEXT    = 0xFFF2F2F5;
    private static final int C_RED     = 0xFFC8102E;
    private static final int C_DIM     = 0xFF7A7A88;

    private ConsumerIrManager ir;
    private Vibrator vib;
    private TextView status;

    private int dp(float v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private GradientDrawable shape(int color, int radiusDp, int edgeColor, int edgeDp) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.RECTANGLE);
        g.setColor(color);
        g.setCornerRadius(dp(radiusDp));
        if (edgeDp > 0) g.setStroke(dp(edgeDp), edgeColor);
        return g;
    }

    // ---------- коды из прошивки ----------
    private static final int A = 0x00, NA = 0x7F;   // адрес навигации
    private static final int B = 0x20, NB = 0xDF;   // адрес цифр/громкости

    private TextView makeKey(String label, int sizeSp, final int addr, final int naddr,
                             final int cmd, final int ncmd, boolean accent, boolean round) {
        final TextView b = new TextView(this);
        b.setText(label);
        b.setTextColor(accent ? Color.WHITE : C_TEXT);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp);
        b.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        b.setGravity(Gravity.CENTER);
        b.setClickable(true);
        b.setFocusable(true);
        b.setBackground(shape(accent ? C_RED : C_BTN, round ? 100 : 14,
                accent ? C_RED : C_BTN_EDGE, 1));

        b.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN) {
                    v.setAlpha(0.55f);
                } else if (e.getAction() == MotionEvent.ACTION_UP
                        || e.getAction() == MotionEvent.ACTION_CANCEL) {
                    v.setAlpha(1f);
                }
                return false;
            }
        });

        b.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                send(label, addr, naddr, cmd, ncmd);
            }
        });
        return b;
    }

    private LinearLayout row() {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER);
        return r;
    }

    private View spacer() {
        TextView t = new TextView(this);
        t.setText("");
        return t;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ir = (ConsumerIrManager) getSystemService(Context.CONSUMER_IR_SERVICE);
        try { vib = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE); } catch (Throwable ignored) {}

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(C_BG);
        root.setPadding(dp(18), dp(22), dp(18), dp(18));

        TextView title = new TextView(this);
        title.setText("SW-LED43UA403");
        title.setTextColor(C_RED);
        title.setTextSize(20);
        title.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        title.setLetterSpacing(0.26f);
        root.addView(title);

        TextView sub = new TextView(this);
        boolean hasIr = (ir != null && ir.hasIrEmitter());
        sub.setText(hasIr ? "ИК-ПУЛЬТ · STARWIND" : "ИК-передатчик не найден");
        sub.setTextColor(hasIr ? C_DIM : C_RED);
        sub.setTextSize(11);
        sub.setLetterSpacing(0.12f);
        sub.setPadding(0, 0, 0, dp(12));
        root.addView(sub);

        // ---------- верхний ряд: питание, домой, назад ----------
        LinearLayout top = row();
        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, dp(46), 1f);
        lp1.setMargins(dp(4), 0, dp(4), 0);
        top.addView(makeKey("ПИТАНИЕ", 13, A, NA, 0xBD, 0x42, true, false), lp1);
        top.addView(makeKey("ДОМОЙ", 13, A, NA, 0xE6, 0x19, false, false),
                new LinearLayout.LayoutParams(0, dp(46), 1f));
        top.addView(makeKey("НАЗАД", 13, A, NA, 0xDA, 0x25, false, false),
                new LinearLayout.LayoutParams(0, dp(46), 1f));
        root.addView(top);

        // ---------- крестовина ----------
        LinearLayout pad = new LinearLayout(this);
        pad.setOrientation(LinearLayout.VERTICAL);
        pad.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams padLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        padLp.topMargin = dp(14);
        root.addView(pad, padLp);

        int cell = dp(58);

        LinearLayout r1 = row();
        r1.addView(spacer(), new LinearLayout.LayoutParams(0, cell, 1f));
        r1.addView(makeKey("▲", 22, A, NA, 0xD3, 0x2C, false, false),
                new LinearLayout.LayoutParams(cell, cell));
        r1.addView(spacer(), new LinearLayout.LayoutParams(0, cell, 1f));
        pad.addView(r1);

        LinearLayout r2 = row();
        r2.addView(makeKey("◀", 22, A, NA, 0xD5, 0x2A, false, false),
                new LinearLayout.LayoutParams(cell, cell));
        LinearLayout.LayoutParams okLp = new LinearLayout.LayoutParams(cell, cell);
        okLp.setMargins(dp(10), dp(6), dp(10), dp(6));
        r2.addView(makeKey("OK", 20, A, NA, 0xD6, 0x29, true, true), okLp);
        r2.addView(makeKey("▶", 22, A, NA, 0xD7, 0x28, false, false),
                new LinearLayout.LayoutParams(cell, cell));
        pad.addView(r2);

        LinearLayout r3 = row();
        r3.addView(spacer(), new LinearLayout.LayoutParams(0, cell, 1f));
        r3.addView(makeKey("▼", 22, A, NA, 0xD9, 0x26, false, false),
                new LinearLayout.LayoutParams(cell, cell));
        r3.addView(spacer(), new LinearLayout.LayoutParams(0, cell, 1f));
        pad.addView(r3);

        // ---------- низ: звук, каналы, меню ----------
        LinearLayout vol = row();
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(0, dp(46), 1f);
        vlp.setMargins(dp(4), dp(6), dp(4), dp(4));
        vol.addView(makeKey("ГРОМКОСТЬ +", 11, A, NA, 0x1B, 0xE4, false, false), vlp);
        vol.addView(makeKey("ГРОМКОСТЬ −", 11, B, NB, 0x40, 0xBF, false, false), vlp);
        vol.addView(makeKey("БЕЗ ЗВУКА", 11, A, NA, 0xBE, 0x41, false, false), vlp);
        root.addView(vol);

        LinearLayout ch = row();
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, dp(46), 1f);
        clp.setMargins(dp(4), 0, dp(4), 0);
        ch.addView(makeKey("КАНАЛ +", 12, B, NB, 0x55, 0xAA, false, false), clp);
        ch.addView(makeKey("КАНАЛ −", 12, B, NB, 0x5A, 0xA5, false, false), clp);
        ch.addView(makeKey("МЕНЮ", 12, A, NA, 0xD2, 0x2D, false, false), clp);
        root.addView(ch);

        // ---------- источники сигнала: строка 1 ----------
        LinearLayout src1 = row();
        LinearLayout.LayoutParams s1lp = new LinearLayout.LayoutParams(0, dp(40), 1f);
        s1lp.setMargins(dp(4), dp(6), dp(4), 0);

        src1.addView(makeKey("ИСТОЧНИК", 11, A, NA, 0xD4, 0xD4 ^ 0xFF, false, false), s1lp);
        src1.addView(makeKey("ТВ ЦИФР", 11, A, NA, 0xBF, 0xBF ^ 0xFF, false, false), s1lp);
        src1.addView(makeKey("ТВ АНАЛ", 11, A, NA, 0xC2, 0xC2 ^ 0xFF, false, false), s1lp);
        src1.addView(makeKey("USB", 11, A, NA, 0xCC, 0xCC ^ 0xFF, false, false), s1lp);
        root.addView(src1);

        // ---------- источники сигнала: строка 2 ----------
        LinearLayout src2 = row();
        LinearLayout.LayoutParams s2lp = new LinearLayout.LayoutParams(0, dp(40), 1f);
        s2lp.setMargins(dp(4), dp(6), dp(4), 0);
        src2.addView(makeKey("HDMI 1", 11, A, NA, 0xC8, 0xC8 ^ 0xFF, false, false), s2lp);
        src2.addView(makeKey("HDMI 2", 11, A, NA, 0xC9, 0xC9 ^ 0xFF, false, false), s2lp);
        src2.addView(makeKey("HDMI 3", 11, A, NA, 0xCA, 0xCA ^ 0xFF, false, false), s2lp);
        src2.addView(makeKey("AV", 11, A, NA, 0xC5, 0xC5 ^ 0xFF, false, false), s2lp);
        root.addView(src2);

        status = new TextView(this);
        status.setText(hasIr ? "готов" : "нет ИК-передатчика");
        status.setTextColor(C_DIM);
        status.setTextSize(11);
        status.setGravity(Gravity.CENTER);
        status.setPadding(0, dp(6), 0, 0);
        root.addView(status);

        // ScrollView-обёртка: если экран невысокий, содержимое прокручивается,
        // а не обрезается снизу (LinearLayout фиксированные высоты не сжимает).
        android.widget.ScrollView scroll = new android.widget.ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(C_BG);
        scroll.addView(root, new android.widget.ScrollView.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT));
        setContentView(scroll);
    }

    private void send(String label, int addr, int naddr, int cmd, int ncmd) {
        if (ir == null || !ir.hasIrEmitter()) {
            status.setText("ИК-передатчик недоступен");
            return;
        }
        int[] pattern = buildPattern(new int[]{addr, naddr, cmd, cmd ^ 0xFF});
        try {
            ir.transmit(38000, pattern);
            status.setText(label + "  ·  " + String.format("%02X %02X %02X %02X", addr, naddr, cmd, cmd ^ 0xFF));
            try { if (vib != null) vib.vibrate(14); } catch (Throwable ignored) {}
        } catch (Throwable t) {
            status.setText("ошибка: " + t.getClass().getSimpleName());
        }
    }

    /** NEC: 9000/4500, 4 байта, каждый младшим битом вперёд. */
    private int[] buildPattern(int[] bytes) {
        int[] p = new int[2 + 64 + 2];
        int i = 0;
        p[i++] = 9000;
        p[i++] = 4500;
        for (int b = 0; b < 4; b++) {
            int v = bytes[b] & 0xFF;
            for (int bit = 0; bit < 8; bit++) {
                p[i++] = 560;
                p[i++] = (((v >>> bit) & 1) == 1) ? 1690 : 560;
            }
        }
        p[i++] = 560;
        p[i] = 20000;
        return p;
    }
}
