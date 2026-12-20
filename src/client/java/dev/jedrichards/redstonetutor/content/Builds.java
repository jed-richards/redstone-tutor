package dev.jedrichards.redstonetutor.content;

import java.io.Reader;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;

import net.fabricmc.fabric.api.resource.v1.reloader.SimpleReloadListener;

/**
 * All builds from {@code assets/<namespace>/builds/*.json}. Reloads with resource packs (F3+T),
 * so a resource pack can add builds too. A broken file is logged and skipped.
 */
public final class Builds {
	private static final Logger LOGGER = LogUtils.getLogger();
	private static final FileToIdConverter FILES = FileToIdConverter.json("builds");
	private static Map<String, BuildSpec> builds = Map.of();

	private Builds() {
	}

	/** All builds in the order they're meant to be done ({@code "order"}, then id). */
	public static List<BuildSpec> all() {
		return builds.values().stream()
				.sorted(Comparator.comparingInt(BuildSpec::order).thenComparing(BuildSpec::id))
				.toList();
	}

	public static @Nullable BuildSpec get(String id) {
		return builds.get(id);
	}

	public static final class ReloadListener extends SimpleReloadListener<Map<String, BuildSpec>> {
		@Override
		protected Map<String, BuildSpec> prepare(SharedState state) {
			Map<String, BuildSpec> loaded = new TreeMap<>();
			for (Map.Entry<Identifier, Resource> entry : FILES.listMatchingResources(state.resourceManager()).entrySet()) {
				Identifier id = FILES.fileToId(entry.getKey());
				String key = id.getNamespace().equals("redstonetutor") ? id.getPath() : id.toString();
				try (Reader reader = entry.getValue().openAsReader()) {
					loaded.put(key, BuildParser.parse(key, JsonParser.parseReader(reader).getAsJsonObject()));
				} catch (Exception e) {
					LOGGER.error("Redstone Tutor: skipping build {}: {}", entry.getKey(), e.getMessage());
				}
			}
			return loaded;
		}

		@Override
		protected void apply(Map<String, BuildSpec> prepared, SharedState state) {
			builds = java.util.Collections.unmodifiableMap(prepared);
			LOGGER.info("Redstone Tutor: loaded {} builds", builds.size());
		}
	}
}
