package com.twohearts.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.twohearts.items.ModItems;
import com.twohearts.network.Network;
import com.twohearts.romantic.Action;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Круговое меню. Выбор — направлением мыши от центра: щёлкнуть по сектору
 * или просто отпустить клавишу меню, наведя на него.
 */
public class RadialMenuScreen extends Screen {
    private static final int INNER = 62;
    private static final int OUTER = 104;
    private static final int DEAD_ZONE = 30;
    private static final long HOLD_MILLIS = 250;

    private record Entry(String title, Item icon, boolean enabled, Runnable run) {}

    private final KeyMapping openKey;
    private final List<Entry> entries = new ArrayList<>();
    private final long openedAt = System.currentTimeMillis();
    private UUID partner;
    private String partnerName;
    private int hovered = -1;

    public RadialMenuScreen(KeyMapping openKey) {
        super(Component.literal("Маленькие моменты"));
        this.openKey = openKey;
    }

    @Override
    protected void init() {
        findPartner();
        entries.clear();
        if (ClientInvite.action != null) {
            entries.add(new Entry("Принять", Items.LIME_DYE, true, () -> ClientInvite.reply(true)));
            entries.add(new Entry("Отклонить", Items.BARRIER, true, () -> ClientInvite.reply(false)));
            return;
        }
        for (Action action : Action.values()) {
            entries.add(new Entry(action.title, icon(action), partner != null || action == Action.SIT, () -> {
                UUID target = action == Action.SIT ? minecraft.player.getUUID() : partner;
                ClientPlayNetworking.send(new Network.InviteC2S(target, action.ordinal()));
            }));
        }
        entries.add(new Entry("Прекратить", Items.BARRIER, true,
                () -> ClientPlayNetworking.send(new Network.ReplyC2S(2))));
    }

    private static Item icon(Action action) {
        return switch (action) {
            case KISS -> Items.POPPY;
            case HUG -> ModItems.RED_SCARF;
            case HUG_BACK -> ModItems.PINK_SCARF;
            case HUG_LONG -> Items.CLOCK;
            case HOLD_HANDS -> Items.LEAD;
            case CARRY -> Items.SADDLE;
            case CARRY_BRIDAL -> Items.CAKE;
            case SIT_TOGETHER -> Items.OAK_STAIRS;
            case LEAN -> Items.PINK_TULIP;
            case TEA -> ModItems.HOT_COCOA;
            case SLEEP -> Items.RED_BED;
            case WISH -> Items.NETHER_STAR;
            case SIT -> Items.SNOW_BLOCK;
        };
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

    /** Номер сектора под курсором; сектор 0 смотрит вверх, дальше по часовой стрелке. */
    private int sectorAt(double mouseX, double mouseY) {
        double dx = mouseX - width / 2.0;
        double dy = mouseY - height / 2.0;
        if (dx * dx + dy * dy < DEAD_ZONE * DEAD_ZONE) return -1;
        double step = Math.PI * 2 / entries.size();
        double angle = Math.atan2(dy, dx) + Math.PI / 2 + step / 2;
        return (int) Math.floor(Mth.positiveModulo(angle, Math.PI * 2) / step) % entries.size();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        hovered = sectorAt(mouseX, mouseY);
        int cx = width / 2;
        int cy = height / 2;
        float step = Mth.TWO_PI / entries.size();

        for (int i = 0; i < entries.size(); i++) {
            Entry entry = entries.get(i);
            boolean selected = i == hovered && entry.enabled();
            int color = selected ? 0xF0E86A9A : entry.enabled() ? (i % 2 == 0 ? 0xD0324E7A : 0xD03E5E8E) : 0x90404858;
            float middle = i * step - Mth.HALF_PI;
            sector(graphics, cx, cy, middle - step / 2 + 0.012F, middle + step / 2 - 0.012F,
                    INNER, selected ? OUTER + 6 : OUTER, color);
        }
        sector(graphics, cx, cy, 0, Mth.TWO_PI, INNER - 4, INNER - 2, 0xFFE8C468);
        graphics.flush();

        int iconRadius = (INNER + OUTER) / 2;
        for (int i = 0; i < entries.size(); i++) {
            float middle = i * step - Mth.HALF_PI;
            int x = cx + Math.round(Mth.cos(middle) * iconRadius) - 8;
            int y = cy + Math.round(Mth.sin(middle) * iconRadius) - 8;
            graphics.renderItem(new ItemStack(entries.get(i).icon()), x, y);
        }

        String title = hovered >= 0 ? entries.get(hovered).title() : "❄ ❤ ❄";
        String subtitle = ClientInvite.action != null ? ClientInvite.from + ": " + ClientInvite.action.title
                : partnerName == null ? "Подойди ближе" : "Рядом: " + partnerName;
        graphics.drawCenteredString(font, title, cx, cy - 10, 0xFFFFFF);
        graphics.drawCenteredString(font, subtitle, cx, cy + 4, 0xFFC4DA);
    }

    /** Кусок кольца, собранный из четырёхугольников. */
    private static void sector(GuiGraphics graphics, int cx, int cy, float from, float to,
                               int inner, int outer, int color) {
        VertexConsumer buffer = graphics.bufferSource().getBuffer(RenderType.gui());
        Matrix4f matrix = graphics.pose().last().pose();
        int parts = Math.max(2, Mth.ceil((to - from) * 16));
        for (int i = 0; i < parts; i++) {
            float a = from + (to - from) * i / parts;
            float b = from + (to - from) * (i + 1) / parts;
            buffer.addVertex(matrix, cx + Mth.cos(a) * outer, cy + Mth.sin(a) * outer, 0).setColor(color);
            buffer.addVertex(matrix, cx + Mth.cos(a) * inner, cy + Mth.sin(a) * inner, 0).setColor(color);
            buffer.addVertex(matrix, cx + Mth.cos(b) * inner, cy + Mth.sin(b) * inner, 0).setColor(color);
            buffer.addVertex(matrix, cx + Mth.cos(b) * outer, cy + Mth.sin(b) * outer, 0).setColor(color);
        }
    }

    private void choose(int index) {
        if (index < 0 || !entries.get(index).enabled()) return;
        entries.get(index).run().run();
        onClose();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            choose(sectorAt(mouseX, mouseY));
            return true;
        }
        onClose();
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // Повторное нажатие закрывает меню; автоповтор удерживаемой клавиши не считается.
        if (openKey.matches(keyCode, scanCode) && System.currentTimeMillis() - openedAt > 1000 && hovered < 0) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        if (openKey.matches(keyCode, scanCode) && System.currentTimeMillis() - openedAt > HOLD_MILLIS) {
            choose(hovered);
            return true;
        }
        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
