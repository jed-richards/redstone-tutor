package dev.jedrichards.redstonetutor.ui;

import java.util.List;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import dev.jedrichards.redstonetutor.content.CheckSpec;
import dev.jedrichards.redstonetutor.content.Materials;
import dev.jedrichards.redstonetutor.content.StepSpec;
import dev.jedrichards.redstonetutor.session.ActiveBuild;
import dev.jedrichards.redstonetutor.session.CheckRunner;
import dev.jedrichards.redstonetutor.session.Session;

/** The box in the top-left: the build's name and what to do next (a step or a check). */
public final class StepHud {
	private static final int PADDING = 4;
	private static final int MAX_WIDTH = 240;
	private static final int BACKGROUND = 0xA0000000;
	private static final int TITLE = 0xFFFF5555;
	private static final int TEXT = 0xFFFFFFFF;
	private static final int GOOD = 0xFF55FF55;
	private static final int BAD = 0xFFFF7070;
	private static final int DIM = 0xFFA0A0A0;

	private record Line(String text, int color) {
	}

	private StepHud() {
	}

	public static void extractHud(GuiGraphicsExtractor graphics) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.gui.screen() != null) {
			return;
		}
		ActiveBuild build = Session.active();
		if (build == null) {
			ConceptCard.extract(graphics, 4, 4);
			return;
		}
		Font font = minecraft.font;
		List<Line> lines = new java.util.ArrayList<>();
		lines.add(new Line(build.spec().title(), TITLE));

		switch (Session.phase()) {
			case BUILDING -> {
				List<StepSpec> steps = build.spec().steps();
				int step = Math.min(Session.step(), steps.size() - 1);
				lines.add(new Line("Step " + (step + 1) + "/" + steps.size() + ": " + steps.get(step).text(), TEXT));
				lines.addAll(extraBuildingLines());
			}
			case CHECKING -> {
				CheckRunner runner = Session.checks();
				List<CheckSpec> checks = build.spec().checks();
				CheckSpec check = checks.get(runner.index());
				if (runner.justPassed()) {
					lines.add(new Line("✔ That works!", GOOD));
				}
				lines.add(new Line("Does it work? " + (runner.index() + 1) + "/" + checks.size() + ": " + check.text(), TEXT));
				if (runner.failed()) {
					lines.add(new Line("✘ Nothing happened. " + check.hint(), BAD));
				}
			}
			case DONE -> {
				lines.add(new Line("✔ Built and working! Press G to hide this.", GOOD));
				lines.add(new Line("Press R to pick the next build.", DIM));
			}
		}

		// Wrap long lines so the box doesn't run across the screen.
		List<FormattedCharSequence> wrapped = new java.util.ArrayList<>();
		List<Integer> colors = new java.util.ArrayList<>();
		int width = 0;
		for (Line line : lines) {
			for (FormattedCharSequence part : font.split(Component.literal(line.text()), MAX_WIDTH)) {
				wrapped.add(part);
				colors.add(line.color());
				width = Math.max(width, font.width(part));
			}
		}
		int x = 4;
		int y = 4;
		int height = PADDING * 2 + wrapped.size() * (font.lineHeight + 2) - 2;
		graphics.fill(x, y, x + width + PADDING * 2, y + height, BACKGROUND);
		int lineY = y + PADDING;
		for (int i = 0; i < wrapped.size(); i++) {
			graphics.text(font, wrapped.get(i), x + PADDING, lineY, colors.get(i));
			lineY += font.lineHeight + 2;
		}
		ConceptCard.extract(graphics, x, y + height + 4);
	}

	/** While building in survival: what you still need but aren't carrying. */
	private static List<Line> extraBuildingLines() {
		Minecraft minecraft = Minecraft.getInstance();
		ActiveBuild build = Session.active();
		if (build == null || minecraft.player == null || minecraft.level == null || minecraft.player.hasInfiniteMaterials()) {
			return List.of();
		}
		Map<Materials.Requirement, Integer> remaining = Materials.of(build.spec(),
				block -> build.status(minecraft.level, block) != ActiveBuild.Status.PLACED);
		StringBuilder missing = new StringBuilder();
		for (Map.Entry<Materials.Requirement, Integer> entry : remaining.entrySet()) {
			int short_ = entry.getValue() - entry.getKey().count(minecraft.player.getInventory());
			if (short_ > 0) {
				if (!missing.isEmpty()) {
					missing.append(", ");
				}
				String name = entry.getKey().name();
				if (entry.getKey().spec() != null && entry.getKey().spec().label() != null) {
					name = entry.getKey().spec().label(); // "any button", lower case mid-sentence
				}
				missing.append(short_).append(" ").append(name);
			}
		}
		return missing.isEmpty() ? List.of() : List.of(new Line("Missing: " + missing, BAD));
	}
}
