package dev.jedrichards.redstonetutor.ui;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import dev.jedrichards.redstonetutor.content.StepSpec;
import dev.jedrichards.redstonetutor.session.ActiveBuild;
import dev.jedrichards.redstonetutor.session.Session;

/** A small box in the top-left: the build's name and what to place next. Polished in milestone 3. */
public final class StepHud {
	private static final int PADDING = 4;
	private static final int BACKGROUND = 0xA0000000;
	private static final int TITLE = 0xFFFF5555;
	private static final int TEXT = 0xFFFFFFFF;
	private static final int DONE = 0xFF55FF55;

	private StepHud() {
	}

	public static void extractHud(GuiGraphicsExtractor graphics) {
		Minecraft minecraft = Minecraft.getInstance();
		ActiveBuild build = Session.active();
		if (minecraft.gui.screen() != null) {
			return;
		}
		if (build == null) {
			ConceptCard.extract(graphics, 4, 4);
			return;
		}
		Font font = minecraft.font;
		List<StepSpec> steps = build.spec().steps();
		int step = Session.step();

		String title = build.spec().title();
		String line = step < steps.size()
				? "Step " + (step + 1) + "/" + steps.size() + ": " + steps.get(step).text()
				: "All placed! Next: check it works.";

		int width = Math.max(font.width(title), font.width(line)) + PADDING * 2;
		int height = font.lineHeight * 2 + PADDING * 3;
		int x = 4;
		int y = 4;
		graphics.fill(x, y, x + width, y + height, BACKGROUND);
		graphics.text(font, title, x + PADDING, y + PADDING, TITLE);
		graphics.text(font, line, x + PADDING, y + PADDING * 2 + font.lineHeight, step < steps.size() ? TEXT : DONE);
		ConceptCard.extract(graphics, x, y + height + 4);
	}
}
