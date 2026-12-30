package com.smartphonemod.server;

import com.smartphonemod.ModItems;
import com.smartphonemod.data.PhoneProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Senter terarah: satu blok cahaya (level 12) di udara di depan permukaan yang disorot (maks 24 blok),
 * hanya saat HP dipegang. HP yang dijatuhkan dengan senter menyala bercahaya di posisinya.
 * Batasan: cahaya vanilla menyebar radial, bukan lampu sorot sejati.
 */
public final class FlashlightLogic {
    private record Spot(Level level, BlockPos pos) {}

    private static final double RANGE = 24;
    private static final Map<UUID, Spot> SPOTS = new HashMap<>();
    private static final Map<UUID, Spot> DROPPED = new HashMap<>();

    private FlashlightLogic() {}

    public static void tick(ServerPlayer p, PhoneProfile me) {
        boolean held = p.getMainHandItem().is(ModItems.SMARTPHONE) || p.getOffhandItem().is(ModItems.SMARTPHONE);
        if (!me.settings.flashlight || !held || !p.isAlive() || p.isSpectator()) {
            remove(p);
            return;
        }
        ServerLevel lvl = (ServerLevel) p.level();
        Vec3 eye = p.getEyePosition();
        Vec3 end = eye.add(p.getLookAngle().scale(RANGE));
        BlockHitResult hit = lvl.clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, p));
        BlockPos target = hit.getType() == HitResult.Type.MISS ? BlockPos.containing(end) : hit.getBlockPos().relative(hit.getDirection());
        place(SPOTS, p.getUUID(), lvl, target);
    }

    public static void tickDropped(MinecraftServer server) {
        Set<UUID> seen = new HashSet<>();
        for (ServerLevel lvl : server.getAllLevels()) {
            for (ItemEntity e : lvl.getEntities(EntityTypeTest.forClass(ItemEntity.class), x -> lit(x.getItem()))) {
                seen.add(e.getUUID());
                place(DROPPED, e.getUUID(), lvl, e.blockPosition());
            }
        }
        for (UUID id : new ArrayList<>(DROPPED.keySet())) if (!seen.contains(id)) clear(DROPPED.remove(id));
    }

    private static boolean lit(ItemStack s) {
        if (!s.is(ModItems.SMARTPHONE)) return false;
        var data = s.get(DataComponents.CUSTOM_MODEL_DATA);
        return data != null && !data.flags().isEmpty() && data.flags().get(0);
    }

    private static void place(Map<UUID, Spot> map, UUID id, Level lvl, BlockPos target) {
        Spot old = map.get(id);
        if (old != null && old.level() == lvl && old.pos().equals(target)
                && lvl.getBlockState(target).is(Blocks.LIGHT)) return;
        clear(map.remove(id));
        if (lvl.getBlockState(target).isAir()) {
            lvl.setBlock(target, Blocks.LIGHT.defaultBlockState().setValue(BlockStateProperties.LEVEL, 12), 3);
            map.put(id, new Spot(lvl, target));
        }
    }

    public static void remove(ServerPlayer p) {
        clear(SPOTS.remove(p.getUUID()));
    }

    public static void clearAll() {
        for (Spot s : new ArrayList<>(SPOTS.values())) clear(s);
        for (Spot s : new ArrayList<>(DROPPED.values())) clear(s);
        SPOTS.clear();
        DROPPED.clear();
    }

    private static void clear(Spot s) {
        if (s == null) return;
        if (s.level().getBlockState(s.pos()).is(Blocks.LIGHT)) s.level().setBlock(s.pos(), Blocks.AIR.defaultBlockState(), 3);
    }
}
