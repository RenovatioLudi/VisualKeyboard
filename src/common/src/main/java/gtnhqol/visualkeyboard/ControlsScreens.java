package gtnhqol.visualkeyboard;

import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
//#if <=1.20.1
import net.minecraft.client.gui.screens.controls.KeyBindsScreen;
//#elif <=1.21.1
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
//#else
import net.minecraft.client.gui.screens.options.controls.KeyBindsList;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
//#endif
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

/**
 * Controlling's controls screen and list. The mod's classes are reached by name; the names used here are its own fields
 * and methods, which no loader renames.
 */
public final class ControlsScreens {

    private static final String CONTROLLING = "com.blamejared.controlling.";
    private static final String KEY_ENTRY = CONTROLLING + "client.NewKeyBindsList$KeyEntry";
    private static final String HEADING = CONTROLLING + "client.NewKeyBindsList$CategoryEntry";

    private ControlsScreens() {
    }

    public static boolean isControlling(Object screenOrList) {
        return screenOrList.getClass().getName().startsWith(CONTROLLING);
    }

    static boolean isKeyEntry(Object entry) {
        return entry.getClass().getName().equals(KEY_ENTRY);
    }

    static boolean isHeading(Object entry) {
        return entry.getClass().getName().equals(HEADING);
    }

    /** What one of Controlling's own methods without arguments returns, or null. */
    static Object call(Object target, String name) {
        for (Class<?> c = target.getClass(); c != null; c = c.getSuperclass()) {
            try {
                Method method = c.getDeclaredMethod(name);
                method.setAccessible(true);
                return method.invoke(target);
            } catch (NoSuchMethodException ignored) {
                // look in the superclass
            } catch (ReflectiveOperationException | RuntimeException e) {
                VisualKeyboard.LOGGER.warn("Could not call Controlling's {}", name, e);
                return null;
            }
        }
        return null;
    }

    /** Puts other entries in Controlling's list, in place of the ones it shows. */
    static void show(AbstractSelectionList<?> list, List<?> entries) {
        //#if <=1.21.1
        @SuppressWarnings("unchecked")
        List<Object> children = (List<Object>) list.children();
        children.clear();
        children.addAll(entries);
        //#else
        // the list places each row as it is added, through Controlling's own two methods
        try {
            list.getClass().getMethod("clearEntries").invoke(list);
            Method add = list.getClass().getMethod("addEntryInternal", KeyBindsList.Entry.class);
            for (Object entry : entries) add.invoke(list, entry);
        } catch (ReflectiveOperationException e) {
            VisualKeyboard.LOGGER.warn("Could not add the category headings to Controlling's list", e);
        }
        //#endif
    }

    /** The key row of a list entry, or null for a category heading and anything else. */
    static Row row(Keyboard keyboard, Object entry) {
        if (isKeyEntry(entry)
                && field(entry, "key") instanceof KeyMapping key
                && field(entry, "btnChangeKeyBinding") instanceof AbstractWidget change
                && field(entry, "btnResetKeyBinding") instanceof AbstractWidget reset) {
            return new Row(keyboard, key, change, reset);
        }
        return null;
    }

    /** The name a key row shows. Controlling calls the field keyDesc up to 1.21.1 and name after. */
    static String bindingName(Object entry) {
        Object name = field(entry, "keyDesc");
        if (name == null) name = field(entry, "name");
        return name instanceof Component text ? text.getString() : "";
    }

    /** Where a key row's name starts: on 1.20.1 Controlling right-aligns the names before the buttons. */
    public static int nameLeft(Object entry, int rowLeft) {
        //#if <=1.20.1
        Object list = field(entry, "this$0");
        Object widest = list == null ? null : field(list, "maxListLabelWidth");
        return widest instanceof Integer width ? Math.max(0, rowLeft + 90 - width) : rowLeft;
        //#else
        return rowLeft;
        //#endif
    }

    static String categoryName(Object entry) {
        return field(entry, "categoryName") instanceof Component text ? text.getString() : "";
    }

    /** The search box, or null. */
    static EditBox searchBox(KeyBindsScreen screen) {
        return field(screen, "search") instanceof EditBox box ? box : null;
    }

    static String query(KeyBindsScreen screen) {
        EditBox box = searchBox(screen);
        return box == null ? "" : box.getValue();
    }

    /** Controlling's "Show Unbound" button, which the Key Map button sits above, or null. */
    static AbstractWidget anchor(KeyBindsScreen screen) {
        return field(screen, "buttonNone") instanceof AbstractWidget button ? button : null;
    }

    /** Has Controlling run its search again, which also scrolls the list to the top, as GTNH's does. */
    static boolean refilter(KeyBindsScreen screen) {
        try {
            screen.getClass().getMethod("filterKeys").invoke(screen);
            return true;
        } catch (ReflectiveOperationException | RuntimeException e) {
            VisualKeyboard.LOGGER.warn("Could not run Controlling's search", e);
            return false;
        }
    }

    /**
     * Clears Controlling's search, filters and free-key view, as GTNH does when the binding it has to show is hidden
     * (GuiNewControls.java:619-633).
     */
    static boolean clearFilters(KeyBindsScreen screen) {
        if (Boolean.TRUE.equals(field(screen, "showFree")) && field(screen, "PRESS_FREE") instanceof Button.OnPress toggle) {
            toggle.onPress(null);
        }
        Field mode = declared(screen.getClass(), "displayMode");
        if (mode != null) {
            for (Object value : mode.getType().getEnumConstants()) {
                if (((Enum<?>) value).name().equals("ALL")) {
                    try {
                        mode.set(screen, value);
                    } catch (IllegalAccessException e) {
                        return false;
                    }
                }
            }
        }
        if (field(screen, "buttonNone") instanceof AbstractWidget none) {
            none.setMessage(Component.translatable("options.showNone"));
        }
        if (field(screen, "buttonConflicting") instanceof AbstractWidget conflicting) {
            conflicting.setMessage(Component.translatable("options.showConflicts"));
        }
        EditBox box = searchBox(screen);
        if (box != null) box.setValue("");
        return refilter(screen);
    }

    private static Field declared(Class<?> type, String name) {
        for (Class<?> c = type; c != null; c = c.getSuperclass()) {
            try {
                Field field = c.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            } catch (NoSuchFieldException ignored) {
                // look in the superclass
            }
        }
        return null;
    }

    static Object field(Object target, String name) {
        Field field = declared(target.getClass(), name);
        if (field == null) return null;
        try {
            return field.get(target);
        } catch (IllegalAccessException e) {
            return null;
        }
    }
}
