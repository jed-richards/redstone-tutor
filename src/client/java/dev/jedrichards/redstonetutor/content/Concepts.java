package dev.jedrichards.redstonetutor.content;

import java.io.Reader;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;

import net.fabricmc.fabric.api.resource.v1.reloader.SimpleReloadListener;

/** All handbook concepts from {@code assets/<namespace>/concepts/*.json}. */
public final class Concepts {
	private static final Logger LOGGER = LogUtils.getLogger();
	private static final FileToIdConverter FILES = FileToIdConverter.json("concepts");
	private static Map<String, ConceptSpec> concepts = Map.of();

	private Concepts() {
	}

	public static List<ConceptSpec> all() {
		return concepts.values().stream()
				.sorted(Comparator.comparingInt(ConceptSpec::order).thenComparing(ConceptSpec::id))
				.toList();
	}

	public static @Nullable ConceptSpec get(String id) {
		return concepts.get(id);
	}

	static ConceptSpec parse(String id, JsonObject json) {
		for (String key : List.of("title", "card", "body")) {
			if (!json.has(key)) {
				throw new IllegalArgumentException(key + ": missing");
			}
		}
		return new ConceptSpec(id,
				json.get("title").getAsString(),
				json.has("order") ? json.get("order").getAsInt() : 100,
				json.get("card").getAsString(),
				json.get("body").getAsString(),
				json.has("expand") ? json.get("expand").getAsString() : "");
	}

	public static final class ReloadListener extends SimpleReloadListener<Map<String, ConceptSpec>> {
		@Override
		protected Map<String, ConceptSpec> prepare(SharedState state) {
			Map<String, ConceptSpec> loaded = new TreeMap<>();
			for (Map.Entry<Identifier, Resource> entry : FILES.listMatchingResources(state.resourceManager()).entrySet()) {
				Identifier id = FILES.fileToId(entry.getKey());
				String key = id.getNamespace().equals("redstonetutor") ? id.getPath() : id.toString();
				try (Reader reader = entry.getValue().openAsReader()) {
					loaded.put(key, parse(key, JsonParser.parseReader(reader).getAsJsonObject()));
				} catch (Exception e) {
					LOGGER.error("Redstone Tutor: skipping concept {}: {}", entry.getKey(), e.getMessage());
				}
			}
			return loaded;
		}

		@Override
		protected void apply(Map<String, ConceptSpec> prepared, SharedState state) {
			concepts = prepared;
			LOGGER.info("Redstone Tutor: loaded {} concepts", concepts.size());
		}
	}
}
