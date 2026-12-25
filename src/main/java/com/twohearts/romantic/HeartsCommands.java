package com.twohearts.romantic;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import static net.minecraft.commands.Commands.literal;

/** /hearts stop | accept | decline | invites on|off */
public final class HeartsCommands {
    private HeartsCommands() {}

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) -> dispatcher.register(
                literal("hearts")
                        .then(literal("stop").executes(c -> {
                            InteractionManager.stop(c.getSource().getPlayerOrException());
                            return 1;
                        }))
                        .then(literal("accept").executes(c -> {
                            InteractionManager.answer(c.getSource().getPlayerOrException(), true);
                            return 1;
                        }))
                        .then(literal("decline").executes(c -> {
                            InteractionManager.answer(c.getSource().getPlayerOrException(), false);
                            return 1;
                        }))
                        .then(literal("invites")
                                .then(literal("on").executes(c -> setMuted(c, false)))
                                .then(literal("off").executes(c -> setMuted(c, true))))));
    }

    private static int setMuted(CommandContext<CommandSourceStack> context, boolean muted)
            throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        InviteSettings.get(player.server).setMuted(player.getUUID(), muted);
        player.sendSystemMessage(Component.literal(muted ? "Приглашения выключены." : "Приглашения включены ❤"));
        return 1;
    }
}
