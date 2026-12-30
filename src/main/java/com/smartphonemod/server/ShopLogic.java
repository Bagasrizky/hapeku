package com.smartphonemod.server;

import com.google.gson.JsonObject;
import com.smartphonemod.data.Json;
import com.smartphonemod.data.PhoneProfile;
import com.smartphonemod.data.Regions;
import com.smartphonemod.data.Shop;
import com.smartphonemod.net.Net;
import net.minecraft.server.level.ServerPlayer;

/** Pembelian dan pemakaian warna/kamera. Saldo dipotong hanya setelah semua pemeriksaan lolos. */
public final class ShopLogic {
    private ShopLogic() {}

    private static Shop.Item item(JsonObject d) {
        String kind = Json.str(d, "kind", "");
        if (!kind.equals("color") && !kind.equals("camera")) return null;
        return Shop.find(kind, Json.str(d, "id", ""));
    }

    public static void buy(ServerPlayer p, PhoneProfile me, JsonObject d) {
        Shop.Item i = item(d);
        if (i == null || me.owns(i)) return;
        if (!me.bank.opened) {
            ServerLogic.toast(p, "Finish the device setup first");
            return;
        }
        if (me.settings.airplane) {
            ServerLogic.toast(p, "Airplane mode is on");
            return;
        }
        long cost = Regions.convert(i.usd(), "USD", me.bank.currency, ExchangeRates.rates());
        if (cost <= 0 || cost > me.bank.balance) {
            ServerLogic.toast(p, "Not enough balance");
            return;
        }
        me.bank.balance -= cost;
        me.owned.add(i.key());
        PhoneStore.markDirty(me);
        Net.sync(p, Json.GSON.toJson(me));
        BankLogic.push(p, me);
        ServerLogic.toast(p, "Purchased", i.name());
    }

    public static void apply(ServerPlayer p, PhoneProfile me, JsonObject d) {
        Shop.Item i = item(d);
        if (i == null || !me.owns(i)) return;
        if (i.kind().equals("color")) me.look.color = i.id();
        else me.look.camera = i.id();
        PhoneStore.markDirty(me);
        LookApplier.apply(p, me);
        Net.sync(p, Json.GSON.toJson(me));
    }
}
