package dev.jedrichards.redstonetutor.ui;

import java.util.List;

import org.jspecify.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import dev.jedrichards.redstonetutor.content.ConceptSpec;
import dev.jedrichards.redstonetutor.content.Concepts;
import dev.jedrichards.redstonetutor.progress.Progress;

/**
 * The card that pops up under the step box the first time a build uses a concept, e.g. "This
 * torch is a NOT gate". Stays for a while, then the concept lives on in the handbook.
 */
public final class ConceptCard {
	private static final int SHOW_TICKS = 20 * 12;
	private static final int WIDTH = 220;
	private static final int PADDING = 4;
	private static @Nullable ConceptSpec shown;
	private static int ticksLeft;

	private ConceptCard() {
	}

	/** Shows the card if this is the first time the player meets the concept. */
	public static void offer(@Nullable String conceptId) {
		if (conceptId == null) {
			return;
		}
		ConceptSpec concept = Concepts.get(conceptId);
		if (concept != null && Progress.markSeen(conceptId)) {
			shown = concept;
			ticksLeft = SHOW_TICKS;
		}
	}

	public static @Nullable ConceptSpec shown() {
		return ticksLeft > 0 ? shown : null;
	}

	public static void dismiss() {
		ticksLeft = 0;
	}

	public static void tick() {
		if (ticksLeft > 0) {
			ticksLeft--;
		}
	}

	/** Draws the card with its top-left at (x, y); returns its height (0 if nothing shown). */
	public static int extract(GuiGraphicsExtractor graphics, int x, int y) {
		ConceptSpec concept = shown();
		if (concept == null) {
			return 0;
		}
		Font font = Minecraft.getInstance().font;
		List<FormattedCharSequence> lines = font.split(Component.literal(concept.card()), WIDTH - PADDING * 2);
		String footer = "New in your handbook (R)";
		int height = PADDING * 2 + font.lineHeight * (lines.size() + 2) + 4;
		graphics.fill(x, y, x + WIDTH, y + height, 0xE0102030);
		graphics.fill(x, y, x + 2, y + height, 0xFFFFD84A);
		int lineY = y + PADDING;
		graphics.text(font, "New idea: " + concept.title(), x + PADDING + 2, lineY, 0xFFFFD84A);
		lineY += font.lineHeight + 2;
		for (FormattedCharSequence line : lines) {
			graphics.text(font, line, x + PADDING + 2, lineY, 0xFFFFFFFF);
			lineY += font.lineHeight;
		}
		graphics.text(font, footer, x + PADDING + 2, lineY + 2, 0xFF9090A0);
		return height;
	}
}
