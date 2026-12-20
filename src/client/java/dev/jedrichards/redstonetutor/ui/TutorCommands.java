package dev.jedrichards.redstonetutor.ui;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;

import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.network.chat.Component;

import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;

import dev.jedrichards.redstonetutor.content.BuildSpec;
import dev.jedrichards.redstonetutor.content.Builds;
import dev.jedrichards.redstonetutor.session.Session;

/**
 * {@code /redstonetutor list | pick <build> | stop}. A stand-in for the build picker screen
 * (milestone 3); also handy for testing. Client-side, so it works on any server.
 */
public final class TutorCommands {
	private TutorCommands() {
	}

	public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher) {
		dispatcher.register(literal("redstonetutor")
				.then(literal("list").executes(context -> {
					for (BuildSpec spec : Builds.all()) {
						context.getSource().sendFeedback(Component.literal(spec.id() + " - " + spec.title()));
					}
					return Builds.all().size();
				}))
				.then(literal("pick")
						.then(argument("build", StringArgumentType.word())
								.suggests((context, builder) -> SuggestionContext.suggest(
										Builds.all().stream().map(BuildSpec::id), builder))
								.executes(context -> {
									String id = StringArgumentType.getString(context, "build");
									if (!Session.select(id)) {
										context.getSource().sendError(Component.literal("No build called " + id));
										return 0;
									}
									context.getSource().sendFeedback(Component.literal(
											"Picked " + Builds.get(id).title() + ". Look at the ground and press G to place it."));
									return 1;
								})))
				.then(literal("stop").executes(context -> {
					Session.clear();
					return 1;
				})));
	}
}
