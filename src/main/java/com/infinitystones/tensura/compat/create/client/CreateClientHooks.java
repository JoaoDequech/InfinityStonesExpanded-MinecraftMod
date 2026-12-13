package com.infinitystones.tensura.compat.create.client;

/** Client-side Create hooks (partials, Ponder, link fx, outlines). Only ever loaded when Create is installed. */
public final class CreateClientHooks {
    private CreateClientHooks() {}

    public static void init() {
        com.infinitystones.tensura.compat.create.client.SpacePartials.init();
        net.createmod.ponder.foundation.PonderIndex.addPlugin(new com.infinitystones.tensura.compat.create.ponder.SpacePonder());
        if (com.infinitystones.tensura.compat.create.CreateCompat.realityLine()) net.createmod.ponder.foundation.PonderIndex.addPlugin(new com.infinitystones.tensura.compat.create.ponder.RealityPonder());
        if (com.infinitystones.tensura.compat.create.CreateCompat.realityLine()) net.createmod.ponder.foundation.PonderIndex.addPlugin(new com.infinitystones.tensura.compat.create.ponder.TimePonder());
        com.infinitystones.tensura.compat.create.client.SocketLinkFx.install();
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(com.infinitystones.tensura.compat.create.client.GroveTargetOutline::render);
    }
}
