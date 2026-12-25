package com.twohearts.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.twohearts.TwoHearts;
import com.twohearts.blocks.ModBlocks;
import com.twohearts.network.Network;
import com.twohearts.romantic.Action;
import com.twohearts.romantic.PoseState;
import com.twohearts.romantic.SeatEntity;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import org.lwjgl.glfw.GLFW;

public class TwoHeartsClient implements ClientModInitializer {
    private static KeyMapping menuKey;
    private static KeyMapping acceptKey;
    private static KeyMapping declineKey;
    private static boolean menuWasDown;

    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(TwoHearts.SEAT, NoopRenderer<SeatEntity>::new);
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.FESTIVE_STAR, RenderType.cutout());

        menuKey = key("wheel", GLFW.GLFW_KEY_X);
        acceptKey = key("accept", GLFW.GLFW_KEY_Y);
        declineKey = key("decline", GLFW.GLFW_KEY_N);

        ClientPlayNetworking.registerGlobalReceiver(Network.InviteS2C.TYPE, (payload, context) ->
                ClientInvite.set(payload.from(), Action.byId(payload.action())));

        ClientPlayNetworking.registerGlobalReceiver(Network.PoseS2C.TYPE, (payload, context) -> {
            Action action = Action.byId(payload.action());
            if (action == null) {
                PoseState.CLIENT.remove(payload.player());
            } else {
                long time = context.client().level.getGameTime();
                PoseState.CLIENT.put(payload.player(),
                        new PoseState(action, payload.partner(), payload.initiator(), time));
            }
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            PoseState.CLIENT.clear();
            ClientInvite.set("", null);
        });

        ClientTickEvents.END_CLIENT_TICK.register(TwoHeartsClient::tick);

        HudRenderCallback.EVENT.register((graphics, tickCounter) -> {
            if (ClientInvite.action == null) return;
            Minecraft client = Minecraft.getInstance();
            String title = "💕 " + ClientInvite.from + ": " + ClientInvite.action.title;
            String hint = acceptKey.getTranslatedKeyMessage().getString() + " — принять, "
                    + declineKey.getTranslatedKeyMessage().getString() + " — отклонить";
            int width = Math.max(client.font.width(title), client.font.width(hint)) + 16;
            int x = (graphics.guiWidth() - width) / 2;
            graphics.fillGradient(x, 12, x + width, 40, 0xD0324E7A, 0xD07A4A72);
            graphics.drawCenteredString(client.font, title, graphics.guiWidth() / 2, 16, 0xFFFFFF);
            graphics.drawCenteredString(client.font, hint, graphics.guiWidth() / 2, 28, 0xFFC4DA);
        });
    }

    private static KeyMapping key(String name, int code) {
        return KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.twohearts." + name, InputConstants.Type.KEYSYM, code, "category.twohearts"));
    }

    private static void tick(Minecraft client) {
        if (client.player == null || client.level == null) return;
        // X в игре уже занята панелями инструментов, поэтому клавишу опрашиваем напрямую.
        boolean down = client.screen == null && InputConstants.isKeyDown(client.getWindow().getWindow(),
                KeyBindingHelper.getBoundKeyOf(menuKey).getValue());
        if (down && !menuWasDown) client.setScreen(new RadialMenuScreen(menuKey));
        menuWasDown = down;
        while (acceptKey.consumeClick()) ClientInvite.reply(true);
        while (declineKey.consumeClick()) ClientInvite.reply(false);

        // Корпус персонажей разворачиваем туда, куда требует поза; голова остаётся свободной.
        for (Player player : client.level.players()) {
            PoseState pose = PoseState.CLIENT.get(player.getUUID());
            if (pose == null) continue;
            if (player.getVehicle() instanceof SeatEntity seat) {
                turnBody(player, seat.getYRot());
            } else if (pose.action().kind == Action.Kind.STANDING) {
                Player partner = client.level.getPlayerByUUID(pose.partner());
                if (partner == null) continue;
                if (pose.action() == Action.HUG_BACK) {
                    turnBody(player, player.getYRot());
                } else {
                    float yaw = (float) (Mth.atan2(partner.getZ() - player.getZ(),
                            partner.getX() - player.getX()) * Mth.RAD_TO_DEG) - 90.0F;
                    turnBody(player, yaw);
                }
            }
        }
    }

    private static void turnBody(Player player, float yaw) {
        player.yBodyRot = yaw;
    }
}
