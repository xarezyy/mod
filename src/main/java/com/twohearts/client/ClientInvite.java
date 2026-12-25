package com.twohearts.client;

import com.twohearts.network.Network;
import com.twohearts.romantic.Action;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/** Входящее приглашение, которое сейчас ждёт ответа. */
public final class ClientInvite {
    public static String from = "";
    public static Action action;

    private ClientInvite() {}

    public static void set(String name, Action value) {
        from = name;
        action = value;
    }

    public static void reply(boolean accept) {
        if (action == null) return;
        ClientPlayNetworking.send(new Network.ReplyC2S(accept ? 1 : 0));
        action = null;
    }
}
