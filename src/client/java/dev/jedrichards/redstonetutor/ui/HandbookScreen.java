package dev.jedrichards.redstonetutor.ui;

import java.util.List;

import org.jspecify.annotations.Nullable;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import dev.jedrichards.redstonetutor.content.ConceptSpec;
import dev.jedrichards.redstonetutor.content.Concepts;
import dev.jedrichards.redstonetutor.progress.Progress;

/**
 * Your redstone cheat sheet: every concept you've met in a build, with the full explanation and
 * an "expand it" idea. Concepts you haven't met yet show as locked.
 */
public class HandbookScreen extends Screen {
	private static final int MARGIN = 12;
	private static final int LIST_WIDTH = 130;
	private final @Nullable Screen parent;
	private final List<ConceptSpec> concepts = Concepts.all();
	private @Nullable ConceptSpec selected;

	public HandbookScreen(@Nullable Screen parent) {
		super(Component.translatable("redstonetutor.handbook.title"));
		this.parent = parent;
		this.selected = this.concepts.stream().filter(c -> Progress.hasSeen(c.id())).findFirst().orElse(null);
	}

	@Override
	protected void init() {
		int y = MARGIN + 16;
		for (ConceptSpec concept : this.concepts) {
			boolean seen = Progress.hasSeen(concept.id());
			Button button = Button.builder(Component.literal(seen ? concept.title() : "???"), b -> this.selected = concept)
					.pos(MARGIN, y)
					.size(LIST_WIDTH, 20)
					.build();
			button.active = seen;
			this.addRenderableWidget(button);
			y += 22;
		}
		this.addRenderableWidget(Button.builder(Component.translatable("redstonetutor.handbook.back"), b -> this.onClose())
				.pos(this.width - MARGIN - 80, this.height - MARGIN - 20)
				.size(80, 20)
				.build());
	}

	@Override
	public void onClose() {
		this.minecraft.gui.setScreen(this.parent);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		graphics.text(this.font, this.title, MARGIN, MARGIN, 0xFFFF5555);
		int x = MARGIN * 2 + LIST_WIDTH;
		int width = this.width - x - MARGIN;
		int y = MARGIN + 16;
		if (this.selected == null) {
			for (FormattedCharSequence line : this.font.split(Component.translatable("redstonetutor.handbook.empty"), width)) {
				graphics.text(this.font, line, x, y, 0xFFFFFFFF);
				y += this.font.lineHeight;
			}
			return;
		}
		graphics.text(this.font, this.selected.title(), x, y, 0xFFFFD84A);
		y += this.font.lineHeight + 6;
		y = this.paragraph(graphics, this.selected.body(), x, y, width, 0xFFFFFFFF);
		if (!this.selected.expand().isEmpty()) {
			y += 8;
			graphics.text(this.font, "Expand it", x, y, 0xFF80D0FF);
			y += this.font.lineHeight + 2;
			this.paragraph(graphics, this.selected.expand(), x, y, width, 0xFFD0D0D0);
		}
	}

	/** Draws text with blank-line-separated paragraphs wrapped to width; returns the next y. */
	private int paragraph(GuiGraphicsExtractor graphics, String text, int x, int y, int width, int color) {
		for (String para : text.split("\n")) {
			if (para.isBlank()) {
				y += this.font.lineHeight / 2;
				continue;
			}
			for (FormattedCharSequence line : this.font.split(Component.literal(para), width)) {
				graphics.text(this.font, line, x, y, color);
				y += this.font.lineHeight;
			}
		}
		return y;
	}
}
