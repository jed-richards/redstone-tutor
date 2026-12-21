package dev.jedrichards.redstonetutor.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import dev.jedrichards.redstonetutor.content.BuildSpec;
import dev.jedrichards.redstonetutor.content.Materials;

/**
 * In creative, "Build this" puts the build's materials in your hotbar, in build order. The first
 * nine go in the hotbar; any more go in the main inventory. Whatever was in those hotbar slots is
 * moved into the main inventory first, and a slot is only taken over when its item has somewhere
 * to go, so nothing is lost. Uses the same creative slot packets as the creative inventory, so it
 * works on servers too (as long as you're in creative there).
 */
public final class CreativeKit {
	private static final int HOTBAR = Inventory.SELECTION_SIZE;
	private static final int MAIN_END = Inventory.INVENTORY_SIZE;

	private CreativeKit() {
	}

	public static void give(Minecraft minecraft, BuildSpec spec) {
		if (minecraft.player == null || minecraft.gameMode == null || !minecraft.player.isCreative()) {
			return;
		}
		Inventory inventory = minecraft.player.getInventory();
		List<Materials.Requirement> requirements = new ArrayList<>();
		List<ItemStack> stacks = new ArrayList<>();
		for (Map.Entry<Materials.Requirement, Integer> entry : Materials.of(spec).entrySet()) {
			ItemStack stack = new ItemStack(entry.getKey().item());
			stack.setCount(Math.min(entry.getValue(), stack.getMaxStackSize()));
			requirements.add(entry.getKey());
			stacks.add(stack);
		}

		int skipped = 0;
		for (int i = 0; i < stacks.size(); i++) {
			int slot = i < HOTBAR ? makeRoomInHotbar(minecraft, inventory, i, requirements) : emptySlot(inventory, HOTBAR, MAIN_END);
			if (slot < 0) {
				slot = emptySlot(inventory, 0, MAIN_END);
			}
			if (slot < 0) {
				skipped++;
				continue;
			}
			set(minecraft, inventory, slot, stacks.get(i));
		}
		inventory.setSelectedSlot(0);
		if (skipped > 0) {
			minecraft.player.sendSystemMessage(Component.translatable("redstonetutor.kit.full", skipped));
		}
	}

	/** Frees hotbar slot {@code wanted} (moving what's there into the main inventory) and returns it, or -1. */
	private static int makeRoomInHotbar(Minecraft minecraft, Inventory inventory, int wanted, List<Materials.Requirement> requirements) {
		ItemStack current = inventory.getItem(wanted);
		if (current.isEmpty()) {
			return wanted;
		}
		int free = emptySlot(inventory, HOTBAR, MAIN_END);
		if (free < 0) {
			// Nowhere to put it: use another empty hotbar slot instead, if there is one.
			return emptySlot(inventory, 0, HOTBAR);
		}
		set(minecraft, inventory, free, current.copy());
		set(minecraft, inventory, wanted, ItemStack.EMPTY);
		return wanted;
	}

	private static int emptySlot(Inventory inventory, int from, int to) {
		for (int i = from; i < to; i++) {
			if (inventory.getItem(i).isEmpty()) {
				return i;
			}
		}
		return -1;
	}

	/** Sets an inventory slot on the client and tells the server, like the creative inventory does. */
	private static void set(Minecraft minecraft, Inventory inventory, int slot, ItemStack stack) {
		inventory.setItem(slot, stack);
		// Inventory menu numbering: hotbar is 36-44, main inventory 9-35.
		int menuSlot = slot < HOTBAR ? 36 + slot : slot;
		minecraft.gameMode.handleCreativeModeItemAdd(stack, menuSlot);
	}
}
