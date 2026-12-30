package com.smartphonemod.voice;

import com.smartphonemod.ModItems;
import com.smartphonemod.SmartphoneMod;
import de.maxhenkel.voicechat.api.VoicechatApi;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.audiochannel.StaticAudioChannel;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Plugin Simple Voice Chat (entrypoint "voicechat"). Hanya dimuat oleh Simple Voice Chat,
 * sehingga mod tetap berjalan normal tanpanya.
 *
 * Cara kerja: saat pemain A dan B dalam panggilan tersambung, paket mikrofon A diteruskan ke kanal
 * audio statis milik B (dan sebaliknya) lalu event dibatalkan agar pemain di sekitar A tidak ikut
 * mendengar. Suara terdengar "di telinga" penerima, berapa pun jaraknya.
 */
public class PhoneVoicechatPlugin implements VoicechatPlugin {
    /** UUID penerima -> kanal statis yang menargetkan penerima itu. */
    private final Map<UUID, StaticAudioChannel> channels = new ConcurrentHashMap<>();

    @Override
    public String getPluginId() {
        return ModItems.MOD_ID;
    }

    @Override
    public void initialize(VoicechatApi api) {
        CallVoiceBridge.voiceAvailable = true;
        CallVoiceBridge.onEnded = this::drop;
        SmartphoneMod.LOGGER.info("Simple Voice Chat terdeteksi: panggilan smartphone memakai suara");
    }

    @Override
    public void registerEvents(EventRegistration registration) {
        registration.registerEvent(MicrophonePacketEvent.class, this::onMicrophone);
    }

    private void onMicrophone(MicrophonePacketEvent event) {
        VoicechatConnection sender = event.getSenderConnection();
        if (sender == null || sender.getPlayer() == null) return;
        UUID partner = CallVoiceBridge.partner(sender.getPlayer().getUuid());
        if (partner == null) return;

        VoicechatServerApi api = event.getVoicechat();
        StaticAudioChannel channel = channels.get(partner);
        if (channel == null) {
            VoicechatConnection target = api.getConnectionOf(partner);
            if (target == null) return; // lawan bicara tidak memakai Simple Voice Chat
            channel = api.createStaticAudioChannel(UUID.randomUUID());
            if (channel == null) return;
            channel.addTarget(target);
            channels.put(partner, channel);
        }
        channel.send(event.getPacket());
        event.cancel();
    }

    private void drop(UUID player) {
        StaticAudioChannel ch = channels.remove(player);
        if (ch != null) {
            ch.flush();
            ch.clearTargets();
        }
    }
}
