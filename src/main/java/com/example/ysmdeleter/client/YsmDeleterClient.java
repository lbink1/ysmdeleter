package com.example.ysmdeleter.client;

import com.example.ysmdeleter.YsmDeleterMod;
import com.example.ysmdeleter.network.DeleteYsmModelPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Optional;

@EventBusSubscriber(modid = YsmDeleterMod.MODID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public class YsmDeleterClient {
    private static String selectedModelId = "";
    private static Button deleteButton = null;

    private static boolean isYsmMainOrPreviewScreen(Screen screen) {
        if (screen == null) return false;
        String name = screen.getClass().getName();
        return name.equals("com.elfmcys.yesstevemodel.O0o0Oo0Oo0Ooo0oO000o0OOO")
                || name.equals("com.elfmcys.yesstevemodel.OoO0O0O00OO00oooO0OOOoOO");
    }

    @SubscribeEvent
    public static void onScreenInitPost(ScreenEvent.Init.Post event) {
        Screen screen = event.getScreen();
        if (!isYsmMainOrPreviewScreen(screen)) {
            deleteButton = null;
            return;
        }

        // 优先从预览子界面提取当前模型 ID
        String previewId = extractModelIdFromPreviewScreen(screen);
        if (previewId != null && !previewId.isBlank()) {
            selectedModelId = previewId;
        } else {
            // 否则取第一个模型卡片作为默认选中项
            for (GuiEventListener child : screen.children()) {
                String cardId = extractModelIdFromCardWidget(child);
                if (cardId != null && !cardId.isBlank()) {
                    if (selectedModelId.isEmpty()) {
                        selectedModelId = cardId;
                    }
                    break;
                }
            }
        }

        int btnW = 104;
        int btnX = screen.width - btnW - 8;
        int btnY = 6;
        deleteButton = Button.builder(Component.literal("§c§l删除当前模型"), b -> triggerImmediateDelete())
                .bounds(btnX, btnY, btnW, 20)
                .build();
        event.addListener(deleteButton);
    }

    @SubscribeEvent
    public static void onMousePressed(ScreenEvent.MouseButtonPressed.Pre event) {
        Screen screen = event.getScreen();
        if (!isYsmMainOrPreviewScreen(screen)) return;

        Optional<GuiEventListener> clicked = screen.getChildAt(event.getMouseX(), event.getMouseY());
        if (clicked.isPresent()) {
            String cardId = extractModelIdFromCardWidget(clicked.get());
            if (cardId != null && !cardId.isBlank()) {
                selectedModelId = cardId;
            }
        }
    }

    @SubscribeEvent
    public static void onScreenClose(ScreenEvent.Closing event) {
        if (isYsmMainOrPreviewScreen(event.getScreen())) {
            deleteButton = null;
        }
    }

    private static void triggerImmediateDelete() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (selectedModelId == null || selectedModelId.isBlank()) {
            mc.player.sendSystemMessage(Component.literal("§e[YSM删除] 请先点击选中一个要删除的模型。"));
            return;
        }
        String target = selectedModelId;
        selectedModelId = "";
        PacketDistributor.sendToServer(new DeleteYsmModelPayload(target));
        mc.setScreen(null);
    }

    private static String extractModelIdFromCardWidget(Object widget) {
        if (widget == null) return null;
        try {
            if (!widget.getClass().getName().equals("com.elfmcys.yesstevemodel.ooOoOO0o0OO0oo0O0OOo00O0")) {
                return null;
            }
            Field previewField = widget.getClass().getDeclaredField("OO000o0ooOooooOOOOO0Ooo0");
            previewField.setAccessible(true);
            Object previewObj = previewField.get(widget);
            if (previewObj == null) return null;
            Method mIdMethod = previewObj.getClass().getMethod("O000OOo000oOOo0OO0oo0o0O");
            return (String) mIdMethod.invoke(previewObj);
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static String extractModelIdFromPreviewScreen(Object screen) {
        if (screen == null) return null;
        try {
            if (!screen.getClass().getName().equals("com.elfmcys.yesstevemodel.OoO0O0O00OO00oooO0OOOoOO")) {
                return null;
            }
            Field previewField = screen.getClass().getDeclaredField("oOo0OO0O0o000OO0O000oo0o");
            previewField.setAccessible(true);
            Object previewObj = previewField.get(screen);
            if (previewObj == null) return null;
            Method mIdMethod = previewObj.getClass().getMethod("O000OOo000oOOo0OO0oo0o0O");
            return (String) mIdMethod.invoke(previewObj);
        } catch (Throwable ignored) {
        }
        return null;
    }
}
