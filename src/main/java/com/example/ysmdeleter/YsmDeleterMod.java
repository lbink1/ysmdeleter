package com.example.ysmdeleter;

import com.example.ysmdeleter.network.NetworkHandler;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(YsmDeleterMod.MODID)
public class YsmDeleterMod {
    public static final String MODID = "ysmdeleter";

    public YsmDeleterMod(IEventBus modEventBus) {
        modEventBus.addListener(NetworkHandler::register);
    }
}
