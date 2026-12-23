package gtnhqol.visualkeyboard.forge;

import com.mojang.blaze3d.platform.InputConstants;
import gtnhqol.visualkeyboard.Combo;
import gtnhqol.visualkeyboard.Combos;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.settings.KeyModifier;

/** Forge's own key modifiers. */
final class ForgeCombos implements Combos {

    @Override
    public Combo get(KeyMapping mapping) {
        return switch (mapping.getKeyModifier()) {
            case CONTROL -> Combo.CONTROL;
            case SHIFT -> Combo.SHIFT;
            case ALT -> Combo.ALT;
            case NONE -> Combo.NONE;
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
