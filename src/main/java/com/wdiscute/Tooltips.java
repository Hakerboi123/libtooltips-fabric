package com.wdiscute;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.List;

@Environment(EnvType.CLIENT)
public class Tooltips implements ClientModInitializer {

    public static final String MOD_ID = "libtooltips";
    public static float hue = 0f;

    @Override
    public void onInitializeClient() {

        // ✅ CORRECT Fabric 1.21.1 tooltip callback
        ItemTooltipCallback.EVENT.register(
                (stack, context, type, lines) -> modifyItemTooltip(stack, lines)
        );

        // Hue animation tick
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (!client.isPaused()) {
                hue += 0.001f * 5f;
            }
        });
    }

    /* ================= TOOLTIP LOGIC ================= */

    private static void modifyItemTooltip(ItemStack stack, List<Text> tooltip) {
        if (stack.isEmpty()) return;

        Identifier id = Registries.ITEM.getId(stack.getItem());
        if (id == null) return;

        String namespace = id.getNamespace();
        String path = id.getPath();

        String baseTooltip = "tooltip." + namespace + "." + path;
        String baseTooltipNoShift = "tooltip.always." + namespace + "." + path;

        // Replace item name
        if (I18n.hasTranslation(baseTooltip + ".name") && !tooltip.isEmpty()) {
            tooltip.remove(0);
            tooltip.add(0, decodeTranslationKey(baseTooltip + ".name"));
        }

        // Always-visible tooltip
        if (I18n.hasTranslation(baseTooltipNoShift + ".0")) {
            for (int i = 0; i < 100; i++) {
                if (!I18n.hasTranslation(baseTooltipNoShift + "." + i)) break;
                tooltip.add(decodeTranslationKey(baseTooltipNoShift + "." + i));
            }
        }

        // Shift-based tooltip
        if (I18n.hasTranslation(baseTooltip + ".0")) {
            if (Screen.hasShiftDown()) {
                tooltip.add(Text.translatable("tooltip.libtooltips.generic.shift_down"));
                tooltip.add(Text.translatable("tooltip.libtooltips.generic.empty"));

                for (int i = 0; i < 100; i++) {
                    if (!I18n.hasTranslation(baseTooltip + "." + i)) break;
                    tooltip.add(decodeTranslationKey(baseTooltip + "." + i));
                }
            } else {
                tooltip.add(Text.translatable("tooltip.libtooltips.generic.shift_up"));
            }
        }
    }

    /* ================= TEXT DECODING ================= */

    public static Text decodeTranslationKey(String key) {
        return decodeString(I18n.translate(key));
    }

    public static Text decodeString(String s) {
        MutableText component = Text.empty();

        for (int i = 0; i < 100; i++) {

            if (s.contains("<rgb>") && s.contains("</rgb>")) {
                component.append(Text.literal(s.substring(0, s.indexOf("<rgb>"))));
                component.append(RGBEachLetter(
                        s.substring(s.indexOf("<rgb>") + 5, s.indexOf("</rgb>"))
                ));
                s = s.substring(s.indexOf("</rgb>") + 6);
                continue;
            }

            if (s.contains("<gradient-") && s.contains("</gradient-")) {
                float min = Float.parseFloat("0." + s.substring(s.indexOf("<gradient") + 10, s.indexOf("<gradient") + 12));
                float max = Float.parseFloat("0." + s.substring(s.indexOf("</gradient") + 11, s.indexOf("</gradient") + 13));

                component.append(Text.literal(s.substring(0, s.indexOf("<gradient"))));
                component.append(gradient(
                        s.substring(s.indexOf("<gradient") + 13, s.indexOf("</gradient")),
                        min, max
                ));
                s = s.substring(s.indexOf("</gradient-") + 14);
                continue;
            }

            component.append(Text.literal(s));
            break;
        }

        return component;
    }

    /* ================= COLOR EFFECTS ================= */

    public static Text gradient(String text, float min, float max) {
        MutableText c = Text.empty();

        for (int i = 0; i < text.length(); i++) {
            float ping = mapHuePingPong(i * 0.01f + hue, min, max);
            int color = hueToRGBInt(ping);

            c.append(
                    Text.literal(text.substring(i, i + 1))
                            .styled(style -> style.withColor(color))
            );
        }

        return c;
    }

    public static float mapHuePingPong(float h, float min, float max) {
        float t = Math.abs(2f * (h % 1f) - 1f);
        return min + t * (max - min);
    }

    public static Text RGBEachLetter(String text) {
        return RGBEachLetter(text, 0.01f);
    }

    public static Text RGBEachLetter(String text, float speed) {
        MutableText c = Text.empty();

        for (int i = 0; i < text.length(); i++) {
            int color = hueToRGBInt(i * speed + hue);

            c.append(
                    Text.literal(text.substring(i, i + 1))
                            .styled(style -> style.withColor(color))
            );
        }

        return c;
    }

    /* ================= COLOR MATH ================= */

    public static int hueToRGBInt(float hue) {
        int r = 0, g = 0, b = 0;

        float h = (hue - (float) Math.floor(hue)) * 6.0f;
        float f = h - (float) Math.floor(h);
        float q = 1.0f - f;
        float t = f;

        switch ((int) h) {
            case 0 -> { r = 255; g = (int) (t * 255); }
            case 1 -> { r = (int) (q * 255); g = 255; }
            case 2 -> { g = 255; b = (int) (t * 255); }
            case 3 -> { g = (int) (q * 255); b = 255; }
            case 4 -> { r = (int) (t * 255); b = 255; }
            case 5 -> { r = 255; b = (int) (q * 255); }
        }

        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }
}
