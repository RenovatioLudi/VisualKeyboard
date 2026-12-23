package gtnhqol.visualkeyboard.fabric;

import gtnhqol.visualkeyboard.Combo;
import gtnhqol.visualkeyboard.VisualKeyboard;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * config/visualkeyboard-combos.txt, one "binding:MODIFIER" line per binding that has one. GTNH adds the modifier as a
 * third field of the options.txt line, which the modern game cannot read.
 */
public final class ComboFile {

    private ComboFile() {
    }

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve(VisualKeyboard.MODID + "-combos.txt");
    }

    public static void load(Options options) {
        Path path = path();
        if (!Files.exists(path)) return;
        Map<String, Combo> saved = new HashMap<>();
        try {
            for (String line : Files.readAllLines(path, StandardCharsets.UTF_8)) {
                int colon = line.lastIndexOf(':');
                if (colon < 0) continue;
                for (Combo combo : Combo.values()) {
                    if (combo.name().equals(line.substring(colon + 1))) saved.put(line.substring(0, colon), combo);
                }
            }
        } catch (IOException e) {
            VisualKeyboard.LOGGER.warn("Could not read {}", path, e);
            return;
        }
        for (KeyMapping mapping : options.keyMappings) {
            ((ComboKey) mapping).visualkeyboard$setCombo(saved.getOrDefault(mapping.getName(), Combo.NONE));
        }
    }

    public static void save(Options options) {
        List<String> lines = new ArrayList<>();
        for (KeyMapping mapping : options.keyMappings) {
            Combo combo = ((ComboKey) mapping).visualkeyboard$combo();
            if (combo != Combo.NONE) lines.add(mapping.getName() + ":" + combo.name());
        }
        Path path = path();
        try {
            if (lines.isEmpty()) {
                Files.deleteIfExists(path);
            } else {
                Files.createDirectories(path.getParent());
                Files.write(path, lines, StandardCharsets.UTF_8);
            }
        } catch (IOException e) {
            VisualKeyboard.LOGGER.warn("Could not save {}", path, e);
        }
    }
}
