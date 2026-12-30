package gtnhqol.visualkeyboard;

import java.util.ArrayList;
import java.util.List;

/**
 * The keyboard's panel: which keys each page has and where everything sits, in GUI pixels, computed as in
 * GuiVisualKeyboard.java:157-483 (tag 2.2.7).
 */
final class Panel {

    enum Page {
        MAIN, NUMPAD, AUX
    }

    /** A rectangle of the panel. */
    record Rect(int left, int top, int width, int height) {

        boolean contains(double x, double y) {
            return x >= left && x < left + width && y >= top && y < top + height;
        }

        int right() {
            return left + width;
        }

        int bottom() {
            return top + height;
        }
    }

    /** A key: the saved name it binds, GTNH's label for it, and its width and height in units. */
    record KeyDef(String name, String label, double units, int rows) {
    }

    record PlacedKey(KeyDef def, Rect rect) {
    }

    final Rect bounds;
    final Rect[] pageButtons = new Rect[Page.values().length];
    final Rect[] modifierButtons = new Rect[Combo.values().length];
    final List<PlacedKey> keys = new ArrayList<>();

    Panel(int width, int height, Page page) {
        int maxWidth = Math.max(220, width - 24);
        int keyboardWidth = Math.min(560, maxWidth - 16);
        int panelWidth = Math.min(width - 8, keyboardWidth + 16);
        keyboardWidth = Math.max(180, panelWidth - 16);
        int gap = keyboardWidth < 360 ? 2 : 4;
        int keyHeight = Math.max(14, Math.min(24, (height - 116) / 7));
        KeyDef[][] rows = rows(page);
        int panelHeight = 57 + rows.length * keyHeight + (rows.length - 1) * gap + 24;
        int left = (width - panelWidth) / 2;
        int top = Math.max(18, (height - panelHeight) / 2);
        bounds = new Rect(left, top, panelWidth, panelHeight);

        int pageWidth = Math.max(42, Math.min(58, (panelWidth - 24) / 3));
        int pageLeft = bounds.right() - 8 - pageWidth * 3 - 8;
        for (int i = 0; i < pageButtons.length; i++) {
            pageButtons[i] = new Rect(pageLeft + (pageWidth + 4) * i, top + 6, pageWidth, 18);
        }

        int modifierLeft = left + 82;
        int modifierWidth = Math.max(22, (bounds.right() - modifierLeft - 8 - 12) / 4);
        for (int i = 0; i < modifierButtons.length; i++) {
            modifierButtons[i] = new Rect(modifierLeft + (modifierWidth + 4) * i, top + 33, modifierWidth, 18);
        }

        double unit = switch (page) {
            case MAIN -> (keyboardWidth - 14.0 * gap) / 15.0;
            case NUMPAD -> (keyboardWidth - 3.0 * gap) / 4.0;
            case AUX -> (keyboardWidth - 4.0 * gap) / 5.0;
        };
        for (int row = 0; row < rows.length; row++) {
            int x = left + 8;
            int y = top + 57 + row * (keyHeight + gap);
            for (KeyDef key : rows[row]) {
                int keyWidth = Math.max(10, (int) Math.round(unit * key.units + gap * (key.units - 1.0)));
                // a two-row key also covers the gap between the rows
                int tall = keyHeight * key.rows + gap * (key.rows - 1);
                keys.add(new PlacedKey(key, new Rect(x, y, keyWidth, tall)));
                x += keyWidth + gap;
            }
        }
    }

    private static KeyDef[][] rows(Page page) {
        return switch (page) {
            case MAIN -> MAIN;
            case NUMPAD -> NUMPAD;
            case AUX -> AUX;
        };
    }

    /** Whether the key shows the keyboard layout's own name for it (letters, digits and punctuation). */
    static boolean usesLayoutName(KeyDef key) {
        return key.label.length() == 1;
    }

    private static KeyDef key(String name, String label) {
        return key(name, label, 1);
    }

    private static KeyDef key(String name, String label, double units) {
        return new KeyDef("key.keyboard." + name, label, units, 1);
    }

    private static KeyDef tall(String name, String label) {
        return new KeyDef("key.keyboard." + name, label, 1, 2);
    }

    private static final KeyDef[][] MAIN = {
        {key("escape", "Esc"), key("f1", "F1"), key("f2", "F2"), key("f3", "F3"), key("f4", "F4"), key("f5", "F5"),
            key("f6", "F6"), key("f7", "F7"), key("f8", "F8"), key("f9", "F9"), key("f10", "F10"), key("f11", "F11"),
            key("f12", "F12")},
        {key("grave.accent", "`"), key("1", "1"), key("2", "2"), key("3", "3"), key("4", "4"), key("5", "5"),
            key("6", "6"), key("7", "7"), key("8", "8"), key("9", "9"), key("0", "0"), key("minus", "-"),
            key("equal", "="), key("backspace", "Back", 2)},
        {key("tab", "Tab", 1.5), key("q", "Q"), key("w", "W"), key("e", "E"), key("r", "R"), key("t", "T"),
            key("y", "Y"), key("u", "U"), key("i", "I"), key("o", "O"), key("p", "P"), key("left.bracket", "["),
            key("right.bracket", "]"), key("backslash", "\\", 1.5)},
        {key("caps.lock", "Caps", 1.75), key("a", "A"), key("s", "S"), key("d", "D"), key("f", "F"), key("g", "G"),
            key("h", "H"), key("j", "J"), key("k", "K"), key("l", "L"), key("semicolon", ";"),
            key("apostrophe", "'"), key("enter", "Enter", 2.25)},
        {key("left.shift", "Shift", 2.25), key("z", "Z"), key("x", "X"), key("c", "C"), key("v", "V"),
            key("b", "B"), key("n", "N"), key("m", "M"), key("comma", ","), key("period", "."), key("slash", "/"),
            key("right.shift", "Shift", 2.75)},
        {key("left.control", "Ctrl", 1.25), key("left.win", "Win", 1.25), key("left.alt", "Alt", 1.25),
            key("space", "Space", 7.5), key("right.alt", "Alt", 1.25), key("right.win", "Win", 1.25),
            key("right.control", "Ctrl", 1.25)},
    };

    private static final KeyDef[][] NUMPAD = {
        {key("num.lock", "Num"), key("keypad.divide", "KEYPAD /"), key("keypad.multiply", "KEYPAD *"),
            key("keypad.subtract", "KEYPAD -")},
        {key("keypad.7", "KEYPAD 7"), key("keypad.8", "KEYPAD 8"), key("keypad.9", "KEYPAD 9"),
            tall("keypad.add", "KEYPAD +")},
        {key("keypad.4", "KEYPAD 4"), key("keypad.5", "KEYPAD 5"), key("keypad.6", "KEYPAD 6")},
        {key("keypad.1", "KEYPAD 1"), key("keypad.2", "KEYPAD 2"), key("keypad.3", "KEYPAD 3"),
            tall("keypad.enter", "Enter")},
        {key("keypad.0", "KEYPAD 0", 2), key("keypad.decimal", "KEYPAD DECIMAL")},
    };

    private static final KeyDef[][] AUX = {
        {key("print.screen", "PrtSc"), key("scroll.lock", "ScrLk"), key("pause", "PAUSE"), key("insert", "Ins"),
            key("home", "Home")},
        {key("page.up", "PgUp"), key("delete", "Del"), key("end", "End"), key("page.down", "PgDn"),
            key("up", "Up")},
        {key("left", "Left"), key("down", "Down"), key("right", "Right"), key("f13", "F13"), key("f14", "F14")},
        {key("f15", "F15"), key("f16", "F16"), key("f17", "F17"), key("f18", "F18"), key("f19", "F19")},
    };
}
