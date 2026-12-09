package com.zacmods.goldgrabber.fabric.command;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.zacmods.goldgrabber.core.BuiltInLevels;
import com.zacmods.goldgrabber.core.Level;
import com.zacmods.goldgrabber.fabric.game.Sessions;
import java.util.List;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * How to get in for now (a proper entry block comes later). Anyone can use these.
 *
 * <pre>
 * /goldgrabber play [level]   go to the arena and play (level 1 if left out)
 * /goldgrabber leave          go back to where you were
 * /goldgrabber levels         list the levels
 * </pre>
 */
public final class GoldGrabberCommands {
	private GoldGrabberCommands() {
	}

	public static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
			// One word per level number: 26.4 no longer accepts Brigadier's plain number argument.
			LiteralArgumentBuilder<CommandSourceStack> play = Commands.literal("play").executes(c -> play(c, 1));
			for (int i = 1; i <= BuiltInLevels.all().size(); i++) {
				int number = i;
				play.then(Commands.literal(Integer.toString(number)).executes(c -> play(c, number)));
			}
			dispatcher.register(Commands.literal("goldgrabber")
					.then(play)
					.then(Commands.literal("leave").executes(GoldGrabberCommands::leave))
					.then(Commands.literal("levels").executes(GoldGrabberCommands::levels)));
		});
	}

	private static int play(CommandContext<CommandSourceStack> c, int number) throws CommandSyntaxException {
		ServerPlayer player = c.getSource().getPlayerOrException();
		List<Level> levels = BuiltInLevels.all();
		if (number > levels.size()) {
			c.getSource().sendFailure(Component.literal("There are " + levels.size() + " levels."));
			return 0;
		}
		Component problem = Sessions.enter(player, number - 1);
		if (problem != null) {
			c.getSource().sendFailure(problem);
			return 0;
		}
		return 1;
	}

	private static int leave(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
		ServerPlayer player = c.getSource().getPlayerOrException();
		if (Sessions.of(player) == null) {
			c.getSource().sendFailure(Component.literal("You're not on a board."));
			return 0;
		}
		Sessions.leave(player);
		return 1;
	}

	private static int levels(CommandContext<CommandSourceStack> c) {
		List<Level> levels = BuiltInLevels.all();
		StringBuilder sb = new StringBuilder("Gold Grabber levels:");
		for (int i = 0; i < levels.size(); i++) {
			sb.append("\n ").append(i + 1).append(". ").append(levels.get(i).name());
		}
		c.getSource().sendSuccess(() -> Component.literal(sb.toString()), false);
		return levels.size();
	}
}
