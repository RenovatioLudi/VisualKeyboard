package gtnhqol.visualkeyboard;

import com.mojang.blaze3d.platform.InputConstants;
import gtnhqol.visualkeyboard.mixin.KeyBindsScreenAccessor;
//#if <=1.20.1
import gtnhqol.visualkeyboard.mixin.SelectionListAccessor;
//#endif
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Renderable;
//#if <=1.20.1
import net.minecraft.client.gui.screens.controls.KeyBindsList;
import net.minecraft.client.gui.screens.controls.KeyBindsScreen;
//#else
import net.minecraft.client.gui.screens.options.controls.KeyBindsList;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
//#endif
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
//#if >=26.1.2
import net.minecraft.network.chat.contents.TranslatableContents;
//#endif
//#if <=1.21.1
import net.minecraft.Util;
//#else
import net.minecraft.util.Util;
//#endif

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * The keyboard of one Controlling screen: its state, what it draws and what clicks and keys do, and the two search boxes
 * to tick. The behaviour follows GuiVisualKeyboard.java and GuiNewControls.java of GTNH's Controlling 2.2.7. A selected
 * binding is the screen's own {@code selectedKey}.
 */
public final class Keyboard {

    private static final int PANEL = 0xEE101010;
    private static final int BORDER = 0xFF777777;
    private static final int NORMAL = 0xFF555555;
    private static final int HOVER = 0xFF888888;
    private static final int BOUND = 0xFF236B23;
    private static final int CONFLICT = 0xFF8A2525;
    private static final int SELECTED = 0xFFD4A928;
    private static final int DISABLED = 0xFF303030;
    private static final int TEXT = 0xFFFFFFFF;
    /** The check boxes' tick and labels (Forge 1.7.10's GuiCheckBox). */
    private static final int CHECK_TEXT = 0xFFE0E0E0;
    private static final int MUTED = 0xFFA0A0A0;

    /** The height the list gives up for the Key Map button's row. */
    private static final int KEY_MAP_ROW = 24;

    /** Set while an open keyboard's screen draws, so that the list queues no tooltips. */
    public static boolean hideTooltips;

    final KeyBindsScreen screen;
    /** What plain search text is matched against; GTNH's "Key" and "Category" boxes change it. */
    Search.Type searchType = Search.Type.ALL;
    //#if <=26.3
    private final Renderable options = (graphics, mouseX, mouseY, partialTick) -> drawOptions(new Gfx(graphics));
    //#else
    private final Renderable options = graphics -> drawOptions(new Gfx(graphics));
    //#endif
    private boolean open;
    private Panel.Page page = Panel.Page.MAIN;
    /** The modifier button that was clicked. A held Ctrl, Shift or Alt shows instead of it. */
    private Combo clicked = Combo.NONE;
    /** A Ctrl, Shift or Alt key pressed while a binding was selected, until it is released. */
    private String modifierKey;
    /** A binding waiting for its new key and modifier to be released. */
    private KeyMapping pending;
    private Combo pendingCombo;
    private InputConstants.Key pendingKey;
    private final Set<Integer> mouseDown = new HashSet<>();
    private final Set<InputConstants.Key> takenKeys = new HashSet<>();
    /** Escape was pressed on this screen and has not been released. */
    private boolean escapeDown;
    private final List<Row> rows = new ArrayList<>();
    private final Button keyMapButton = Button.builder(Component.translatable("visualkeyboard.keymap"), b -> toggle())
            .bounds(0, 0, 75, 20).build();
    /** Drawn once on every row; clicks are handled here, so it is never added to the screen. */
    private final Button rowButton = Button.builder(Component.empty(), b -> {
    }).bounds(0, 0, Row.BUTTON_WIDTH, Row.BUTTON_HEIGHT).build();
    private long frame;

    public Keyboard(KeyBindsScreen screen) {
        this.screen = screen;
    }

    static Keyboard of(Object screen) {
        return screen instanceof KeyboardHolder holder ? holder.visualkeyboard$keyboard() : null;
    }

    /** The keyboard of the screen that is open, or null. */
    public static Keyboard current() {
        //#if <=26.1.2
        return of(Minecraft.getInstance().screen);
        //#else
        return of(Minecraft.getInstance().gui.screen());
        //#endif
    }

    private static Combos combos() {
        return VisualKeyboard.combos;
    }

    // ---- events from the loader; true means the screen must not see the event ----

    public static boolean mousePressed(Screen screen, double x, double y, int button) {
        Keyboard keyboard = of(screen);
        return keyboard != null && keyboard.press(x, y, button);
    }

    public static void mouseReleased(Screen screen, int button) {
        Keyboard keyboard = of(screen);
        if (keyboard != null) keyboard.mouseDown.remove(button);
    }

    public static boolean keyPressed(Screen screen, InputConstants.Key key) {
        Keyboard keyboard = of(screen);
        return keyboard != null && keyboard.pressKey(key);
    }

    public static boolean keyReleased(Screen screen, InputConstants.Key key) {
        Keyboard keyboard = of(screen);
        return keyboard != null && keyboard.releaseKey(key);
    }

    private boolean press(double x, double y, int button) {
        mouseDown.add(button);
        KeyMapping selected = screen.selectedKey;
        if (open) {
            Panel panel = panel();
            if (panel.bounds.contains(x, y)) {
                screen.setFocused(null);
                if (button == InputConstants.MOUSE_BUTTON_LEFT) clickPanel(panel, x, y);
                return true;
            }
        }
        // a right click in the search box empties it (GuiNewControls.java:362-365)
        if (button == InputConstants.MOUSE_BUTTON_RIGHT) {
            EditBox search = ControlsScreens.searchBox(screen);
            if (search != null && search.isMouseOver(x, y)) {
                search.setValue("");
                screen.setFocused(search);
                if (selected == null) return true;
            }
        }
        if (selected != null) {
            // With the keyboard closed, NeoForge, Forge and the game bind the mouse button themselves.
            if (!open && !combos().capturesWhenClosed()) return false;
            schedule(selected, modifierForBinding(), InputConstants.Type.MOUSE.getOrCreate(button));
            modifierKey = null;
            screen.setFocused(null);
            return true;
        }
        if (button != InputConstants.MOUSE_BUTTON_LEFT) return false;
        if (keyMapButton.isMouseOver(x, y)) {
            click(keyMapButton);
            toggle();
            screen.setFocused(null);
            return true;
        }
        Search.Type option = optionAt(x, y);
        if (option != null) {
            click(keyMapButton);
            searchType = searchType == option ? Search.Type.ALL : option;
            screen.setFocused(null);
            ControlsScreens.refilter(screen);
            return true;
        }
        for (Row row : rows) {
            if (onScreen(row, y) && x >= row.buttonLeft() && x < row.buttonLeft() + Row.BUTTON_WIDTH
                    && y >= row.reset.getY() && y < row.reset.getY() + Row.BUTTON_HEIGHT) {
                click(rowButton);
                select(row.key);
                return true;
            }
            // picking a binding on the list closes the keyboard (GuiNewControls.java:479-485)
            if (open && onScreen(row, y) && row.change.isMouseOver(x, y)) {
                open = false;
                clicked = Combo.NONE;
            }
        }
        return false;
    }

    private boolean onScreen(Row row, double y) {
        return row.drawnFrame == frame && y >= listTop() && y < listBottom();
    }

    private static void click(Button button) {
        button.playDownSound(Minecraft.getInstance().getSoundManager());
    }

    private boolean pressKey(InputConstants.Key key) {
        KeyMapping selected = screen.selectedKey;
        String name = key.getName();
        // 1.7.10's controls screen gets no key repeats, so a held Escape does one thing
        if (name.equals(Keys.ESCAPE)) {
            if (escapeDown) return true;
            escapeDown = true;
        }
        if (selected != null && (open || combos().capturesWhenClosed())) {
            // 1.7.10's controls screen gets no key repeats; one would take the modifier held by then
            if (!takenKeys.add(key)) return true;
            if (name.equals(Keys.ESCAPE)) {
                bind(selected, Combo.NONE, InputConstants.UNKNOWN);
            } else if (Combo.of(name) != Combo.NONE) {
                modifierKey = name;
            } else {
                schedule(selected, modifierForBinding(), key);
                modifierKey = null;
            }
            return true;
        }
        if (open && name.equals(Keys.ESCAPE)) {
            takenKeys.add(key);
            open = false;
            return true;
        }
        return false;
    }

    private boolean releaseKey(InputConstants.Key key) {
        if (key.getName().equals(Keys.ESCAPE)) escapeDown = false;
        boolean taken = takenKeys.remove(key);
        // NeoForge binds a selected key on release, so while we read keys it must not see any.
        return taken || (screen.selectedKey != null && (open || combos().capturesWhenClosed()));
    }

    // ---- actions ----

    /** The Key Map button (GuiNewControls.java:324-327). */
    private void toggle() {
        open = !open;
        screen.selectedKey = null;
        clicked = Combo.NONE;
        pending = null;
        modifierKey = null;
        refreshList();
    }

    /** The keyboard button on a row. */
    private void select(KeyMapping key) {
        screen.selectedKey = key;
        open = true;
        clicked = combos().get(key);
        pending = null;
        modifierKey = null;
        screen.setFocused(null);
        refreshList();
    }

    private void clickPanel(Panel panel, double x, double y) {
        for (int i = 0; i < panel.pageButtons.length; i++) {
            if (panel.pageButtons[i].contains(x, y)) {
                page = Panel.Page.values()[i];
                return;
            }
        }
        for (int i = 0; i < panel.modifierButtons.length; i++) {
            if (panel.modifierButtons[i].contains(x, y)) {
                clicked = Combo.values()[i];
                return;
            }
        }
        Combo shown = shown();
        for (Panel.PlacedKey key : panel.keys) {
            if (!key.rect().contains(x, y) || disabled(key.def(), shown)) continue;
            KeyMapping selected = screen.selectedKey;
            if (selected != null) {
                bind(selected, shown, Keys.of(key.def().name()));
            } else {
                List<KeyMapping> bindings = bindings(key.def(), shown);
                if (!bindings.isEmpty()) show(bindings.get(0));
            }
            return;
        }
    }

    private void schedule(KeyMapping mapping, Combo combo, InputConstants.Key key) {
        pending = mapping;
        pendingCombo = combo;
        pendingKey = key;
    }

    private void bind(KeyMapping mapping, Combo combo, InputConstants.Key key) {
        combos().set(mapping, combo, key);
        screen.selectedKey = null;
        screen.lastKeySelection = Util.getMillis();
        pending = null;
        modifierKey = null;
        open = false;
        Minecraft.getInstance().options.save();
        refreshList();
    }

    /** Scrolls the list to a binding and closes the keyboard (GuiNewKeyBindingList.java:111-120). */
    private void show(KeyMapping mapping) {
        int index = indexOf(mapping);
        if (index < 0 && ControlsScreens.clearFilters(screen)) index = indexOf(mapping);
        if (index >= 0) list().setScrollAmount(index * 20 - (listBottom() - listTop()) / 2 + 10);
        open = false;
    }

    private int indexOf(KeyMapping mapping) {
        List<?> entries = list().children();
        for (int i = 0; i < entries.size(); i++) {
            Row row = ControlsScreens.row(this, entries.get(i));
            if (row != null && row.key == mapping) return i;
        }
        return -1;
    }

    // ---- state ----

    private Panel panel() {
        return new Panel(screen.width, screen.height, page);
    }

    private Combo shown() {
        Combo held = Combo.held();
        return held == Combo.NONE ? clicked : held;
    }

    private Combo modifierForBinding() {
        if (open) return shown();
        return modifierKey == null ? Combo.held() : Combo.of(modifierKey);
    }

    private boolean stillHeld() {
        if (pendingCombo != Combo.NONE && pendingCombo.isDown()) return true;
        if (pendingKey.getType() == InputConstants.Type.MOUSE) return mouseDown.contains(pendingKey.getValue());
        return Keys.isDown(pendingKey);
    }

    private static boolean hidden(KeyMapping mapping) {
        //#if <=1.21.1
        return mapping.getCategory().endsWith(".hidden");
        //#else
        return mapping.getCategory().label().getContents() instanceof TranslatableContents text
                && text.getKey().endsWith(".hidden");
        //#endif
    }

    /** The bindings on a key with a modifier, in the order of the game's key list. */
    private List<KeyMapping> bindings(Panel.KeyDef key, Combo combo) {
        List<KeyMapping> found = new ArrayList<>();
        for (KeyMapping mapping : Minecraft.getInstance().options.keyMappings) {
            if (Keys.nameOf(mapping).equals(key.name()) && !hidden(mapping) && combos().get(mapping) == combo) {
                found.add(mapping);
            }
        }
        return found;
    }

    /**
     * Whether two of a key's bindings get in each other's way. Since 26.1 the game lists its F3 shortcuts as bindings.
     * They only act with F3 held, and GTNH, where they are not bindings, leaves those keys green. The debug overlay's own
     * binding acts alone, so it counts like any other.
     */
    private static boolean clash(List<KeyMapping> bindings) {
        //#if <=1.21.1
        return bindings.size() > 1;
        //#else
        KeyMapping overlay = Minecraft.getInstance().options.keyDebugOverlay;
        return bindings.stream()
                .filter(mapping -> mapping == overlay || mapping.getCategory() != KeyMapping.Category.DEBUG)
                .count() > 1;
        //#endif
    }

    private static boolean disabled(Panel.KeyDef key, Combo shown) {
        return shown != Combo.NONE && shown.matches(key.name());
    }

    // ---- the list ----

    private KeyBindsList list() {
        return ((KeyBindsScreenAccessor) screen).visualkeyboard$list();
    }

    private int listTop() {
        //#if <=1.20.1
        return ((SelectionListAccessor) list()).visualkeyboard$y0();
        //#else
        return list().getY();
        //#endif
    }

    private int listBottom() {
        //#if <=1.20.1
        return ((SelectionListAccessor) list()).visualkeyboard$y1();
        //#else
        return list().getBottom();
        //#endif
    }

    private void refreshList() {
        list().resetMappingAndUpdateButtons();
    }

    /** Ends the list 24 px higher than the screen's own layout does, to make room for the Key Map button. */
    private void shortenList() {
        KeyBindsList list = list();
        //#if <=1.20.1
        SelectionListAccessor bounds = (SelectionListAccessor) list;
        int bottom = screen.height - 56 - KEY_MAP_ROW;
        if (bounds.visualkeyboard$y1() != bottom) {
            bounds.visualkeyboard$setY1(bottom);
            list.setScrollAmount(list.getScrollAmount());
        }
        //#elif <=1.21.1
        int height = screen.height - screen.layout.getFooterHeight() - KEY_MAP_ROW - list.getY();
        if (list.getHeight() != height) {
            list.setHeight(height);
            list.setScrollAmount(list.getScrollAmount());
        }
        //#else
        int height = screen.height - screen.layout.getFooterHeight() - KEY_MAP_ROW - list.getY();
        if (list.getHeight() != height) {
            list.setHeight(height);
            list.setScrollAmount(list.scrollAmount());
        }
        //#endif
    }

    /** "Key Map" above "Show Unbound", and GTNH's search boxes in the free left half of the same row. */
    private void placeKeyMapButton() {
        if (!screen.children().contains(keyMapButton)) {
            KeyboardHolder holder = (KeyboardHolder) screen;
            holder.visualkeyboard$add(keyMapButton);
            holder.visualkeyboard$addDrawing(options);
        }
        AbstractWidget anchor = ControlsScreens.anchor(screen);
        keyMapButton.setWidth(74);
        keyMapButton.setX(anchor == null ? screen.width / 2 + 5 : anchor.getX());
        keyMapButton.setY((anchor == null ? screen.height - 29 : anchor.getY()) - KEY_MAP_ROW);
    }

    // ---- the "Category" and "Key" boxes (GuiNewControls.java:148-162, 255-262) ----

    private int optionLeft() {
        return screen.width / 2 - 77;
    }

    private int optionTop(Search.Type option) {
        return keyMapButton.getY() - 2 + (option == Search.Type.KEY ? 13 : 0);
    }

    private static String optionLabel(Search.Type option) {
        return I18n.get(option == Search.Type.KEY ? "visualkeyboard.key" : "visualkeyboard.category");
    }

    private Search.Type optionAt(double x, double y) {
        for (Search.Type option : new Search.Type[] {Search.Type.CATEGORY, Search.Type.KEY}) {
            int left = optionLeft();
            int top = optionTop(option);
            if (x >= left && x < left + 13 + Gfx.font().width(optionLabel(option)) && y >= top && y < top + 11) {
                return option;
            }
        }
        return null;
    }

    private void drawOptions(Gfx gfx) {
        int left = optionLeft();
        for (Search.Type option : new Search.Type[] {Search.Type.CATEGORY, Search.Type.KEY}) {
            int top = optionTop(option);
            gfx.checkBox(left, top);
            if (searchType == option) gfx.text("x", left + 6 - Gfx.font().width("x") / 2, top + 1, CHECK_TEXT);
            gfx.text(optionLabel(option), left + 13, top + 2, CHECK_TEXT);
        }
        String search = I18n.get("visualkeyboard.search");
        int width = Gfx.font().width(search);
        gfx.text(search, left - width - 5 - width / 2, optionTop(Search.Type.CATEGORY) + 8, TEXT);
    }

    private void findRows() {
        rows.clear();
        for (Object entry : list().children()) {
            Row row = ControlsScreens.row(this, entry);
            if (row == null) continue;
            KeyRowWidget reset = (KeyRowWidget) row.reset;
            if (reset.visualkeyboard$row() == null || reset.visualkeyboard$row().keyboard != this) {
                reset.visualkeyboard$setRow(row);
                ((KeyRowWidget) row.change).visualkeyboard$setRow(row);
            }
            rows.add(reset.visualkeyboard$row());
        }
    }

    // ---- per frame ----

    /** Before the screen draws. */
    public void beforeRender() {
        frame++;
        Search.newFrame();
        placeKeyMapButton();
        shortenList();
        findRows();
        update();
        hideTooltips = open;
    }

    /** What GTNH does every tick (GuiNewControls.java:184-186). */
    private void update() {
        // the release can go missing, when the window loses focus while Escape is down
        if (escapeDown && !Keys.isDown(Keys.of(Keys.ESCAPE))) escapeDown = false;
        KeyMapping selected = screen.selectedKey;
        if (pending != null && pending != selected) pending = null;
        if (modifierKey != null && !Keys.isDown(Keys.of(modifierKey))) {
            if (open) {
                clicked = Combo.NONE;
            } else if (selected != null && pending == null && combos().capturesWhenClosed()) {
                // a modifier released with nothing else pressed binds the modifier key itself
                schedule(selected, Combo.NONE, Keys.of(modifierKey));
            }
            modifierKey = null;
        }
        if (pending != null && !stillHeld()) bind(pending, pendingCombo, pendingKey);
    }

    /** Whether the panel covers the point, so the screen under it must not see the mouse. */
    public boolean covers(double x, double y) {
        return open && panel().bounds.contains(x, y);
    }

    /** After the screen drew. */
    public void afterRender(Gfx gfx, int mouseX, int mouseY) {
        hideTooltips = false;
        if (open) {
            draw(gfx, mouseX, mouseY);
            return;
        }
        // the full text of a shortened binding name under the mouse (GuiNewControls.java:263-267)
        String name = Search.shortenedNameAt(mouseX, mouseY);
        if (name != null && mouseY >= listTop() && mouseY < listBottom()) {
            gfx.above();
            tooltip(gfx, List.of(name), mouseX, mouseY);
            gfx.endAbove();
        }
    }

    /** The keyboard button of a row, drawn with its row so the list clips it. */
    public void drawRowButton(Gfx gfx, Row row, int mouseX, int mouseY, float partialTick) {
        row.drawnFrame = frame;
        int left = row.buttonLeft();
        int top = row.reset.getY();
        rowButton.setX(left);
        rowButton.setY(top);
        //#if <=1.21.1
        rowButton.render(gfx.g, mouseX, mouseY, partialTick);
        //#elif <=26.3
        rowButton.extractRenderState(gfx.g, mouseX, mouseY, partialTick);
        //#else
        rowButton.extractRenderState(gfx.g);
        //#endif
        drawIcon(gfx, left + 4, top + 5);
    }

    /** GuiNewKeyBindingList.java:306-321. */
    private static void drawIcon(Gfx gfx, int left, int top) {
        gfx.fill(left, top, left + 10, top + 1, TEXT);
        gfx.fill(left, top + 8, left + 10, top + 9, TEXT);
        gfx.fill(left, top, left + 1, top + 9, TEXT);
        gfx.fill(left + 9, top, left + 10, top + 9, TEXT);
        for (int dotsTop = top + 2; dotsTop <= top + 4; dotsTop += 2) {
            gfx.fill(left + 2, dotsTop, left + 3, dotsTop + 1, TEXT);
            gfx.fill(left + 4, dotsTop, left + 6, dotsTop + 1, TEXT);
            gfx.fill(left + 7, dotsTop, left + 8, dotsTop + 1, TEXT);
        }
        gfx.fill(left + 2, top + 6, left + 8, top + 7, TEXT);
    }

    private void draw(Gfx gfx, int mouseX, int mouseY) {
        Panel panel = panel();
        Panel.Rect bounds = panel.bounds;
        Combo shown = shown();
        gfx.above();
        box(gfx, bounds, PANEL);
        gfx.text(I18n.get("visualkeyboard.title"), bounds.left() + 8, bounds.top() + 7, TEXT);
        if (screen.selectedKey != null) {
            gfx.text(I18n.get("visualkeyboard.hint"), bounds.left() + 8, bounds.bottom() - 14, MUTED);
        }
        String[] pages = {"visualkeyboard.main", "visualkeyboard.numpad", "visualkeyboard.aux"};
        for (int i = 0; i < panel.pageButtons.length; i++) {
            button(gfx, panel.pageButtons[i], I18n.get(pages[i]), page.ordinal() == i, mouseX, mouseY);
        }
        gfx.text(I18n.get("visualkeyboard.modifier"), bounds.left() + 8, bounds.top() + 38, MUTED);
        for (int i = 0; i < panel.modifierButtons.length; i++) {
            Combo combo = Combo.values()[i];
            button(gfx, panel.modifierButtons[i], combo.label, combo == shown, mouseX, mouseY);
        }
        List<KeyMapping> hovered = null;
        for (Panel.PlacedKey key : panel.keys) {
            Panel.Rect rect = key.rect();
            boolean disabled = disabled(key.def(), shown);
            List<KeyMapping> bindings = bindings(key.def(), shown);
            boolean hover = rect.contains(mouseX, mouseY);
            int color;
            if (disabled) color = DISABLED;
            else if (isSelected(key.def(), shown)) color = SELECTED;
            else if (clash(bindings)) color = CONFLICT;
            else if (!bindings.isEmpty()) color = BOUND;
            else color = hover ? HOVER : NORMAL;
            box(gfx, rect, color);
            centered(gfx, label(key.def()), rect, disabled ? MUTED : TEXT);
            if (hover && !bindings.isEmpty()) hovered = bindings;
        }
        if (hovered != null) {
            List<String> lines = new ArrayList<>();
            for (KeyMapping mapping : hovered) lines.add(I18n.get(mapping.getName()));
            gfx.above(); // or the key labels show through it on 1.21.1 and older
            tooltip(gfx, lines, mouseX, mouseY);
            gfx.endAbove();
        }
        gfx.endAbove();
    }

    private boolean isSelected(Panel.KeyDef key, Combo shown) {
        KeyMapping selected = screen.selectedKey;
        return selected != null && Keys.nameOf(selected).equals(key.name()) && combos().get(selected) == shown;
    }

    private static String label(Panel.KeyDef key) {
        if (Panel.usesLayoutName(key)) {
            String name = Keys.of(key.name()).getDisplayName().getString();
            if (name.codePointCount(0, name.length()) == 1) return name.toUpperCase(Locale.ROOT);
        }
        return key.label();
    }

    private static void button(Gfx gfx, Panel.Rect rect, String label, boolean active, int mouseX, int mouseY) {
        box(gfx, rect, active ? SELECTED : rect.contains(mouseX, mouseY) ? HOVER : NORMAL);
        centered(gfx, label, rect, TEXT);
    }

    /** A filled rectangle with the 1 px border inside it. */
    private static void box(Gfx gfx, Panel.Rect rect, int color) {
        gfx.fill(rect.left(), rect.top(), rect.right(), rect.bottom(), color);
        gfx.fill(rect.left(), rect.top(), rect.right(), rect.top() + 1, BORDER);
        gfx.fill(rect.left(), rect.bottom() - 1, rect.right(), rect.bottom(), BORDER);
        gfx.fill(rect.left(), rect.top(), rect.left() + 1, rect.bottom(), BORDER);
        gfx.fill(rect.right() - 1, rect.top(), rect.right(), rect.bottom(), BORDER);
    }

    private static void centered(Gfx gfx, String text, Panel.Rect rect, int color) {
        gfx.text(text, rect.left() + rect.width() / 2 - Gfx.font().width(text) / 2,
                rect.top() + (rect.height() - 9) / 2, color);
    }

    /** Minecraft 1.7.10's tooltip (GuiScreen.drawHoveringText), which GTNH's keyboard uses. */
    private void tooltip(Gfx gfx, List<String> lines, int mouseX, int mouseY) {
        int width = 0;
        for (String line : lines) width = Math.max(width, Gfx.font().width(line));
        int x = mouseX + 12;
        int y = mouseY - 12;
        int height = lines.size() > 1 ? 10 + (lines.size() - 1) * 10 : 8;
        if (x + width > screen.width) x -= 28 + width;
        if (y + height + 6 > screen.height) y = screen.height - height - 6;
        int back = 0xF0100010;
        gfx.fill(x - 3, y - 4, x + width + 3, y - 3, back);
        gfx.fill(x - 3, y + height + 3, x + width + 3, y + height + 4, back);
        gfx.fill(x - 3, y - 3, x + width + 3, y + height + 3, back);
        gfx.fill(x - 4, y - 3, x - 3, y + height + 3, back);
        gfx.fill(x + width + 3, y - 3, x + width + 4, y + height + 3, back);
        int frameTop = 0x505000FF;
        int frameBottom = 0x5028007F;
        gfx.gradient(x - 3, y - 2, x - 2, y + height + 2, frameTop, frameBottom);
        gfx.gradient(x + width + 2, y - 2, x + width + 3, y + height + 2, frameTop, frameBottom);
        gfx.fill(x - 3, y - 3, x + width + 3, y - 2, frameTop);
        gfx.fill(x - 3, y + height + 2, x + width + 3, y + height + 3, frameBottom);
        for (int i = 0; i < lines.size(); i++) {
            gfx.text(lines.get(i), x, y, i == 0 ? TEXT : 0xFFAAAAAA);
            y += i == 0 ? 12 : 10;
        }
    }
}
