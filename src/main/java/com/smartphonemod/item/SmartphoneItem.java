package com.smartphonemod.item;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

public class SmartphoneItem extends Item {
    /** Diisi oleh kode klien (membuka PhoneScreen). Di server tidak melakukan apa pun. */
    public static Runnable clientOpenHook = () -> {};

    public SmartphoneItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) {
            clientOpenHook.run();
        }
        return InteractionResult.SUCCESS;
    }
}
