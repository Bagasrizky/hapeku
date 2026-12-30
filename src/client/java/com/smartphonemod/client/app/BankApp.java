package com.smartphonemod.client.app;

import com.google.gson.JsonObject;
import com.smartphonemod.client.ClientState;
import com.smartphonemod.client.Lang;
import com.smartphonemod.client.PhoneApp;
import com.smartphonemod.client.PhoneContext;
import com.smartphonemod.client.ui.Draw;
import com.smartphonemod.client.ui.Fmt;
import com.smartphonemod.client.ui.Theme;
import com.smartphonemod.client.ui.Ui;
import com.smartphonemod.data.PhoneProfile;
import com.smartphonemod.data.Regions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/**
 * Bank: saldo uang digital per pemain (mata uang sesuai region), transfer antar pemain dengan konversi kurs,
 * setor/tarik lewat item (zamrud 10 USD, berlian 50, emas 4, besi 1), riwayat dan kurs.
 */
public class BankApp implements PhoneApp {
    private static final String[] POPULAR = {"USD", "EUR", "GBP", "IDR", "MYR", "SGD", "AUD", "JPY", "CAD", "NZD", "KRW", "CNY", "INR", "THB", "PHP", "BRL", "MXN", "CHF"};

    private String page = "home";
    private int scroll;
    private ClientState.PlayerEntry target;
    private String amount = "";

    private static PhoneProfile.Bank bank() {
        return ClientState.profile.bank;
    }

    private static String fmt(long minor) {
        return Regions.format(minor, bank().currency);
    }

    private static long usdToMine(long usdMinor) {
        return Regions.convert(usdMinor, "USD", bank().currency, ClientState.rates);
    }

    private static int have(Item item) {
        var p = Minecraft.getInstance().player;
        if (p == null) return 0;
        int n = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            if (p.getInventory().getItem(i).is(item)) n += p.getInventory().getItem(i).getCount();
        }
        return n;
    }

    private void go(PhoneContext c, String p) {
        page = p;
        scroll = 0;
        c.rebuild();
    }

    private void pager(PhoneContext c, Theme t) {
        int by = c.y + c.h - 20;
        c.add(Ui.chip(t, c.x + 4, by, 20, 16, "^", false, () -> {
            scroll = Math.max(0, scroll - 1);
            c.rebuild();
        }));
        c.add(Ui.chip(t, c.x + 26, by, 20, 16, "v", false, () -> {
            scroll++;
            c.rebuild();
        }));
    }

    @Override
    public void init(PhoneContext c) {
        Theme t = c.theme();
        if (!bank().opened) return;
        switch (page) {
            case "transfer" -> initPick(c, t);
            case "amount" -> initAmount(c, t);
            case "deposit" -> initDeposit(c, t);
            case "withdraw" -> initWithdraw(c, t);
            case "history", "rates" -> pager(c, t);
            default -> {
                int w = (c.w - 12) / 2, y = c.y + 74;
                c.add(Ui.accent(t, c.x + 4, y, w, 22, Lang.t("Transfer"), t.accent, () -> {
                    c.send("request_players");
                    go(c, "transfer");
                }));
                c.add(Ui.button(t, c.x + 8 + w, y, w, 22, Lang.t("History"), () -> go(c, "history")));
                c.add(Ui.button(t, c.x + 4, y + 26, w, 22, Lang.t("Deposit"), () -> go(c, "deposit")));
                c.add(Ui.button(t, c.x + 8 + w, y + 26, w, 22, Lang.t("Withdraw"), () -> go(c, "withdraw")));
                c.add(Ui.button(t, c.x + 4, y + 52, c.w - 8, 22, Lang.t("Exchange rates"), () -> {
                    c.send("bank_sync");
                    go(c, "rates");
                }));
            }
        }
    }

    private void initPick(PhoneContext c, Theme t) {
        List<ClientState.PlayerEntry> list = new ArrayList<>();
        for (ClientState.PlayerEntry p : ClientState.players) if (p.bank()) list.add(p);
        int rh = 24, top = c.y + 16, visible = (c.h - 16 - 24) / rh;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, list.size() - visible)));
        for (int i = 0; i < visible && scroll + i < list.size(); i++) {
            ClientState.PlayerEntry p = list.get(scroll + i);
            c.add(Ui.row(t, c.x + 4, top + i * rh, c.w - 8, rh - 2, p.name(), p.cur() + (p.online() ? "  - " + Lang.t("online") : ""), () -> {
                target = p;
                amount = "";
                go(c, "amount");
            }));
        }
        pager(c, t);
    }

    private void initAmount(PhoneContext c, Theme t) {
        String[] keys = {"1", "2", "3", "4", "5", "6", "7", "8", "9", ".", "0", "<"};
        int kw = (c.w - 12) / 3, kh = 18, y0 = c.y + 52;
        for (int i = 0; i < 12; i++) {
            final String k = keys[i];
            c.add(Ui.button(t, c.x + 4 + (i % 3) * (kw + 2), y0 + (i / 3) * (kh + 2), kw, kh, k, () -> {
                if (k.equals("<")) {
                    if (!amount.isEmpty()) amount = amount.substring(0, amount.length() - 1);
                } else if (k.equals(".")) {
                    if (!amount.contains(".") && !amount.isEmpty()) amount += ".";
                } else if (amount.length() < 12) {
                    int dot = amount.indexOf('.');
                    if (dot < 0 || amount.length() - dot <= 2) amount += k;
                }
                c.rebuild();
            }));
        }
        c.add(Ui.accent(t, c.x + 4, y0 + 4 * (kh + 2) + 2, c.w - 8, 20, Lang.t("Send"), 0xFF16A34A, () -> {
            long minor = Regions.parseMinor(amount);
            if (minor <= 0 || minor > bank().balance) {
                ClientState.toast(Lang.t("Bank"), Lang.t("Not enough balance"));
                return;
            }
            JsonObject o = new JsonObject();
            o.addProperty("to", target.uuid());
            o.addProperty("amount", minor);
            c.send("bank_transfer", o);
            go(c, "home");
        }));
    }

    private void initDeposit(PhoneContext c, Theme t) {
        Object[][] items = {{"emerald", Items.EMERALD, 1000L}, {"diamond", Items.DIAMOND, 5000L}, {"gold", Items.GOLD_INGOT, 400L}, {"iron", Items.IRON_INGOT, 100L}};
        for (int i = 0; i < items.length; i++) {
            final String id = (String) items[i][0];
            int y = c.y + 20 + i * 36;
            c.add(Ui.button(t, c.x + c.w - 78, y + 6, 36, 18, "+1", () -> deposit(c, id, 1)));
            c.add(Ui.accent(t, c.x + c.w - 40, y + 6, 36, 18, Lang.t("All"), t.accent, () -> deposit(c, id, 2304)));
        }
    }

    private void deposit(PhoneContext c, String item, int n) {
        JsonObject o = new JsonObject();
        o.addProperty("item", item);
        o.addProperty("count", n);
        c.send("bank_deposit", o);
    }

    private void initWithdraw(PhoneContext c, Theme t) {
        int[] ns = {1, 5, 10, 32};
        int bw = (c.w - 12) / 2;
        for (int i = 0; i < ns.length; i++) {
            final int n = ns[i];
            c.add(Ui.button(t, c.x + 4 + (i % 2) * (bw + 4), c.y + 60 + (i / 2) * 24, bw, 20, n + " x " + Lang.t("Emerald"), () -> {
                JsonObject o = new JsonObject();
                o.addProperty("count", n);
                c.send("bank_withdraw", o);
            }));
        }
    }

    @Override
    public void render(PhoneContext c, GuiGraphicsExtractor g, int mx, int my) {
        Theme t = c.theme();
        var f = c.font();
        if (!bank().opened) {
            for (String s : Draw.wrap(f, Lang.t("Finish the device setup first"), c.w - 16)) Draw.ctext(g, f, s, c.x + c.w / 2, c.y + 60, t.dim);
            return;
        }
        int cx = c.x + c.w / 2;
        switch (page) {
            case "transfer" -> {
                Draw.text(g, f, Lang.t("Send money to:"), c.x + 6, c.y + 4, t.dim);
                if (ClientState.players.stream().noneMatch(ClientState.PlayerEntry::bank))
                    Draw.ctext(g, f, Lang.t("No one with a bank account yet"), cx, c.y + 60, t.dim);
            }
            case "amount" -> {
                Draw.text(g, f, Lang.t("To: ") + Draw.fit(f, target.name(), c.w - 40), c.x + 6, c.y + 4, t.text);
                Draw.rrect(g, c.x + 4, c.y + 16, c.w - 8, 32, 5, t.surface);
                Draw.ctext(g, f, bank().currency + " " + (amount.isEmpty() ? "0" : amount), cx, c.y + 20, t.text);
                long minor = Regions.parseMinor(amount.isEmpty() ? "0" : amount);
                if (minor > 0 && !target.cur().isEmpty()) {
                    long recv = Regions.convert(minor, bank().currency, target.cur(), ClientState.rates);
                    Draw.ctext(g, f, "~ " + Regions.format(recv, target.cur()), cx, c.y + 33, t.accent);
                }
            }
            case "deposit" -> {
                Draw.text(g, f, Lang.t("Deposit items"), c.x + 6, c.y + 4, t.dim);
                Object[][] items = {{"Emerald", Items.EMERALD, 1000L}, {"Diamond", Items.DIAMOND, 5000L}, {"Gold ingot", Items.GOLD_INGOT, 400L}, {"Iron ingot", Items.IRON_INGOT, 100L}};
                for (int i = 0; i < items.length; i++) {
                    int y = c.y + 20 + i * 36;
                    Draw.rrect(g, c.x + 4, y, c.w - 8, 32, 5, t.surface);
                    Draw.text(g, f, Lang.t((String) items[i][0]) + "  x" + have((Item) items[i][1]), c.x + 8, y + 5, t.text);
                    Draw.text(g, f, "= " + fmt(usdToMine((Long) items[i][2])), c.x + 8, y + 17, t.dim);
                }
                Draw.text(g, f, Lang.t("Balance: ") + fmt(bank().balance), c.x + 6, c.y + c.h - 12, t.dim);
            }
            case "withdraw" -> {
                Draw.text(g, f, Lang.t("Withdraw as emeralds"), c.x + 6, c.y + 4, t.dim);
                Draw.text(g, f, "1 " + Lang.t("Emerald") + " = " + fmt(usdToMine(1000L)), c.x + 6, c.y + 20, t.text);
                Draw.text(g, f, Lang.t("Balance: ") + fmt(bank().balance), c.x + 6, c.y + 34, t.dim);
            }
            case "history" -> renderHistory(c, g, t);
            case "rates" -> renderRates(c, g, t);
            default -> renderHome(c, g, t);
        }
    }

    private void renderHome(PhoneContext c, GuiGraphicsExtractor g, Theme t) {
        var f = c.font();
        int x = c.x + 4, y = c.y + 6, w = c.w - 8, h = 62;
        g.fillGradient(x, y, x + w, y + h, 0xFF2563EB, 0xFF1E3A8A);
        g.fill(x, y, x + w, y + 1, 0x33FFFFFF);
        Draw.text(g, f, "MySmapho Bank", x + 6, y + 5, 0xFFDBEAFE);
        long b = bank().balance;
        Regions.Currency cur = Regions.CURRENCIES.get(bank().currency);
        String num = cur != null && cur.decimals() == 0 ? String.valueOf(b / 100) : (b / 100) + "." + String.format("%02d", Math.abs(b % 100));
        int sc = 3;
        while (sc > 1 && Draw.bigWidth(num, sc) > w - 12) sc--;
        if (Draw.bigWidth(num, sc) <= w - 12) Draw.bigText(g, num, x + 6, y + 22, sc, 0xFFFFFFFF);
        else Draw.text(g, f, fmt(b), x + 6, y + 24, 0xFFFFFFFF);
        Draw.text(g, f, bank().currency, x + 6, y + 48, 0xFFDBEAFE);
        Draw.rtext(g, f, c.profile().name, x + w - 6, y + 48, 0xFFDBEAFE);
    }

    private void renderHistory(PhoneContext c, GuiGraphicsExtractor g, Theme t) {
        var f = c.font();
        List<PhoneProfile.Tx> list = new ArrayList<>(bank().tx);
        java.util.Collections.reverse(list);
        if (list.isEmpty()) {
            Draw.ctext(g, f, Lang.t("No transactions yet"), c.x + c.w / 2, c.y + 60, t.dim);
            return;
        }
        int rh = 26, top = c.y + 4, visible = (c.h - 28) / rh;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, list.size() - visible)));
        for (int i = 0; i < visible && scroll + i < list.size(); i++) {
            PhoneProfile.Tx tx = list.get(scroll + i);
            int y = top + i * rh;
            boolean plus = tx.kind.equals("in") || tx.kind.equals("deposit") || tx.kind.equals("bonus");
            Draw.rrect(g, c.x + 4, y, c.w - 8, rh - 2, 4, t.surface);
            String label = switch (tx.kind) {
                case "in" -> Lang.t("Received from ") + tx.peer;
                case "out" -> Lang.t("Sent to ") + tx.peer;
                case "deposit" -> Lang.t("Deposit");
                case "withdraw" -> Lang.t("Withdraw");
                case "convert" -> Lang.t("Region change");
                default -> Lang.t("Welcome bonus");
            };
            Draw.text(g, f, Draw.fit(f, label, c.w - 20), c.x + 8, y + 3, t.text);
            String amt = (plus ? "+ " : "- ") + fmt(tx.amount);
            Draw.text(g, f, amt, c.x + 8, y + 13, plus ? 0xFF22C55E : 0xFFEF4444);
            Draw.rtext(g, f, Fmt.dateTime(tx.time), c.x + c.w - 8, y + 13, t.dim);
        }
    }

    private void renderRates(PhoneContext c, GuiGraphicsExtractor g, Theme t) {
        var f = c.font();
        String mine = bank().currency;
        Draw.text(g, f, Lang.t(ClientState.ratesLive ? "Live rates" : "Offline estimate"), c.x + 6, c.y + 3, ClientState.ratesLive ? 0xFF22C55E : 0xFFF59E0B);
        if (ClientState.ratesUpdated > 0) Draw.rtext(g, f, Fmt.dateTime(ClientState.ratesUpdated), c.x + c.w - 6, c.y + 3, t.dim);
        List<String> list = new ArrayList<>();
        for (String s : POPULAR) if (!s.equals(mine)) list.add(s);
        int rh = 16, top = c.y + 16, visible = (c.h - 16 - 24) / rh;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, list.size() - visible)));
        for (int i = 0; i < visible && scroll + i < list.size(); i++) {
            String code = list.get(scroll + i);
            long one = Regions.convert(100, mine, code, ClientState.rates);
            Draw.text(g, f, "1 " + mine + " = " + Regions.format(one, code), c.x + 8, top + i * rh + 3, t.text);
        }
    }

    @Override
    public boolean onBack(PhoneContext c) {
        if (!page.equals("home")) {
            go(c, page.equals("amount") ? "transfer" : "home");
            return true;
        }
        return false;
    }

    @Override
    public void onData(PhoneContext c) {
        c.rebuild();
    }
}
