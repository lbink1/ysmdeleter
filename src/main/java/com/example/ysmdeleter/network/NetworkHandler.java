package com.example.ysmdeleter.network;

import com.example.ysmdeleter.logic.YsmModelDeleter;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public class NetworkHandler {
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(
                DeleteYsmModelPayload.TYPE,
                DeleteYsmModelPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof ServerPlayer sp) {
                        YsmModelDeleter.deleteModel(sp, payload.modelId());
                    }
                })
        );
    }
}
