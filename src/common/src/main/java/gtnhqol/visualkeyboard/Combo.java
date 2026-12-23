package gtnhqol.visualkeyboard;

/** The modifier a binding carries, with GTNH's names and order (KeyModifier.java). */
public enum Combo {

    NONE("None"),
    CONTROL("Ctrl", "key.keyboard.left.control", "key.keyboard.right.control"),
    SHIFT("Shift", "key.keyboard.left.shift", "key.keyboard.right.shift"),
    ALT("Alt", "key.keyboard.left.alt", "key.keyboard.right.alt");

    public final String label;
    private final String[] keys;

    Combo(String label, String... keys) {
        this.label = label;
        this.keys = keys;
    }

    /** Whether the key with this saved name is this modifier. */
    public boolean matches(String keyName) {
        for (String key : keys) {
            if (key.equals(keyName)) return true;
        }
        return false;
    }

    public boolean isDown() {
        for (String key : keys) {
            if (Keys.isDown(Keys.of(key))) return true;
        }
        return false;
    }

    /** The modifier this key is, or NONE. */
    public static Combo of(String keyName) {
        for (Combo combo : values()) {
            if (combo.matches(keyName)) return combo;
        }
        return NONE;
    }

    /** The modifier held right now. Ctrl wins over Shift, and Shift over Alt. */
    public static Combo held() {
        if (CONTROL.isDown()) return CONTROL;
        if (SHIFT.isDown()) return SHIFT;
        if (ALT.isDown()) return ALT;
        return NONE;
    }
}
