package com.smartphonemod.server;

import com.smartphonemod.ModItems;
import com.smartphonemod.data.PhoneProfile;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;

import java.util.List;
import java.util.Objects;

/**
 * Menerapkan tampilan ke ItemStack lewat komponen custom_model_data.
 * File ini satu-satunya tempat yang menyentuh CustomModelData (COMPAT: ubah konstruktor di sini bila berbeda).
 */
public final class LookApplier {
    private LookApplier() {}

    public static CustomModelData build(PhoneProfile p) {
        return new CustomModelData(List.<Float>of(), List.of(p.settings.flashlight), p.look.strings(), List.<Integer>of());
    }

    public static boolean hasPhone(ServerPlayer player) {
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).is(ModItems.SMARTPHONE)) return true;
        }
        return false;
    }

    /** Menyamakan semua smartphone di inventaris pemain dengan profilnya. */
    public static void apply(ServerPlayer player, PhoneProfile p) {
        CustomModelData want = build(p);
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (!s.is(ModItems.SMARTPHONE)) continue;
            if (!Objects.equals(s.get(DataComponents.CUSTOM_MODEL_DATA), want)) {
                s.set(DataComponents.CUSTOM_MODEL_DATA, want);
            }
            Component cur = s.get(DataComponents.CUSTOM_NAME);
            if (cur == null || !cur.getString().equals(p.settings.deviceName)) {
                s.set(DataComponents.CUSTOM_NAME, Component.literal(p.settings.deviceName));
            }
        }
    }
}
