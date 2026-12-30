package com.smartphonemod.server;

import com.google.gson.JsonObject;
import com.smartphonemod.data.Json;
import com.smartphonemod.data.PhoneProfile;
import com.smartphonemod.data.Regions;
import com.smartphonemod.net.Net;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.UUID;

/** Bank digital: saldo per pemain (minor units), transfer antar pemain dengan konversi kurs, setor/tarik lewat item. */
public final class BankLogic {
    /** Nilai item dalam USD minor units (x100). */
    public static final long EMERALD = 1000, DIAMOND = 5000, GOLD = 400, IRON = 100;
    private static final long START_USD = 100;
    private static final long MAX = 1_000_000_000_000_000L;
    private static long txCounter;

    private BankLogic() {}

    private static long fromUsd(PhoneProfile me, long usdMinor) {
        return Regions.convert(usdMinor, "USD", me.bank.currency, ExchangeRates.rates());
    }

    private static void addTx(PhoneProfile me, String kind, long amount, String peer, String note) {
        PhoneProfile.Tx t = new PhoneProfile.Tx();
        t.id = System.currentTimeMillis() * 10 + (++txCounter % 10);
        t.time = System.currentTimeMillis();
        t.kind = kind;
        t.amount = amount;
        t.peer = peer;
        t.note = note;
        me.bank.tx.add(t);
        while (me.bank.tx.size() > 60) me.bank.tx.remove(0);
    }

    public static void push(ServerPlayer p, PhoneProfile me) {
        Net.event(p, "bank", Json.GSON.toJson(me.bank));
    }

    /** Dipanggil saat setup perangkat selesai. */
    public static void open(PhoneProfile me) {
        if (me.bank.opened) return;
        me.bank.opened = true;
        me.bank.currency = Regions.find(me.settings.region).currency();
        me.bank.balance = fromUsd(me, START_USD);
        addTx(me, "bonus", me.bank.balance, "MySmapho Bank", "Welcome bonus");
    }

    /** Ganti region -> mata uang akun ikut berganti, saldo dikonversi. */
    public static void changeCurrency(PhoneProfile me, String newCurrency) {
        if (!me.bank.opened || me.bank.currency.equals(newCurrency)) return;
        me.bank.balance = Regions.convert(me.bank.balance, me.bank.currency, newCurrency, ExchangeRates.rates());
        me.bank.currency = newCurrency;
        addTx(me, "convert", me.bank.balance, "", newCurrency);
    }

    private static boolean ready(ServerPlayer p, PhoneProfile me) {
        if (!me.bank.opened) {
            ServerLogic.toast(p, "Finish the device setup first");
            return false;
        }
        if (me.settings.airplane) {
            ServerLogic.toast(p, "Airplane mode is on");
            return false;
        }
        return true;
    }

    private static int count(Inventory inv, Item item) {
        int n = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) if (inv.getItem(i).is(item)) n += inv.getItem(i).getCount();
        return n;
    }

    private static void remove(Inventory inv, Item item, int amount) {
        for (int i = 0; i < inv.getContainerSize() && amount > 0; i++) {
            ItemStack s = inv.getItem(i);
            if (!s.is(item)) continue;
            int take = Math.min(amount, s.getCount());
            s.shrink(take);
            amount -= take;
        }
    }

    public static void deposit(ServerPlayer p, PhoneProfile me, JsonObject d) {
        if (!ready(p, me)) return;
        String kind = Json.str(d, "item", "");
        int want = (int) Math.max(1, Math.min(2304, Json.num(d, "count", 1)));
        Item item;
        long usd;
        switch (kind) {
            case "emerald" -> { item = Items.EMERALD; usd = EMERALD; }
            case "diamond" -> { item = Items.DIAMOND; usd = DIAMOND; }
            case "gold" -> { item = Items.GOLD_INGOT; usd = GOLD; }
            case "iron" -> { item = Items.IRON_INGOT; usd = IRON; }
            default -> { return; }
        }
        int have = count(p.getInventory(), item);
        int n = Math.min(have, want);
        if (n <= 0) {
            ServerLogic.toast(p, "You don't have that item");
            return;
        }
        long credit = fromUsd(me, usd * n);
        if (me.bank.balance + credit > MAX) return;
        remove(p.getInventory(), item, n);
        me.bank.balance += credit;
        addTx(me, "deposit", credit, "", kind + " x" + n);
        PhoneStore.markDirty(me);
        push(p, me);
        ServerLogic.toast(p, "Deposited", Regions.format(credit, me.bank.currency));
    }

    public static void withdraw(ServerPlayer p, PhoneProfile me, JsonObject d) {
        if (!ready(p, me)) return;
        int n = (int) Math.max(1, Math.min(64, Json.num(d, "count", 1)));
        long cost = fromUsd(me, EMERALD * n);
        if (cost <= 0 || cost > me.bank.balance) {
            ServerLogic.toast(p, "Not enough balance");
            return;
        }
        me.bank.balance -= cost;
        addTx(me, "withdraw", cost, "", "emerald x" + n);
        ItemStack st = new ItemStack(Items.EMERALD, n);
        if (!p.getInventory().add(st)) p.drop(st, false);
        PhoneStore.markDirty(me);
        push(p, me);
        ServerLogic.toast(p, "Withdrawn", Regions.format(cost, me.bank.currency));
    }

    public static void transfer(ServerPlayer p, PhoneProfile me, JsonObject d) {
        if (!ready(p, me)) return;
        UUID to;
        try {
            to = UUID.fromString(Json.str(d, "to", ""));
        } catch (Exception e) {
            return;
        }
        long amt = Json.num(d, "amount", 0);
        String note = Json.str(d, "note", "");
        if (note.length() > 40) note = note.substring(0, 40);
        if (to.equals(p.getUUID()) || !PhoneStore.known(to)) return;
        PhoneProfile other = PhoneStore.get(to, null);
        if (!other.bank.opened) {
            ServerLogic.toast(p, "Recipient has no bank account");
            return;
        }
        if (amt <= 0 || amt > me.bank.balance) {
            ServerLogic.toast(p, "Not enough balance");
            return;
        }
        long recv = Regions.convert(amt, me.bank.currency, other.bank.currency, ExchangeRates.rates());
        if (recv <= 0 || other.bank.balance + recv > MAX) {
            ServerLogic.toast(p, "Amount too small");
            return;
        }
        me.bank.balance -= amt;
        other.bank.balance += recv;
        addTx(me, "out", amt, other.name, note);
        addTx(other, "in", recv, me.name, note);
        PhoneStore.markDirty(me);
        PhoneStore.markDirty(other);
        push(p, me);
        ServerLogic.toast(p, "Transfer sent", Regions.format(amt, me.bank.currency));
        ServerPlayer rp = ServerLogic.onlinePlayer(to);
        if (rp != null) {
            push(rp, other);
            ServerLogic.notifyPlayer(rp, other, "bank", "Bank", "+ " + Regions.format(recv, other.bank.currency) + " <- " + me.name);
        }
    }
}
