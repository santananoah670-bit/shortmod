package com.example.shorts;

import com.mojang.blaze3d.platform.InputConstants;
import de.keksuccino.rinku.Rinku;
import de.keksuccino.rinku.RinkuBrowser;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

import java.lang.reflect.Method;
import java.util.Arrays;

public class ShortsMod implements ClientModInitializer {
    private static final int PAGE_W = 450, PAGE_H = 800;
    private RinkuBrowser browser;
    private boolean visible;
    private boolean warned;

    @Override
    public void onInitializeClient() {
        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("shortsmod", "main"));
        KeyMapping toggle = key("toggle", InputConstants.KEY_H, category);
        KeyMapping next = key("next", InputConstants.KEY_DOWN, category);
        KeyMapping prev = key("previous", InputConstants.KEY_UP, category);
        KeyMapping pause = key("pause", InputConstants.KEY_RIGHT, category);
        KeyMapping mute = key("mute", InputConstants.KEY_LEFT, category);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggle.consumeClick()) toggle();
            while (next.consumeClick()) js("document.querySelector('#navigation-button-down button')?.click()");
            while (prev.consumeClick()) js("document.querySelector('#navigation-button-up button')?.click()");
            while (pause.consumeClick()) js("document.querySelectorAll('video').forEach(v=>{if(v.offsetParent)v.paused?v.play():v.pause()})");
            while (mute.consumeClick()) js("document.querySelectorAll('video').forEach(v=>v.muted=!v.muted)");
        });

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("shortsmod", "video"),
                (graphics, delta) -> draw(graphics));
    }

    private static KeyMapping key(String name, int code, KeyMapping.Category category) {
        return KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.shortsmod." + name, InputConstants.Type.KEYSYM, code, category));
    }

    private void toggle() {
        if (browser == null) {
            try {
                browser = Rinku.createBrowser("https://www.youtube.com/shorts", false, PAGE_W, PAGE_H);
                visible = true;
            } catch (Exception e) {
                System.out.println("[shortsmod] Browser not ready yet: " + e);
            }
            return;
        }
        visible = !visible;
        if (!visible) js("document.querySelectorAll('video').forEach(v=>v.pause())");
        else js("document.querySelectorAll('video').forEach(v=>{if(v.offsetParent)v.play()})");
    }

    private void js(String code) {
        if (browser != null) browser.executeJavaScript(code, browser.getURL(), 0);
    }

    private void draw(GuiGraphicsExtractor graphics) {
        if (!visible || browser == null) return;
        Identifier texture = findTexture(browser);
        if (texture == null) return;
        int h = graphics.guiHeight() * 6 / 10;
        int w = h * PAGE_W / PAGE_H;
        int x = graphics.guiWidth() - w - 6;
        graphics.blit(RenderPipelines.GUI_TEXTURED, texture, x, 6, 0f, 0f, w, h, w, h);
    }

    /* Looks for the browser's texture id by return type, so the method name doesn't matter. */
    private Identifier findTexture(Object target) {
        try {
            for (Method m : target.getClass().getMethods()) {
                if (m.getParameterCount() == 0 && m.getReturnType() == Identifier.class)
                    return (Identifier) m.invoke(target);
            }
            for (Method m : target.getClass().getMethods()) {
                if (m.getName().equals("getRenderer") && m.getParameterCount() == 0) {
                    Object renderer = m.invoke(target);
                    for (Method r : renderer.getClass().getMethods()) {
                        if (r.getParameterCount() == 0 && r.getReturnType() == Identifier.class)
                            return (Identifier) r.invoke(renderer);
                    }
                    if (!warned) System.out.println("[shortsmod] Renderer methods: " + Arrays.toString(renderer.getClass().getMethods()));
                }
            }
        } catch (ReflectiveOperationException e) {
            if (!warned) e.printStackTrace();
        }
        if (!warned) System.out.println("[shortsmod] No texture found. Browser methods: " + Arrays.toString(target.getClass().getMethods()));
        warned = true;
        return null;
    }
}
