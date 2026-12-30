package com.smartphonemod.server;

import com.smartphonemod.ModItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** R memindahkan HP ASLI dari inventaris ke tangan kiri (tukar tempat), tanpa salinan tampilan. */
public final class HandLogic {
    private HandLogic() {}

    public static void equip(ServerPlayer p) {
        if (p.getOffhandItem().is(ModItems.SMARTPHONE)) return;
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack phone = inv.getItem(i);
            if (!phone.is(ModItems.SMARTPHONE)) continue;
            ItemStack off = p.getOffhandItem();
            inv.setItem(i, off);
            p.setItemInHand(InteractionHand.OFF_HAND, phone);
            return;
        }
        ServerLogic.toast(p, "You don't have a phone");
    }
}
