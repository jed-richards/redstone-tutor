package dev.jedrichards.redstonetutor.content;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

/**
 * Turns build JSON into {@link BuildSpec}s. Errors say which field is wrong, because these files
 * are written by hand.
 */
public final class BuildParser {
	private BuildParser() {
	}

	public static BuildSpec parse(String id, JsonObject json) {
		String title = string(json, "title");
		String summary = json.has("summary") ? string(json, "summary") : "";
		int order = json.has("order") ? json.get("order").getAsInt() : 100;
		String tier = json.has("tier") ? string(json, "tier") : "overworld";

		List<StepSpec> steps = new ArrayList<>();
		JsonArray stepsJson = array(json, "steps");
		for (int i = 0; i < stepsJson.size(); i++) {
			steps.add(parseStep(stepsJson.get(i).getAsJsonObject(), "steps[" + i + "]"));
		}
		if (steps.isEmpty()) {
			throw new IllegalArgumentException("steps: a build needs at least one step");
		}

		List<CheckSpec> checks = new ArrayList<>();
		if (json.has("checks")) {
			JsonArray checksJson = array(json, "checks");
			for (int i = 0; i < checksJson.size(); i++) {
				checks.add(parseCheck(checksJson.get(i).getAsJsonObject(), "checks[" + i + "]"));
			}
		}

		return new BuildSpec(id, title, summary, order, tier, List.copyOf(steps), List.copyOf(checks));
	}

	private static StepSpec parseStep(JsonObject json, String where) {
		String text = string(json, "text", where);
		String concept = json.has("concept") ? string(json, "concept", where) : null;
		List<BlockSpec> blocks = new ArrayList<>();
		JsonArray blocksJson = array(json, "blocks", where);
		for (int i = 0; i < blocksJson.size(); i++) {
			blocks.add(parseBlock(blocksJson.get(i).getAsJsonObject(), where + ".blocks[" + i + "]"));
		}
		return new StepSpec(text, concept, List.copyOf(blocks));
	}

	private static BlockSpec parseBlock(JsonObject json, String where) {
		BlockPos pos = pos(json, where);
		String blockId = string(json, "block", where);
		Block block = BuiltInRegistries.BLOCK.getOptional(Identifier.parse(blockId))
				.orElseThrow(() -> new IllegalArgumentException(where + ".block: unknown block " + blockId));

		BlockState state = block.defaultBlockState();
		Set<String> matchProps = new LinkedHashSet<>();
		for (Map.Entry<String, String> entry : props(json, where).entrySet()) {
			state = withProperty(state, entry.getKey(), entry.getValue(), where);
		}
		if (json.has("match")) {
			for (JsonElement name : array(json, "match", where)) {
				if (block.getStateDefinition().getProperty(name.getAsString()) == null) {
					throw new IllegalArgumentException(where + ".match: " + blockId + " has no property " + name.getAsString());
				}
				matchProps.add(name.getAsString());
			}
		} else {
			// By default every listed property must match.
			matchProps.addAll(props(json, where).keySet());
		}
		List<BlockSpec.Accept> accept = new ArrayList<>();
		if (json.has("accept")) {
			for (JsonElement alternative : array(json, "accept", where)) {
				try {
					accept.add(BlockSpec.Accept.parse(alternative.getAsString()));
				} catch (Exception e) {
					throw new IllegalArgumentException(where + ".accept: bad entry " + alternative + " (use a block id, #tag or solid)");
				}
			}
		}
		String label = json.has("label") ? string(json, "label", where) : null;
		if (label == null && !accept.isEmpty()) {
			label = "any " + accept.get(0).describe();
		}
		return new BlockSpec(pos, state, Set.copyOf(matchProps), List.copyOf(accept), label);
	}

	private static CheckSpec parseCheck(JsonObject json, String where) {
		String text = string(json, "text", where);
		String hint = json.has("hint") ? string(json, "hint", where) : "";
		List<CheckSpec.Expect> triggers = json.has("trigger") ? parseExpects(array(json, "trigger", where), where + ".trigger") : List.of();
		List<CheckSpec.Expect> expect = parseExpects(array(json, "expect", where), where + ".expect");
		if (expect.isEmpty()) {
			throw new IllegalArgumentException(where + ".expect: a check needs at least one expectation");
		}
		int timeout = json.has("timeout_ticks") ? json.get("timeout_ticks").getAsInt() : 60;
		return new CheckSpec(text, hint, triggers, expect, timeout);
	}

	private static List<CheckSpec.Expect> parseExpects(JsonArray array, String where) {
		List<CheckSpec.Expect> expects = new ArrayList<>();
		for (int i = 0; i < array.size(); i++) {
			JsonObject e = array.get(i).getAsJsonObject();
			String at = where + "[" + i + "]";
			Block block = null;
			if (e.has("block")) {
				String blockId = string(e, "block", at);
				block = BuiltInRegistries.BLOCK.getOptional(Identifier.parse(blockId))
						.orElseThrow(() -> new IllegalArgumentException(at + ".block: unknown block " + blockId));
			}
			expects.add(new CheckSpec.Expect(pos(e, at), block, Map.copyOf(props(e, at))));
		}
		return List.copyOf(expects);
	}

	private static <T extends Comparable<T>> BlockState withProperty(BlockState state, String name, String value, String where) {
		@SuppressWarnings("unchecked")
		Property<T> property = (Property<T>) state.getBlock().getStateDefinition().getProperty(name);
		if (property == null) {
			throw new IllegalArgumentException(where + ".props: " + BuiltInRegistries.BLOCK.getKey(state.getBlock()) + " has no property " + name);
		}
		T parsed = property.getValue(value).orElseThrow(() ->
				new IllegalArgumentException(where + ".props." + name + ": bad value " + value + ", expected one of " + property.getPossibleValues()));
		return state.setValue(property, parsed);
	}

	private static BlockPos pos(JsonObject json, String where) {
		JsonArray a = array(json, "pos", where);
		if (a.size() != 3) {
			throw new IllegalArgumentException(where + ".pos: expected [x, y, z]");
		}
		return new BlockPos(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt());
	}

	private static Map<String, String> props(JsonObject json, String where) {
		Map<String, String> props = new LinkedHashMap<>();
		if (json.has("props")) {
			for (Map.Entry<String, JsonElement> e : json.getAsJsonObject("props").entrySet()) {
				props.put(e.getKey(), e.getValue().getAsString());
			}
		}
		return props;
	}

	private static String string(JsonObject json, String key) {
		return string(json, key, "");
	}

	private static String string(JsonObject json, String key, String where) {
		if (!json.has(key)) {
			throw new IllegalArgumentException(prefix(where) + key + ": missing");
		}
		return json.get(key).getAsString();
	}

	private static JsonArray array(JsonObject json, String key) {
		return array(json, key, "");
	}

	private static JsonArray array(JsonObject json, String key, String where) {
		if (!json.has(key) || !json.get(key).isJsonArray()) {
			throw new IllegalArgumentException(prefix(where) + key + ": expected a list");
		}
		return json.getAsJsonArray(key);
	}

	private static String prefix(String where) {
		return where.isEmpty() ? "" : where + ".";
	}
}
