package org.broulf.healthguage.client;

import com.electronwill.nightconfig.core.Config;
import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import com.electronwill.nightconfig.core.file.FileWatcher;
import com.electronwill.nightconfig.toml.TomlFormat;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public record HealthGaugeConfig(int renderDistance, int maxDisplays, List<String> mobs, List<String> mods) {
    private static final Logger LOGGER = LoggerFactory.getLogger("bit_health_gauges");
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("bit_health_gauges-client.toml");
    private static final Pattern MOB_ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");
    private static final Pattern NAMESPACE = Pattern.compile("[a-z0-9_.-]+");
    private static final HealthGaugeConfig DEFAULTS = new HealthGaugeConfig(32, 32,
            List.of("minecraft:ender_dragon"), List.of());
    private static volatile HealthGaugeConfig current = DEFAULTS;

    public static HealthGaugeConfig current() {
        return current;
    }

    public boolean isMobBlacklisted(String mobId) {
        return mobs.contains(mobId) || mods.contains(mobId.substring(0, mobId.indexOf(':')));
    }

    public static void initialize() {
        try {
            Files.createDirectories(PATH.getParent());
            reload();
            FileWatcher.defaultInstance().addWatch(PATH, HealthGaugeConfig::reload);
        } catch (Exception exception) {
            LOGGER.warn("Could not initialize {}", PATH, exception);
        }
    }

    private static void reload() {
        try (CommentedFileConfig config = CommentedFileConfig.builder(PATH, TomlFormat.instance()).sync().build()) {
            config.load();
            // Repair malformed sections before writing the individual settings.
            if (!(config.get("rendering") instanceof Config)) {
                config.remove("rendering");
            }
            if (!(config.get("blacklist") instanceof Config)) {
                config.remove("blacklist");
            }
            int distance = integer(config.get("rendering.renderDistance"), DEFAULTS.renderDistance, 1);
            int displays = integer(config.get("rendering.maxDisplays"), DEFAULTS.maxDisplays, 0);
            List<String> mobs = ids(config.get("blacklist.mobs"), DEFAULTS.mobs, MOB_ID.asMatchPredicate());
            List<String> mods = ids(config.get("blacklist.mods"), DEFAULTS.mods, NAMESPACE.asMatchPredicate());
            current = new HealthGaugeConfig(distance, displays, mobs, mods);

            boolean changed = correct(config, "rendering.renderDistance", distance,
                    "Maximum distance in blocks from the camera to a health gauge's entity.");
            changed |= correct(config, "rendering.maxDisplays", displays,
                    "Maximum health gauges drawn at once. Closer entities have priority.\nSet to 0 to hide all gauges.");
            changed |= correct(config, "blacklist.mobs", mobs,
                    "Hide gauges for these mob IDs, including IDs from mods. Use the namespace:mob format.");
            changed |= correct(config, "blacklist.mods", mods,
                    "Hide gauges for all mobs from these namespaces, such as examplemod or minecraft.");
            if (changed) {
                config.save();
            }
        } catch (RuntimeException exception) {
            LOGGER.warn("Could not read {}", PATH, exception);
        }
    }

    private static boolean correct(CommentedFileConfig config, String key, Object value, String comment) {
        if (value.equals(config.get(key)) && config.getComment(key) != null) {
            return false;
        }
        config.set(key, value);
        config.setComment(key, comment);
        return true;
    }

    private static int integer(Object value, int fallback, int minimum) {
        if (value instanceof Number number && !Double.isNaN(number.doubleValue())) {
            return (int) Math.clamp(number.doubleValue(), minimum, Integer.MAX_VALUE);
        }
        return fallback;
    }

    private static List<String> ids(Object value, List<String> fallback, Predicate<String> valid) {
        if (!(value instanceof List<?> entries)) {
            return fallback;
        }
        List<String> filtered = entries.stream()
                .filter(String.class::isInstance)
                .map(String.class::cast)
                .filter(valid)
                .toList();
        return filtered.isEmpty() && !entries.isEmpty() ? fallback : filtered;
    }
}
