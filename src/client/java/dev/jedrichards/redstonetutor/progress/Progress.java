package dev.jedrichards.redstonetutor.progress;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

import net.fabricmc.loader.api.FabricLoader;

/**
 * What you've learned and built, saved to {@code config/redstonetutor/progress.json} so the
 * handbook remembers concepts across worlds and restarts.
 */
public final class Progress {
	private static final Logger LOGGER = LogUtils.getLogger();
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static Data data;

	private Progress() {
	}

	private static final class Data {
		Set<String> seenConcepts = new TreeSet<>();
		Set<String> finishedBuilds = new TreeSet<>();
	}

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("redstonetutor").resolve("progress.json");
	}

	private static Data data() {
		if (data == null) {
			data = new Data();
			Path file = file();
			if (Files.exists(file)) {
				try (Reader reader = Files.newBufferedReader(file)) {
					Data loaded = GSON.fromJson(reader, Data.class);
					if (loaded != null) {
						if (loaded.seenConcepts != null) {
							data.seenConcepts.addAll(loaded.seenConcepts);
						}
						if (loaded.finishedBuilds != null) {
							data.finishedBuilds.addAll(loaded.finishedBuilds);
						}
					}
				} catch (Exception e) {
					LOGGER.warn("Redstone Tutor: couldn't read {}, starting fresh: {}", file, e.getMessage());
				}
			}
		}
		return data;
	}

	public static boolean hasSeen(String concept) {
		return data().seenConcepts.contains(concept);
	}

	/** Marks a concept seen; returns true if it was new. */
	public static boolean markSeen(String concept) {
		boolean added = data().seenConcepts.add(concept);
		if (added) {
			save();
		}
		return added;
	}

	public static boolean isFinished(String build) {
		return data().finishedBuilds.contains(build);
	}

	public static void markFinished(String build) {
		if (data().finishedBuilds.add(build)) {
			save();
		}
	}

	/** Forgets everything (used by tests and {@code /redstonetutor reset}). */
	public static void reset() {
		data = new Data();
		save();
	}

	private static void save() {
		Path file = file();
		try {
			Files.createDirectories(file.getParent());
			try (Writer writer = Files.newBufferedWriter(file)) {
				GSON.toJson(data(), writer);
			}
		} catch (IOException e) {
			LOGGER.warn("Redstone Tutor: couldn't save {}: {}", file, e.getMessage());
		}
	}
}
