package com.smartphonemod.client.app;

import com.google.gson.JsonObject;
import com.smartphonemod.ModItems;
import com.smartphonemod.client.ClientState;
import com.smartphonemod.client.Lang;
import com.smartphonemod.client.PhoneApp;
import com.smartphonemod.client.PhoneContext;
import com.smartphonemod.client.ui.Draw;
import com.smartphonemod.client.ui.Theme;
import com.smartphonemod.client.ui.Ui;
import com.smartphonemod.data.Regions;
import com.smartphonemod.data.Shop;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;

import java.util.List;

/** Toko: tab Warna/Kamera, pratinjau, tombol Buy/Apply. */
public class StoreApp implements PhoneApp {
    private String kind = "color";
    private int index;

    private Shop.Item item() {
        List<Shop.Item> l = kind.equals("color") ? Shop.COLORS : Shop.CAMERAS;
        index = Math.floorMod(index, l.size());
        return l.get(index);
    }

    private void tab(PhoneContext c, String k) {
        kind = k;
        index = 0;
        c.rebuild();
    }

    @Override
    public void init(PhoneContext c) {
        Theme t = c.theme();
        int hw = (c.w - 8) / 2;
        c.add(Ui.chip(t, c.x + 4, c.y + 3, hw - 2, 14, Lang.t("Color"), kind.equals("color"), () -> tab(c, "color")));
        c.add(Ui.chip(t, c.x + 4 + hw, c.y + 3, hw - 2, 14, Lang.t("Camera"), kind.equals("camera"), () -> tab(c, "camera")));
        c.add(Ui.chip(t, c.x + 4, c.y + c.h / 2 - 20, 18, 30, "<", false, () -> {
            index--;
            c.rebuild();
        }));
        c.add(Ui.chip(t, c.x + c.w - 22, c.y + c.h / 2 - 20, 18, 30, ">", false, () -> {
            index++;
            c.rebuild();
        }));
        Shop.Item i = item();
        var prof = c.profile();
        boolean used = (kind.equals("color") ? prof.look.color : prof.look.camera).equals(i.id());
        boolean owned = prof.owns(i);
        String label = used ? Lang.t("In use") : (owned ? Lang.t("Apply") : Lang.t("Buy"));
        c.add(Ui.accent(t, c.x + 20, c.y + c.h - 22, c.w - 40, 18, label, used ? 0xFF6B7280 : (owned ? t.accent : 0xFF16A34A), () -> {
            if (used) return;
            JsonObject o = new JsonObject();
            o.addProperty("kind", i.kind());
            o.addProperty("id", i.id());
            c.send(owned ? "shop_apply" : "shop_buy", o);
        }));
    }

    @Override
    public void render(PhoneContext c, GuiGraphicsExtractor g, int mx, int my) {
        Theme t = c.theme();
        var f = c.font();
        var prof = c.profile();
        Shop.Item i = item();
        String color = kind.equals("color") ? i.id() : prof.look.color;
        String camera = kind.equals("camera") ? i.id() : prof.look.camera;
        int ph = Math.max(40, c.h - 86), pw = ph * 3 / 5;
        var tex = ModItems.id("textures/gui/shop/" + color + "__" + camera + ".png");
        g.blit(RenderPipelines.GUI_TEXTURED, tex, c.x + (c.w - pw) / 2, c.y + 22, 0, 0, pw, ph, 108, 180, 108, 180);
        int cx = c.x + c.w / 2, y = c.y + c.h - 58;
        Draw.ctext(g, f, i.name(), cx, y, t.text);
        String cur = prof.bank.currency;
        String price = prof.owns(i) ? Lang.t("Owned") : Regions.format(Regions.convert(i.usd(), "USD", cur, ClientState.rates), cur);
        Draw.ctext(g, f, price, cx, y + 11, t.accent);
        Draw.ctext(g, f, Lang.t("Balance") + ": " + Regions.format(prof.bank.balance, cur), cx, y + 22, t.dim);
    }

    @Override
    public void onData(PhoneContext c) {
        c.rebuild();
    }
}
