package com.smartphonemod.data;

import java.util.List;

/** Katalog toko. Harga dalam USD minor units; harus sama dengan tools/build_assets.py. */
public final class Shop {
    public record Item(String kind, String id, String name, long usd, int rgb) {
        public String key() {
            return kind + ":" + id;
        }
    }

    public static final List<Item> COLORS = List.of(
            new Item("color", "graphite", "Graphite", 0, 0x3A3D45), new Item("color", "silver", "Silver", 200, 0xC6C7CD),
            new Item("color", "ocean", "Ocean", 300, 0x2E62A8), new Item("color", "emerald", "Emerald", 300, 0x26805C),
            new Item("color", "crimson", "Crimson", 400, 0xAA2634), new Item("color", "rose_gold", "Rose Gold", 500, 0xD6968E),
            new Item("color", "gold", "Gold", 800, 0xCEAA52));
    public static final List<Item> CAMERAS = List.of(
            new Item("camera", "triple", "Triple", 0, 0), new Item("camera", "single", "Single", 150, 0),
            new Item("camera", "dual", "Dual", 300, 0), new Item("camera", "quad", "Quad", 600, 0),
            new Item("camera", "bar", "Bar", 800, 0));

    private Shop() {}

    public static Item find(String kind, String id) {
        for (Item i : kind.equals("color") ? COLORS : CAMERAS) if (i.id().equals(id)) return i;
        return null;
    }
}
