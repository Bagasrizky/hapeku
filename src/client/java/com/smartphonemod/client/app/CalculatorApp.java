package com.smartphonemod.client.app;

import com.smartphonemod.client.Lang;
import com.smartphonemod.client.PhoneApp;
import com.smartphonemod.client.PhoneContext;
import com.smartphonemod.client.ui.Draw;
import com.smartphonemod.client.ui.Theme;
import com.smartphonemod.client.ui.Ui;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.math.BigDecimal;
import java.math.MathContext;

/** Kalkulator desimal presisi (BigDecimal): + - * /, %, +/-, hapus, koma. */
public class CalculatorApp implements PhoneApp {
    private String display = "0";
    private String expr = "";
    private BigDecimal acc;
    private char op;
    private boolean fresh = true;
    private boolean error;

    private BigDecimal value() {
        try {
            return new BigDecimal(display);
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }

    private static String fmt(BigDecimal v) {
        String s = v.stripTrailingZeros().toPlainString();
        if (s.length() > 12) s = new BigDecimal(s).round(new MathContext(8)).stripTrailingZeros().toString();
        return s;
    }

    private void compute() {
        BigDecimal b = value();
        BigDecimal r = acc == null ? b : acc;
        switch (op) {
            case '+' -> r = r.add(b);
            case '-' -> r = r.subtract(b);
            case '*' -> r = r.multiply(b);
            case '/' -> {
                if (b.signum() == 0) {
                    error = true;
                    return;
                }
                r = r.divide(b, MathContext.DECIMAL64);
            }
            default -> r = b;
        }
        acc = r;
        display = fmt(r);
    }

    private void press(String k) {
        if (error && !k.equals("C")) return;
        char ch = k.charAt(0);
        if (Character.isDigit(ch)) {
            if (fresh) {
                display = k;
                fresh = false;
            } else if (display.replace("-", "").replace(".", "").length() < 12) {
                display = display.equals("0") ? k : display + k;
            }
            return;
        }
        switch (k) {
            case "." -> {
                if (fresh) {
                    display = "0.";
                    fresh = false;
                } else if (!display.contains(".")) display += ".";
            }
            case "<" -> {
                if (!fresh && display.length() > 1) display = display.substring(0, display.length() - 1);
                else display = "0";
                if (display.equals("-")) display = "0";
            }
            case "C" -> {
                display = "0";
                expr = "";
                acc = null;
                op = 0;
                fresh = true;
                error = false;
            }
            case "+/-" -> display = display.startsWith("-") ? display.substring(1) : (display.equals("0") ? "0" : "-" + display);
            case "%" -> {
                display = fmt(value().divide(BigDecimal.valueOf(100)));
                fresh = true;
            }
            case "=" -> {
                if (op != 0) {
                    expr = (acc == null ? "" : fmt(acc)) + " " + op + " " + display + " =";
                    compute();
                    op = 0;
                }
                fresh = true;
            }
            default -> { // + - * /
                if (op != 0 && !fresh) compute();
                else acc = value();
                if (!error) {
                    op = ch;
                    expr = fmt(acc) + " " + k;
                }
                fresh = true;
            }
        }
    }

    @Override
    public void init(PhoneContext c) {
        Theme t = c.theme();
        String[] keys = {"C", "+/-", "%", "/", "7", "8", "9", "*", "4", "5", "6", "-", "1", "2", "3", "+", "0", ".", "<", "="};
        int kw = (c.w - 10) / 4, kh = Math.min(26, (c.h - 56) / 5);
        for (int i = 0; i < keys.length; i++) {
            final String k = keys[i];
            boolean isOp = "/*-+=".contains(k);
            int x = c.x + 4 + (i % 4) * (kw + 1), y = c.y + 52 + (i / 4) * (kh + 2);
            c.add(isOp ? Ui.accent(t, x, y, kw, kh, k, 0xFFF59E0B, () -> press(k)) : Ui.button(t, x, y, kw, kh, k, () -> press(k)));
        }
    }

    @Override
    public void render(PhoneContext c, GuiGraphicsExtractor g, int mx, int my) {
        Theme t = c.theme();
        Draw.rrect(g, c.x + 4, c.y + 4, c.w - 8, 44, 6, t.surface);
        Draw.rtext(g, c.font(), expr, c.x + c.w - 8, c.y + 8, t.dim);
        if (error) {
            Draw.rtext(g, c.font(), Lang.t("Error: divide by 0"), c.x + c.w - 8, c.y + 30, 0xFFEF4444);
            return;
        }
        int scale = 3;
        while (scale > 1 && Draw.bigWidth(display, scale) > c.w - 16) scale--;
        if (Draw.bigWidth(display, scale) > c.w - 16) Draw.rtext(g, c.font(), display, c.x + c.w - 8, c.y + 30, t.text);
        else Draw.bigText(g, display, c.x + c.w - 8 - Draw.bigWidth(display, scale), c.y + 24, scale, t.text);
    }
}
