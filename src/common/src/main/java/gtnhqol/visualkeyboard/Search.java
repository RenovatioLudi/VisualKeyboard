package gtnhqol.visualkeyboard;

import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.AbstractWidget;
//#if >1.21.1
import net.minecraft.client.gui.components.FocusableTextWidget;
//#endif
import net.minecraft.network.chat.Component;

import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/**
 * GTNH's search extras on Controlling's list: plain text matches a binding's name, category and key at once
 * (SearchType.java), the "Key" and "Category" boxes narrow it, and the matched text is drawn on yellow
 * (GuiNewKeyBindingList.java:122-139, 337-354). Controlling is reached by name, as in {@link ControlsScreens}.
 */
public final class Search {

    enum Type {
        ALL,
        CATEGORY,
        KEY
    }

    private static final int HIGHLIGHT = 0xFFDFD407;
    private static final int DARK = 0xFF404040;
    /** Searchables' own queries, which keep Controlling's meaning. */
    private static final Pattern PREFIXED = Pattern.compile("(?i)(^|\\s)(name|category|key):");

    /** The space GTNH leaves between a binding's name and its change button (GuiNewKeyBindingList.java:217, 348). */
    private static final int NAME_GAP = 10;
    private static final String ELLIPSIS = "...";

    /** A binding name drawn shortened this frame: where the mouse shows all of it. */
    private record ShortName(int x, int y, int width, String full, String drawn) {
    }

    private static final List<ShortName> shortNames = new ArrayList<>();
    /** The name of the row being drawn, as drawn. */
    private static String drawnName;

    /** The last heading highlighted in this frame, until the row under it has been drawn. */
    private static String heading;
    private static int headingX, headingY;

    private Search() {
    }

    static void newFrame() {
        heading = null;
        shortNames.clear();
    }

    /**
     * A binding's name as its row draws it at (x, y): cut with "..." when it would come closer than GTNH's 10 px to the
     * change button (GuiNewKeyBindingList.java:346-376).
     */
    public static Component name(Object entry, Component name, int x, int y) {
        drawnName = name.getString();
        if (Keyboard.current() == null
                || !(ControlsScreens.field(entry, "btnChangeKeyBinding") instanceof AbstractWidget button)) {
            return name;
        }
        int width = button.getX() - NAME_GAP - x;
        // a new screen's buttons have no place yet on 1.20.1, which draws the name before them
        if (button.getX() <= x || width <= 0 || Gfx.font().width(name) <= width) return name;
        int ellipsis = Gfx.font().width(ELLIPSIS);
        String full = drawnName;
        drawnName = width <= ellipsis ? Gfx.font().plainSubstrByWidth(full, width)
                : Gfx.font().plainSubstrByWidth(full, width - ellipsis) + ELLIPSIS;
        shortNames.add(new ShortName(x, y, width, full, drawnName));
        return Component.literal(drawnName);
    }

    static String shortenedNameAt(double x, double y) {
        for (ShortName name : shortNames) {
            if (x >= name.x && x <= name.x + name.width && y >= name.y && y < name.y + 9) return name.full;
        }
        return null;
    }

    private static boolean plain(String query) {
        return !PREFIXED.matcher(query).find();
    }

    private static int find(String text, String query) {
        return text.toLowerCase(Locale.ROOT).indexOf(query.toLowerCase(Locale.ROOT));
    }

    /** Stands in for the call to Searchables in Controlling's {@code filterKeys}. */
    public static List<?> filter(Object screen, Object searchable, List<?> entries, String query,
            Predicate<Object> shown) {
        Keyboard keyboard = Keyboard.of(screen);
        boolean bindings = entries.stream().anyMatch(ControlsScreens::isKeyEntry);
        if (keyboard == null || !bindings || !plain(query)) return controllings(searchable, entries, query, shown);
        List<Object> found = new ArrayList<>();
        for (Object entry : entries) {
            if (ControlsScreens.isKeyEntry(entry) && shown.test(entry) && matches(entry, query, keyboard.searchType)) {
                found.add(entry);
            }
        }
        return found;
    }

    /**
     * Modern Controlling leaves the category headings out of search results. GTNH keeps them
     * (GuiNewControls.java:211-222), so they go back in above each run of one category.
     */
    public static void addHeadings(Object screen, String query) {
        if (Keyboard.of(screen) == null || query.isEmpty() || !plain(query)) return;
        if (!(ControlsScreens.call(screen, "getCustomList") instanceof AbstractSelectionList<?> list)
                || !(ControlsScreens.call(list, "getAllEntries") instanceof List<?> all)) {
            return;
        }
        Map<Object, Object> headings = new IdentityHashMap<>();
        Object heading = null;
        for (Object entry : all) {
            if (ControlsScreens.isHeading(entry)) heading = entry;
            else if (heading != null && ControlsScreens.isKeyEntry(entry)) headings.put(entry, heading);
        }
        List<Object> rows = new ArrayList<>();
        Object last = null;
        for (Object entry : list.children()) {
            if (ControlsScreens.isHeading(entry)) return; // already there
            Object above = headings.get(entry);
            if (above != null && above != last) {
                rows.add(above);
                last = above;
            }
            rows.add(entry);
        }
        if (rows.size() > list.children().size()) ControlsScreens.show(list, rows);
    }

    private static List<?> controllings(Object searchable, List<?> entries, String query, Predicate<Object> shown) {
        try {
            return (List<?>) searchable.getClass()
                    .getMethod("filterEntries", List.class, String.class, Predicate.class)
                    .invoke(searchable, entries, query, shown);
        } catch (InvocationTargetException e) {
            if (e.getCause() instanceof RuntimeException cause) throw cause;
            throw new IllegalStateException(e);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static boolean matches(Object entry, String query, Type type) {
        boolean category = find(ControlsScreens.categoryName(entry), query) >= 0;
        boolean key = ControlsScreens.field(entry, "key") instanceof KeyMapping mapping
                && find(mapping.getTranslatedKeyMessage().getString(), query) >= 0;
        return switch (type) {
            case ALL -> category || key || find(ControlsScreens.bindingName(entry), query) >= 0;
            case CATEGORY -> category;
            case KEY -> key;
        };
    }

    /** A change button whose text matches the query in the key's name, and where in that text. */
    private record KeyMatch(AbstractWidget button, KeyMapping key, Component message, int from, int length) {
        boolean tooLong() { // the button scrolls text wider than this
            return Gfx.font().width(message) > button.getWidth() - 4;
        }
    }

    /** The button left without its text while its row draws, and that text. */
    private static AbstractWidget longButton;
    private static Component longName;

    private static KeyMatch keyMatch(Object entry) {
        Keyboard keyboard = Keyboard.current();
        if (keyboard == null || keyboard.searchType == Type.CATEGORY) return null;
        String query = ControlsScreens.query(keyboard.screen);
        if (query.isEmpty() || !plain(query)) return null;
        if (!(ControlsScreens.field(entry, "key") instanceof KeyMapping key
                && ControlsScreens.field(entry, "btnChangeKeyBinding") instanceof AbstractWidget button)) {
            return null;
        }
        Component message = button.getMessage();
        String keyName = key.getTranslatedKeyMessage().getString();
        int keyAt = message.getString().indexOf(keyName);
        int match = find(keyName, query);
        return keyAt < 0 || match < 0 ? null : new KeyMatch(button, key, message, keyAt + match, query.length());
    }

    /**
     * Before a binding's row is drawn: GTNH draws the whole key name however long it is
     * (GuiNewKeyBindingList.java:318-337), and a highlight cannot follow text that scrolls, so a matching name that
     * is too long for its button is left off here and written by {@link #markRow}.
     */
    public static void beforeRow(Object entry) {
        KeyMatch match = keyMatch(entry);
        if (match != null && match.tooLong()) {
            longButton = match.button;
            longName = match.message;
            match.button.setMessage(Component.empty());
        }
    }

    /** After a binding's row has been drawn: its name at the given place, and the key on its change button. */
    public static void markRow(Gfx gfx, Object entry, int nameX, int nameY) {
        if (longButton != null) longButton.setMessage(longName);
        longButton = null;
        Keyboard keyboard = Keyboard.current();
        if (keyboard == null) return;
        String query = ControlsScreens.query(keyboard.screen);
        if (query.isEmpty() || !plain(query)) return;
        // on 26.x the row's buttons reach 1 px into the heading above, over the foot of its highlight
        if (heading != null) mark(gfx, heading, query, headingX, headingY, false);
        heading = null;
        if (keyboard.searchType == Type.ALL && drawnName != null) mark(gfx, drawnName, query, nameX, nameY, false);
        KeyMatch match = keyMatch(entry);
        if (match == null) return;
        AbstractWidget button = match.button;
        int x = button.getX() + button.getWidth() / 2 - Gfx.font().width(match.message) / 2;
        int y = button.getY() + (button.getHeight() - 9) / 2 + 1;
        if (match.tooLong()) gfx.text(match.message, x, y, 0xFFFFFFFF);
        mark(gfx, match.message.getString(), match.from, match.length, x, y, keyboard.screen.selectedKey == match.key);
    }

    //#if <=1.21.1
    /** After a category heading of the given row has been drawn. */
    public static void markHeading(Gfx gfx, Object entry, int top, int height) {
        Keyboard keyboard = Keyboard.current();
        if (keyboard != null && ControlsScreens.field(entry, "name") instanceof Component name) {
            markCategory(gfx, name.getString(), keyboard.screen.width / 2 - Gfx.font().width(name) / 2, top + height - 10);
        }
    }
    //#else
    /** After a category heading has been drawn. */
    public static void markHeading(Gfx gfx, Object entry) {
        if (ControlsScreens.field(entry, "categoryName") instanceof FocusableTextWidget widget) {
            markCategory(gfx, widget.getMessage().getString(), widget.getX() + widget.getPadding(),
                    widget.getY() + widget.getPadding());
        }
    }
    //#endif

    private static void markCategory(Gfx gfx, String text, int x, int y) {
        Keyboard keyboard = Keyboard.current();
        if (keyboard == null || keyboard.searchType == Type.KEY) return;
        String query = ControlsScreens.query(keyboard.screen);
        if (query.isEmpty() || !plain(query)) return;
        mark(gfx, text, query, x, y, false);
        heading = text;
        headingX = x;
        headingY = y;
    }

    private static void mark(Gfx gfx, String text, String query, int x, int y, boolean underline) {
        int from = find(text, query);
        if (from >= 0) mark(gfx, text, from, query.length(), x, y, underline);
    }

    private static void mark(Gfx gfx, String text, int from, int length, int x, int y, boolean underline) {
        if (from + length > text.length()) return;
        String match = text.substring(from, from + length);
        int left = x + Gfx.font().width(text.substring(0, from));
        gfx.raise();
        gfx.fill(left, y, left + Gfx.font().width(match), y + 9, HIGHLIGHT);
        Component part = underline
                ? Component.literal(match).withStyle(ChatFormatting.UNDERLINE)
                : Component.literal(match);
        gfx.flat(part, left, y, DARK);
        gfx.endAbove();
    }
}
