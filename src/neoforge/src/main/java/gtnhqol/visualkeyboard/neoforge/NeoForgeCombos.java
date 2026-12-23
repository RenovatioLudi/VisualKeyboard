package gtnhqol.visualkeyboard.neoforge;

import com.mojang.blaze3d.platform.InputConstants;
import gtnhqol.visualkeyboard.Combo;
import gtnhqol.visualkeyboard.Combos;
import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.settings.KeyModifier;

/** NeoForge's own key modifiers. */
final class NeoForgeCombos implements Combos {

    @Override
    public Combo get(KeyMapping mapping) {
        // By name: newer versions add CONTROL_OR_COMMAND, which counts as Ctrl.
        return switch (mapping.getKeyModifier().name()) {
            case "CONTROL", "CONTROL_OR_COMMAND" -> Combo.CONTROL;
            case "SHIFT" -> Combo.SHIFT;
            case "ALT" -> Combo.ALT;
            default -> Combo.NONE;
        };
    }

    @Override
    public void set(KeyMapping mapping, Combo combo, InputConstants.Key key) {
        KeyModifier modifier = switch (combo) {
            case CONTROL -> KeyModifier.CONTROL;
            case SHIFT -> KeyModifier.SHIFT;
            case ALT -> KeyModifier.ALT;
            case NONE -> KeyModifier.NONE;
        };
        mapping.setKeyModifierAndCode(modifier, key);
        mapping.setKey(key);
    }
}
