package com.smartphonemod.data;

import java.util.List;

/** Warna dan modul kamera HP; custom_model_data.strings = [warna, kamera]. */
public class PhoneLook {
    public String color = "graphite";
    public String camera = "triple";

    public void sanitize() {
        if (color == null || Shop.find("color", color) == null) color = "graphite";
        if (camera == null || Shop.find("camera", camera) == null) camera = "triple";
    }

    public List<String> strings() {
        return List.of(color, camera);
    }

    public int rgb() {
        sanitize();
        return Shop.find("color", color).rgb();
    }
}
