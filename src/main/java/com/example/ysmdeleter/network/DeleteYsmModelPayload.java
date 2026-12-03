package com.example.ysmdeleter.network;

import com.example.ysmdeleter.YsmDeleterMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record DeleteYsmModelPayload(String modelId) implements CustomPacketPayload {
    public static final Type<DeleteYsmModelPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(YsmDeleterMod.MODID, "delete_ysm_model"));

    public static final StreamCodec<RegistryFriendlyByteBuf, DeleteYsmModelPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8,
            DeleteYsmModelPayload::modelId,
            DeleteYsmModelPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
