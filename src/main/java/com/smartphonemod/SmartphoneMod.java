package com.smartphonemod;

import com.smartphonemod.net.Net;
import com.smartphonemod.server.ServerLogic;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SmartphoneMod implements ModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger(ModItems.MOD_ID);

    @Override
    public void onInitialize() {
        ModItems.init();
        Net.registerPayloads();
        ServerLogic.init();
        LOGGER.info("Smartphone Mod dimuat");
    }
}
