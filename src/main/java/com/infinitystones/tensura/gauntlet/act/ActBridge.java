package com.infinitystones.tensura.gauntlet.act;

/** Keeps the client classes out of the server's class loading: only touched from the client packet handler. */
final class ActBridge {
    static void accept(ActNet.Msg m) { com.infinitystones.tensura.gauntlet.act.client.ActFx.accept(m); }

    private ActBridge() {}
}
