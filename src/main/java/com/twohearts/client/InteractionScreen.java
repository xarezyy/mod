package com.twohearts.client;

import com.twohearts.network.Network;
import com.twohearts.romantic.Action;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

import java.util.UUID;

/** Меню «Маленькие моменты»: зимний градиент, розовые акценты. */
public class InteractionScreen extends Screen {
    private static final int BUTTON_W = 130;
    private static final int PANEL_W = BUTTON_W * 2 + 30;
    private static final int PANEL_H = 232;

    private UUID partner;
    private String partnerName;

    public InteractionScreen() {
        super(Component.literal("Маленькие моменты"));
    }

    @Override
    protected void init() {
        findPartner();
        int left = (width - PANEL_W) / 2 + 10;
        int top = (height - PANEL_H) / 2 + 34;

        int index = 0;
        for (Action action : Action.values()) {
            Button button = Button.builder(Component.literal(action.title), b -> {
                        UUID target = action == Action.SIT ? minecraft.player.getUUID() : partner;
                        ClientPlayNetworking.send(new Network.InviteC2S(target, action.ordinal()));
                        onClose();
                    })
                    .bounds(left + (index % 2) * (BUTTON_W + 10), top + (index / 2) * 22, BUTTON_W, 20)
                    .build();
            button.active = partner != null || action == Action.SIT;
            addRenderableWidget(button);
            index++;
        }

        int bottom = top + 7 * 22 + 4;
        if (ClientInvite.action != null) {
            addRenderableWidget(Button.builder(Component.literal("✔ Принять"), b -> answer(true))
                    .bounds(left, bottom, BUTTON_W, 20).build());
            addRenderableWidget(Button.builder(Component.literal("✖ Отклонить"), b -> answer(false))
                    .bounds(left + BUTTON_W + 10, bottom, BUTTON_W, 20).build());
        } else {
            addRenderableWidget(Button.builder(Component.literal("Прекратить"), b -> {
                        ClientPlayNetworking.send(new Network.ReplyC2S(2));
                        onClose();
                    })
                    .bounds(left, bottom, BUTTON_W * 2 + 10, 20).build());
        }
    }

    private void answer(boolean accept) {
        ClientInvite.reply(accept);
        onClose();
    }

    /** Ближайший игрок в пределах четырёх блоков. */
    private void findPartner() {
        partner = null;
        partnerName = null;
        double best = 4.0 * 4.0;
        for (Player other : minecraft.level.players()) {
            if (other == minecraft.player || other.isSpectator()) continue;
            double distance = other.distanceToSqr(minecraft.player);
            if (distance <= best) {
                best = distance;
                partner = other.getUUID();
                partnerName = other.getGameProfile().getName();
            }
        }
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        int x = (width - PANEL_W) / 2;
        int y = (height - PANEL_H) / 2;
        graphics.fill(x - 2, y - 2, x + PANEL_W + 2, y + PANEL_H + 2, 0xFFE8C468);
        graphics.fillGradient(x, y, x + PANEL_W, y + PANEL_H, 0xF0324E7A, 0xF07A4A72);
        graphics.drawCenteredString(font, "❄ Маленькие моменты ❤", width / 2, y + 8, 0xFFFFFF);
        String subtitle = partnerName == null ? "Подойди к партнёру поближе" : "Рядом: " + partnerName;
        graphics.drawCenteredString(font, subtitle, width / 2, y + 20, 0xFFC4DA);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
