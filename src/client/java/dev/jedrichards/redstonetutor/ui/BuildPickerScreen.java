package dev.jedrichards.redstonetutor.ui;

import java.util.List;
import java.util.Map;

import org.jspecify.annotations.Nullable;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import dev.jedrichards.redstonetutor.content.BuildSpec;
import dev.jedrichards.redstonetutor.content.Builds;
import dev.jedrichards.redstonetutor.content.Concepts;
import dev.jedrichards.redstonetutor.content.Materials;
import dev.jedrichards.redstonetutor.content.StepSpec;
import dev.jedrichards.redstonetutor.progress.Progress;
import dev.jedrichards.redstonetutor.session.Session;

/**
 * Pick a build: list on the left, details on the right (what it does, what it teaches, what it
 * needs), then "Build this" closes the screen so you can place it with G. The details panel
 * clips to the space above the buttons and scrolls with the mouse wheel when it doesn't fit,
 * so it works at any window size and GUI scale.
 */
public class BuildPickerScreen extends Screen {
	private static final int MARGIN = 12;
	private static final int ROW = 22;
	private static final int ITEM_ROW = 18;
	private static final int MATERIAL_COLUMN = 120;
	private final List<BuildSpec> builds = Builds.all();
	private @Nullable BuildSpec selected;
	private int listWidth;
	private double scroll;
	private int contentHeight;

	public BuildPickerScreen() {
		super(Component.translatable("redstonetutor.picker.title"));
		this.selected = Session.selected();
	}

	@Override
	protected void init() {
		this.listWidth = Math.clamp(this.width / 3, 110, 190);
		int y = this.top();
		for (BuildSpec spec : this.builds) {
			String mark = Progress.isFinished(spec.id()) ? "✔ " : "";
			this.addRenderableWidget(Button.builder(Component.literal(mark + spec.title()), button -> this.select(spec))
					.pos(MARGIN, y)
					.size(this.listWidth, 20)
					.build());
			y += ROW;
		}

		int x = this.detailX();
		int buttonWidth = Math.min(140, (this.detailWidth() - 8) / 2);
		this.addRenderableWidget(Button.builder(Component.translatable("redstonetutor.picker.build"), button -> this.build())
				.pos(x, this.height - MARGIN - 20)
				.size(buttonWidth, 20)
				.build());
		this.addRenderableWidget(Button.builder(Component.translatable("redstonetutor.handbook.open"),
						button -> this.minecraft.gui.setScreen(new HandbookScreen(this)))
				.pos(x + buttonWidth + 8, this.height - MARGIN - 20)
				.size(buttonWidth, 20)
				.build());
	}

	private void select(BuildSpec spec) {
		this.selected = spec;
		this.scroll = 0;
	}

	/** Picks the build and closes the screen. Overridden behaviour for creative lives in {@link CreativeKit}. */
	private void build() {
		if (this.selected == null) {
			return;
		}
		Session.select(this.selected.id());
		CreativeKit.give(this.minecraft, this.selected);
		this.minecraft.player.sendSystemMessage(Component.translatable("redstonetutor.picker.placed_hint", this.selected.title()));
		this.onClose();
	}

	private int top() {
		return MARGIN + 16;
	}

	private int detailX() {
		return MARGIN * 2 + this.listWidth;
	}

	private int detailWidth() {
		return this.width - this.detailX() - MARGIN;
	}

	private int detailBottom() {
		return this.height - MARGIN - 24;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		if (x >= this.detailX()) {
			int visible = this.detailBottom() - this.top();
			this.scroll = Math.clamp(this.scroll - scrollY * 12, 0.0, (double) Math.max(0, this.contentHeight - visible));
			return true;
		}
		return super.mouseScrolled(x, y, scrollX, scrollY);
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

		int x = this.detailX();
		int width = this.detailWidth();
		int top = this.top();
		int bottom = this.detailBottom();
		graphics.enableScissor(x, top, x + width, bottom);
		int y = top - (int) this.scroll;
		y = this.details(graphics, x, y, width);
		graphics.disableScissor();

		this.contentHeight = y + (int) this.scroll - top;
		int visible = bottom - top;
		if (this.contentHeight > visible) {
			// A small scrollbar so it's obvious there's more.
			int barHeight = Math.max(10, visible * visible / this.contentHeight);
			int barY = top + (int) ((visible - barHeight) * this.scroll / (this.contentHeight - visible));
			graphics.fill(x + width - 2, top, x + width, bottom, 0x40FFFFFF);
			graphics.fill(x + width - 2, barY, x + width, barY + barHeight, 0xC0FFFFFF);
		}
	}

	/** Draws the details starting at y and returns the y after them. */
	private int details(GuiGraphicsExtractor graphics, int x, int y, int width) {
		int textWidth = width - 6;
		graphics.text(this.font, this.selected.title(), x, y, 0xFFFFFF55);
		y += this.font.lineHeight + 4;
		for (FormattedCharSequence line : this.font.split(Component.literal(this.selected.summary()), textWidth)) {
			graphics.text(this.font, line, x, y, 0xFFFFFFFF);
			y += this.font.lineHeight;
		}
		y += 4;

		StringBuilder teaches = new StringBuilder();
		for (StepSpec step : this.selected.steps()) {
			if (step.concept() != null && Concepts.get(step.concept()) != null) {
				if (!teaches.isEmpty()) {
					teaches.append(", ");
				}
				teaches.append(Concepts.get(step.concept()).title());
			}
		}
		String info = this.selected.steps().size() + " steps" + (teaches.isEmpty() ? "" : " · Teaches: " + teaches);
		for (FormattedCharSequence line : this.font.split(Component.literal(info), textWidth)) {
			graphics.text(this.font, line, x, y, 0xFF80D0FF);
			y += this.font.lineHeight;
		}
		y += 6;
		return this.materials(graphics, x, y, textWidth);
	}

	/** The materials list: item icon, how many you need, and how many you have (green when enough). */
	private int materials(GuiGraphicsExtractor graphics, int x, int y, int width) {
		Map<Materials.Requirement, Integer> materials = Materials.of(this.selected);
		if (materials.isEmpty()) {
			return y;
		}
		boolean creative = this.minecraft.player != null && this.minecraft.player.hasInfiniteMaterials();
		graphics.text(this.font, creative ? "Materials" : "Materials (have/need)", x, y, 0xFFA0A0A0);
		y += this.font.lineHeight + 3;
		int columns = Math.max(1, width / MATERIAL_COLUMN);
		int columnWidth = width / columns;
		int column = 0;
		for (Map.Entry<Materials.Requirement, Integer> entry : materials.entrySet()) {
			Materials.Requirement requirement = entry.getKey();
			int need = entry.getValue();
			int have = this.minecraft.player == null ? 0 : requirement.count(this.minecraft.player.getInventory());
			int cx = x + column * columnWidth;
			graphics.item(new ItemStack(requirement.item()), cx, y);
			String label = (creative ? need + "× " : Math.min(have, need) + "/" + need + " ") + requirement.name();
			label = this.font.plainSubstrByWidth(label, columnWidth - 20);
			int color = creative || have >= need ? 0xFF7CFF7C : 0xFFFF8080;
			graphics.text(this.font, label, cx + 18, y + 4, color);
			if (++column >= columns) {
				column = 0;
				y += ITEM_ROW;
			}
		}
		return column == 0 ? y : y + ITEM_ROW;
	}

	public @Nullable BuildSpec selected() {
		return this.selected;
	}
}
