package com.smartphonemod.client.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

import java.util.Map;

/** COMPAT: semua pemakaian SoundManager/SimpleSoundInstance ada di sini. */
public final class SoundCompat {
    private static final Map<String, String> TONES = Map.of(
            "bell", "block.note_block.bell", "chime", "block.note_block.chime", "harp", "block.note_block.harp",
            "orb", "entity.experience_orb.pickup", "amethyst", "block.amethyst_block.chime", "villager", "entity.villager.yes");

    private SoundCompat() {}

    private static SoundEvent ev(String path) {
        return SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace(path));
    }

    public static void tone(String toneId, float pitch) {
        String p = TONES.get(toneId);
        if (p == null) return;
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ev(p), pitch));
    }

    public static void ring() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ev("block.note_block.pling"), 1.4f));
    }

    public static void shutter() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ev("ui.button.click"), 1.6f));
    }

    public static SoundInstance music(String path) {
        SoundInstance si = SimpleSoundInstance.forMusic(ev(path));
        Minecraft.getInstance().getSoundManager().play(si);
        return si;
    }

    public static void stop(SoundInstance si) {
        if (si != null) Minecraft.getInstance().getSoundManager().stop(si);
    }

    public static boolean active(SoundInstance si) {
        return si != null && Minecraft.getInstance().getSoundManager().isActive(si);
    }
}
