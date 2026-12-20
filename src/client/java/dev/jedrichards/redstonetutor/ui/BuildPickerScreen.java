package dev.jedrichards.redstonetutor.ui;

import java.util.List;

import org.jspecify.annotations.Nullable;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import dev.jedrichards.redstonetutor.content.BuildSpec;
import dev.jedrichards.redstonetutor.content.Builds;
import dev.jedrichards.redstonetutor.content.Concepts;
import dev.jedrichards.redstonetutor.content.StepSpec;
import dev.jedrichards.redstonetutor.progress.Progress;
import dev.jedrichards.redstonetutor.session.Session;

/**
 * Pick a build: list on the left, details on the right (what it does, what it teaches, how many
 * steps), then "Build this" closes the screen so you can place it with G.
 */
public class BuildPickerScreen extends Screen {
	private static final int MARGIN = 12;
	private static final int LIST_WIDTH = 190;
	private static final int ROW = 22;
	private final List<BuildSpec> builds = Builds.all();
	private @Nullable BuildSpec selected;

	public BuildPickerScreen() {
		super(Component.translatable("redstonetutor.picker.title"));
		this.selected = Session.selected();
	}

	@Override
	protected void init() {
		int y = MARGIN + 16;
		for (BuildSpec spec : this.builds) {
			String mark = Progress.isFinished(spec.id()) ? "✔ " : "";
			this.addRenderableWidget(Button.builder(Component.literal(mark + spec.title()), button -> this.selected = spec)
					.pos(MARGIN, y)
					.size(LIST_WIDTH, 20)
					.build());
			y += ROW;
		}

		int detailX = MARGIN * 2 + LIST_WIDTH;
		int detailWidth = this.width - detailX - MARGIN;
		this.addRenderableWidget(Button.builder(Component.translatable("redstonetutor.picker.build"), button -> {
					if (this.selected != null) {
						Session.select(this.selected.id());
						this.minecraft.player.sendSystemMessage(Component.translatable("redstonetutor.picker.placed_hint", this.selected.title()));
						this.onClose();
					}
				})
				.pos(detailX, this.height - MARGIN - 20)
				.size(Math.min(140, detailWidth / 2 - 4), 20)
				.build());
		this.addRenderableWidget(Button.builder(Component.translatable("redstonetutor.handbook.open"),
						button -> this.minecraft.gui.setScreen(new HandbookScreen(this)))
				.pos(detailX + Math.min(140, detailWidth / 2 - 4) + 8, this.height - MARGIN - 20)
				.size(Math.min(140, detailWidth / 2 - 4), 20)
				.build());
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		graphics.text(this.font, this.title, MARGIN, MARGIN, 0xFFFF5555);
		if (this.builds.isEmpty()) {
			graphics.text(this.font, Component.translatable("redstonetutor.picker.none"), MARGIN, MARGIN + 20, 0xFFFFFFFF);
			return;
		}
		if (this.selected == null) {
			return;
		}

		int x = MARGIN * 2 + LIST_WIDTH;
		int width = this.width - x - MARGIN;
		int y = MARGIN + 16;
		graphics.text(this.font, this.selected.title(), x, y, 0xFFFFFF55);
		y += this.font.lineHeight + 6;
		for (FormattedCharSequence line : this.font.split(Component.literal(this.selected.summary()), width)) {
			graphics.text(this.font, line, x, y, 0xFFFFFFFF);
			y += this.font.lineHeight;
		}
		y += 6;
		graphics.text(this.font, this.selected.steps().size() + " steps", x, y, 0xFFA0A0A0);
		y += this.font.lineHeight + 6;

		StringBuilder teaches = new StringBuilder();
		for (StepSpec step : this.selected.steps()) {
			if (step.concept() != null && Concepts.get(step.concept()) != null) {
				if (!teaches.isEmpty()) {
					teaches.append(", ");
				}
				teaches.append(Concepts.get(step.concept()).title());
			}
		}
		if (!teaches.isEmpty()) {
			for (FormattedCharSequence line : this.font.split(Component.literal("Teaches: " + teaches), width)) {
				graphics.text(this.font, line, x, y, 0xFF80D0FF);
				y += this.font.lineHeight;
			}
			y += 6;
		}
		this.extractDetails(graphics, x, y, width);
	}

	/** Hook for extra details under the summary (materials list, added in milestone 5). */
	protected void extractDetails(GuiGraphicsExtractor graphics, int x, int y, int width) {
	}

	public @Nullable BuildSpec selected() {
		return this.selected;
	}
}
