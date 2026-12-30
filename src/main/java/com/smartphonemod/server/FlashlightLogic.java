package com.smartphonemod.server;

import com.smartphonemod.data.PhoneProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Senter dengan cahaya dinamis TANPA mod tambahan: blok cahaya (minecraft:light, level 15) diletakkan
 * di udara sedikit di depan pemain dan dipindahkan mengikuti arah pandang. Dilihat semua pemain.
 * Blok dibersihkan saat senter mati, HP hilang, baterai habis, pemain keluar, atau server berhenti.
 */
public final class FlashlightLogic {
    private record Spot(Level level, BlockPos pos) {}

    private static final Map<UUID, Spot> SPOTS = new HashMap<>();

    private FlashlightLogic() {}

    public static void tick(ServerPlayer p, PhoneProfile me) {
        boolean on = me.settings.flashlight && me.battery > 0f && !p.isSpectator() && LookApplier.hasPhone(p);
        if (!on) {
            remove(p);
            return;
        }
        Level lvl = p.level();
        Vec3 eye = p.getEyePosition();
        Vec3 dir = p.getLookAngle();
        BlockPos target = null;
        for (double d = 2.0; d >= 0.5 && target == null; d -= 0.5) {
            BlockPos bp = BlockPos.containing(eye.add(dir.scale(d)));
            if (lvl.getBlockState(bp).isAir()) target = bp;
        }
        if (target == null) target = BlockPos.containing(eye);
        Spot old = SPOTS.get(p.getUUID());
        if (old != null && old.level() == lvl && old.pos().equals(target)) return;
        BlockState cur = lvl.getBlockState(target);
        if (cur.isAir()) {
            lvl.setBlock(target, Blocks.LIGHT.defaultBlockState().setValue(BlockStateProperties.LEVEL, 15), 3);
            remove(p);
            SPOTS.put(p.getUUID(), new Spot(lvl, target));
        }
    }

    public static void remove(ServerPlayer p) {
        clear(SPOTS.remove(p.getUUID()));
    }

    public static void clearAll() {
        for (Spot s : new ArrayList<>(SPOTS.values())) clear(s);
        SPOTS.clear();
    }

    private static void clear(Spot s) {
        if (s == null) return;
        if (s.level().getBlockState(s.pos()).is(Blocks.LIGHT)) {
            s.level().setBlock(s.pos(), Blocks.AIR.defaultBlockState(), 3);
        }
    }
}
