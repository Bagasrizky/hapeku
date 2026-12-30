package com.smartphonemod.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Helper Gson kecil (Gson sudah dibundel oleh Minecraft). */
public final class Json {
    public static final Gson GSON = new Gson();
    public static final Gson PRETTY = new GsonBuilder().setPrettyPrinting().create();

    private Json() {}

    public static <T> T parse(String s, Class<T> type) {
        try {
            return GSON.fromJson(s, type);
        } catch (Exception e) {
            return null;
        }
    }

    public static JsonObject obj(String s) {
        try {
            JsonElement e = JsonParser.parseString(s);
            return e.isJsonObject() ? e.getAsJsonObject() : new JsonObject();
        } catch (Exception e) {
            return new JsonObject();
        }
    }

    public static String str(JsonObject o, String key, String def) {
        return o.has(key) && o.get(key).isJsonPrimitive() ? o.get(key).getAsString() : def;
    }

    public static long num(JsonObject o, String key, long def) {
        try {
            return o.has(key) ? o.get(key).getAsLong() : def;
        } catch (Exception e) {
            return def;
        }
    }

    public static boolean bool(JsonObject o, String key, boolean def) {
        try {
            return o.has(key) ? o.get(key).getAsBoolean() : def;
        } catch (Exception e) {
            return def;
        }
    }
}
