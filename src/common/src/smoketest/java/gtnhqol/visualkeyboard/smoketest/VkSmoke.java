package gtnhqol.visualkeyboard.smoketest;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import gtnhqol.visualkeyboard.Combo;
import gtnhqol.visualkeyboard.KeyRowWidget;
import gtnhqol.visualkeyboard.Keyboard;
import gtnhqol.visualkeyboard.KeyboardHolder;
import gtnhqol.visualkeyboard.Keys;
import gtnhqol.visualkeyboard.Row;
import gtnhqol.visualkeyboard.VisualKeyboard;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
//#if <=1.20.1
import net.minecraft.client.gui.screens.controls.KeyBindsScreen;
//#else
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
//#endif
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import javax.imageio.ImageIO;

/**
 * The test driver. Never part of the mod's jar: each loader builds it with a small entry class into its own jar
 * ({@code tools/build.sh <mc> --driver}).
 *
 * <p>Runs the commands of {@code <game dir>/visualkeyboard-smoketest/script.txt} one per tick and writes PASS / FAIL
 * lines to {@code out.log} beside it. Positions are GUI pixels; a command ending in 2 takes one pair for GUI scale 2 and
 * one for scale 3. Input goes through the game's mouse and keyboard handlers, so the loader's screen events fire. Real
 * keys cannot be held, so {@code hold} tells the mod which keys are down.
 */
public final class VkSmoke {

    private static final Logger LOG = LoggerFactory.getLogger("VK-SMOKE");
    private static final String WORLD = "visualkeyboardtest";
    /** The bindings of the GTNH reference shots; every other binding is unbound. */
    private static final Map<String, String> BINDINGS = bindings();

    private final Deque<String> queue = new ArrayDeque<>();
    private final Path dir = Path.of("visualkeyboard-smoketest").toAbsolutePath();
    private final Path out = dir.resolve("out.log");
    private final Set<InputConstants.Key> held = new HashSet<>();
    private final boolean fabric;
    private int waitTicks, menuTicks, errors, passes, fails;
    private boolean started, waitingForWorld;
    private String section = "";
    private double lastX = -1, lastY = -1;

    public VkSmoke(boolean fabric) {
        this.fabric = fabric;
        try {
            Files.createDirectories(dir.resolve("shots"));
            Files.writeString(out, "");
            Path script = dir.resolve("script.txt");
            if (Files.exists(script)) queue.addAll(Files.readAllLines(script));
        } catch (IOException e) {
            throw new RuntimeException("cannot set up " + dir, e);
        }
        Keys.heldForTest = held;
        report("driver loaded");
    }

    private static Map<String, String> bindings() {
        Map<String, String> map = new java.util.HashMap<>(Map.of("key.forward", "w", "key.left", "a", "key.back", "s",
                "key.right", "d", "key.jump", "space", "key.sneak", "left.shift", "key.sprint", "left.control",
                "key.drop", "q", "key.inventory", "e", "key.chat", "t"));
        map.put("key.playerlist", "tab");
        map.put("key.command", "slash");
        map.put("key.attack", "r");
        map.put("key.use", "r");
        map.put("key.pickItem", "g");
        for (int i = 1; i <= 9; i++) map.put("key.hotbar." + i, String.valueOf(i));
        return map;
    }

    /** Call at the end of every client tick. */
    public void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (!started) {
            if (!SmokeVersion.menuUp(mc)) {
                menuTicks = 0;
                return;
            }
            if (++menuTicks < 40) return;
            started = true;
            report("READY title screen");
        }
        if (waitingForWorld) {
            if (mc.player == null || mc.level == null || SmokeVersion.screen(mc) != null) return;
            waitingForWorld = false;
            mc.getTutorial().setStep(TutorialSteps.NONE); // its "Jump with Space" popup would cover the panel
            waitTicks = 60;
            report("IN_WORLD " + WORLD);
            return;
        }
        if (waitTicks > 0) {
            waitTicks--;
            return;
        }
        while (!queue.isEmpty()) {
            String line = queue.poll().strip();
            if (line.isEmpty() || line.startsWith("#")) continue;
            if (line.startsWith("fabric ")) {
                if (!fabric) continue;
                line = line.substring(7);
            }
            // lines for one GUI scale: at 3 the panel covers the screen's bottom buttons, at 2 it does not
            if (line.startsWith("scale2 ") || line.startsWith("scale3 ")) {
                if (line.charAt(5) - '0' != (int) mc.getWindow().getGuiScale()) continue;
                line = line.substring(7);
            }
            try {
                run(mc, line);
            } catch (Throwable t) {
                errors++;
                StringWriter sw = new StringWriter();
                t.printStackTrace(new PrintWriter(sw));
                report("ERROR in '" + line + "': " + sw);
            }
            break;
        }
    }

    private void run(Minecraft mc, String line) throws Exception {
        String[] a = line.split("\\s+");
        int scale = (int) mc.getWindow().getGuiScale();
        switch (a[0].toLowerCase(Locale.ROOT)) {
            case "section" -> {
                section = line.substring(8).strip();
                report("== " + section);
            }
            case "world" -> {
                SmokeVersion.openWorld(mc, WORLD);
                waitingForWorld = true;
                report("opening world " + WORLD);
            }
            case "wait" -> waitTicks = Integer.parseInt(a[1]);
            case "binds" -> {
                for (KeyMapping mapping : mc.options.keyMappings) {
                    String key = BINDINGS.get(mapping.getName());
                    VisualKeyboard.combos.set(mapping, mapping.getName().equals("key.pickItem") ? Combo.CONTROL : Combo.NONE,
                            key == null ? InputConstants.UNKNOWN : Keys.of("key.keyboard." + key));
                }
                KeyMapping.resetMapping();
                mc.options.save();
                report("test bindings set");
            }
            case "controls" -> { // Controlling swaps in its own screen as this one opens
                SmokeVersion.setScreen(mc, new KeyBindsScreen(null, mc.options));
                waitTicks = 10;
            }
            case "bind" -> { // bind <binding> <key name after key.keyboard.> <modifier>: set without the screen
                VisualKeyboard.combos.set(mapping(mc, a[1]), Combo.valueOf(a[3].toUpperCase(Locale.ROOT)),
                        Keys.of("key.keyboard." + a[2]));
                KeyMapping.resetMapping();
                mc.options.save();
            }
            case "forget" -> { // forget <binding>: drops its modifier in memory only, for a reload to bring back
                KeyMapping mapping = mapping(mc, a[1]);
                VisualKeyboard.combos.set(mapping, Combo.NONE, Keys.of(Keys.nameOf(mapping)));
            }
            case "done" -> { // the screen's Done button: its top rows, which the panel covers at GUI scale 3
                Button done = button(mc, CommonComponents.GUI_DONE);
                clickAt(mc, done.getX() + done.getWidth() / 2.0, done.getY() + 3);
                waitTicks = 8;
            }
            case "close" -> {
                Screen screen = SmokeVersion.screen(mc);
                if (screen != null) screen.onClose();
                screen = SmokeVersion.screen(mc);
                if (screen != null) SmokeVersion.setScreen(mc, null);
                waitTicks = 5;
            }
            case "move2" -> { // move2 <x y at scale 2> <x y at scale 3>
                int o = scale == 3 ? 3 : 1;
                moveMouse(mc, Double.parseDouble(a[o]), Double.parseDouble(a[o + 1]));
                waitTicks = 4;
            }
            case "click2" -> {
                int o = scale == 3 ? 3 : 1;
                clickAt(mc, Double.parseDouble(a[o]), Double.parseDouble(a[o + 1]));
                waitTicks = 8;
            }
            case "keymap" -> {
                clickWidget(mc, button(mc, Component.translatable("visualkeyboard.keymap")));
                waitTicks = 8;
            }
            case "rowbutton" -> { // the keyboard button on a binding's row
                Row row = row(mc, a[1]);
                clickAt(mc, row.reset.getX() - 2 - Row.BUTTON_WIDTH / 2.0, row.reset.getY() + 10);
                waitTicks = 8;
            }
            case "change" -> {
                clickWidget(mc, row(mc, a[1]).change);
                waitTicks = 8;
            }
            case "resetkey" -> {
                clickWidget(mc, row(mc, a[1]).reset);
                waitTicks = 8;
            }
            case "search" -> { // search <text>: typed into Controlling's search box
                searchBox(mc).setValue(a.length > 1 ? a[1] : "");
                waitTicks = 8;
            }
            case "clearbox" -> { // a right click on the search box
                EditBox box = searchBox(mc);
                clickAt(mc, box.getX() + box.getWidth() / 2.0, box.getY() + box.getHeight() / 2.0, true);
                waitTicks = 8;
            }
            case "tick" -> { // tick <category|key>: GTNH's check box, left of the Key Map button
                clickAt(mc, SmokeVersion.screen(mc).width / 2 - 77 + 5, boxTop(mc, a[1].equals("key")) + 5);
                waitTicks = 8;
            }
            case "checkbox" -> { // checkbox <name>: the "Key" box and its label, as a white / not white mask
                crop(mc, a[1], (SmokeVersion.screen(mc).width / 2 - 77) * scale, boxTop(mc, true) * scale,
                        (13 + mc.font.width(Component.translatable("visualkeyboard.key"))) * scale, 11 * scale, 200);
                waitTicks = 8;
            }
            case "hl" -> { // hl <name>: the screenshot cut to the search highlight
                highlight(mc, a[1], line);
                waitTicks = 8;
            }
            case "nohl" -> { // no search highlight anywhere on the screen
                highlight(mc, null, line);
                waitTicks = 8;
            }
            case "press", "release" -> {
                InputConstants.Key key = Keys.of("key.keyboard." + a[1]);
                if (a[0].equals("press")) held.add(key);
                else held.remove(key);
                SmokeVersion.key(mc, key.getValue(), a[0].equals("press"));
                waitTicks = 4;
            }
            case "realkeys" -> Keys.heldForTest = null; // a person at the keyboard: held keys are read from it
            case "await" -> { // await <file>: hands the game to whoever drives it, until the file appears
                if (!Files.exists(Path.of(a[1]))) {
                    queue.addFirst(line);
                    waitTicks = 20;
                }
            }
            case "repeat" -> { // repeat <key>: one more event of a key that is being held
                SmokeVersion.repeatKey(mc, Keys.of("key.keyboard." + a[1]).getValue());
                waitTicks = 4;
            }
            case "rename" -> { // rename <binding> <name, _ for space>: gives its row a name of our choosing
                rename(mc, a[1], a[2].replace('_', ' '));
                waitTicks = 8;
            }
            case "hovername" -> { // puts the mouse on the start of the one shortened name
                int[] at = shortName();
                moveMouse(mc, at[0] + 4, at[1] + 4);
                waitTicks = 4;
            }
            case "tooltip" -> { // tooltip <true|false>: whether the shortened name's full text shows at the mouse
                tooltip(mc, Boolean.parseBoolean(a[1]), line);
                waitTicks = 8;
            }
            case "tap" -> {
                InputConstants.Key key = Keys.of("key.keyboard." + a[1]);
                SmokeVersion.key(mc, key.getValue(), true);
                SmokeVersion.key(mc, key.getValue(), false);
                waitTicks = 8;
            }
            case "view" -> { // view <name> <x y w h at scale 2> <x y w h at scale 3>, in screen pixels
                int o = scale == 3 ? 6 : 2;
                crop(mc, a[1], Integer.parseInt(a[o]), Integer.parseInt(a[o + 1]), Integer.parseInt(a[o + 2]),
                        Integer.parseInt(a[o + 3]), -1);
                waitTicks = 8;
            }
            case "icon" -> { // icon <name> <binding>: its row's keyboard icon, as a white / not white mask
                Row row = row(mc, a[2]);
                crop(mc, a[1], (row.reset.getX() - 2 - Row.BUTTON_WIDTH + 4) * scale, (row.reset.getY() + 5) * scale,
                        10 * scale, 9 * scale, 240);
                waitTicks = 8;
            }
            case "shot" -> {
                crop(mc, a[1], 0, 0, mc.getWindow().getWidth(), mc.getWindow().getHeight(), -1);
                waitTicks = 8;
            }
            case "expect" -> { // expect <value> <probe...>
                String got = probe(mc, Arrays.copyOfRange(a, 2, a.length));
                check(line, got.equals(a[1]), got);
            }
            case "print" -> report("PROBE " + line.substring(6) + " = " + probe(mc, Arrays.copyOfRange(a, 1, a.length)));
            case "reload" -> {
                mc.options.load();
                report("options read again");
            }
            case "quit" -> {
                Keys.heldForTest = null;
                report("QUIT errors=" + errors + " passes=" + passes + " fails=" + fails);
                mc.stop();
            }
            default -> {
                errors++;
                report("ERROR unknown command '" + line + "'");
            }
        }
    }

    /** One value, without spaces. */
    private String probe(Minecraft mc, String[] a) throws IOException {
        Screen screen = SmokeVersion.screen(mc);
        Keyboard keyboard = screen instanceof KeyboardHolder holder ? holder.visualkeyboard$keyboard() : null;
        return switch (a[0]) {
            case "screen" -> screen == null ? "none" : screen instanceof KeyBindsScreen ? "keybinds"
                    : screen.getClass().getSimpleName();
            // the middle of the screen is under the panel whenever the keyboard is open
            case "open" -> String.valueOf(keyboard != null && keyboard.covers(screen.width / 2.0, screen.height / 2.0));
            case "selected" -> screen instanceof KeyBindsScreen keys && keys.selectedKey != null
                    ? keys.selectedKey.getName() : "none";
            case "bind" -> { // bind <binding>: <saved key name>+<modifier>
                KeyMapping mapping = mapping(mc, a[1]);
                yield Keys.nameOf(mapping) + "+" + VisualKeyboard.combos.get(mapping).name();
            }
            case "visible" -> { // whether the binding's row is inside the list
                Row row = row(mc, a[1]);
                AbstractSelectionList<?> list = list(mc);
                yield String.valueOf(row.reset.getY() >= listTop(list) && row.reset.getY() + 20 <= listBottom(list));
            }
            case "clicks" -> { // clicks <binding>: the clicks collected, which reading takes away
                KeyMapping mapping = mapping(mc, a[1]);
                int clicks = 0;
                while (mapping.consumeClick()) clicks++;
                yield String.valueOf(clicks);
            }
            case "down" -> String.valueOf(mapping(mc, a[1]).isDown());
            case "listed" -> String.valueOf(listed(mc, a[1])); // whether the list holds the binding's row
            case "query" -> searchBox(mc).getValue().isEmpty() ? "empty" : searchBox(mc).getValue();
            case "ticked" -> { // what the search boxes narrow the search to: ALL, CATEGORY or KEY
                try {
                    Field type = Keyboard.class.getDeclaredField("searchType");
                    type.setAccessible(true);
                    yield String.valueOf(type.get(keyboard));
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(e);
                }
            }
            case "label" -> row(mc, a[1]).change.getMessage().getString().replace(' ', '_');
            case "cut" -> String.valueOf(cutAsGtnh(mc, a[1])); // whether the row draws its name as GTNH cuts one
            case "saved" -> { // saved <binding>: its line of the combos file, or none
                Path file = dir.getParent().resolve("config").resolve("visualkeyboard-combos.txt");
                if (!Files.exists(file)) yield "none";
                yield Files.readAllLines(file).stream().filter(l -> l.startsWith(a[1] + ":"))
                        .map(l -> l.substring(a[1].length() + 1)).findFirst().orElse("none");
            }
            default -> "unknown-probe";
        };
    }

    // ---- shortened names ----

    private static final String NAME_FIELD =
            //#if <=1.21.1
            "keyDesc";
            //#else
            "name";
            //#endif

    private static Object entry(Minecraft mc, String binding) throws ReflectiveOperationException {
        for (Object entry : list(mc).children()) {
            Field key;
            try {
                key = entry.getClass().getDeclaredField("key");
            } catch (NoSuchFieldException e) {
                continue; // a heading
            }
            key.setAccessible(true);
            if (((KeyMapping) key.get(entry)).getName().equals(binding)) return entry;
        }
        throw new IllegalStateException("no row for " + binding);
    }

    private static void rename(Minecraft mc, String binding, String text) throws ReflectiveOperationException {
        Object entry = entry(mc, binding);
        Field name = entry.getClass().getDeclaredField(NAME_FIELD);
        name.setAccessible(true);
        name.set(entry, Component.literal(text));
    }

    /** What the mod noted about the one name it shortened this frame: x, y, width, full text and drawn text. */
    private static Object shortNameRecord() {
        try {
            Field list = gtnhqol.visualkeyboard.Search.class.getDeclaredField("shortNames");
            list.setAccessible(true);
            List<?> names = (List<?>) list.get(null);
            return names.isEmpty() ? null : names.get(0);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Object component(Object record, String name) {
        try {
            var accessor = record.getClass().getDeclaredMethod(name);
            accessor.setAccessible(true);
            return accessor.invoke(record);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static int[] shortName() {
        Object record = shortNameRecord();
        if (record == null) throw new IllegalStateException("no shortened name on the screen");
        return new int[] {(Integer) component(record, "x"), (Integer) component(record, "y")};
    }

    /**
     * Looks for the two sides of 1.7.10's tooltip frame where GuiScreen.drawHoveringText puts them for a box as wide as
     * the full name, both on the screen.
     */
    private void tooltip(Minecraft mc, boolean expected, String line) throws ReflectiveOperationException {
        Object record = shortNameRecord();
        if (record == null) throw new IllegalStateException("no shortened name on the screen");
        int width = mc.font.width((String) component(record, "full"));
        int scale = (int) mc.getWindow().getGuiScale();
        int mouseLeft = (int) lastX + 12;
        int x = mouseLeft + width > mc.getWindow().getGuiScaledWidth() ? mouseLeft - 28 - width : mouseLeft;
        int y = (int) lastY - 12;
        Path file = dir.resolve("shots").resolve("tooltip-" + (passes + fails) + ".png");
        frame(mc, file, full -> {
            boolean drawn = x >= 3 && y >= 3 && framed(full, (x - 3) * scale, (y + 3) * scale)
                    && framed(full, (x + width + 2) * scale, (y + 3) * scale);
            check(line, drawn == expected, "drawn=" + drawn + "_at_" + x + "," + y + "_" + width + "_wide");
        });
    }

    /** The blue-purple of the frame over the tooltip's near black. */
    private static boolean framed(BufferedImage image, int x, int y) {
        if (x >= image.getWidth() || y >= image.getHeight()) return false;
        int rgb = image.getRGB(x, y);
        int red = rgb >> 16 & 0xFF, green = rgb >> 8 & 0xFF, blue = rgb & 0xFF;
        return green < 24 && blue > 40 && blue > red + 12;
    }

    private boolean cutAsGtnh(Minecraft mc, String binding) {
        Object record = shortNameRecord();
        if (record == null) return false;
        String full = (String) component(record, "full");
        String drawn = (String) component(record, "drawn");
        // the space ends 10 px before the change button (GuiNewKeyBindingList.java:217, 348)
        int width = row(mc, binding).change.getX() - 10 - (Integer) component(record, "x");
        if (!drawn.endsWith("...") || !full.startsWith(drawn.substring(0, drawn.length() - 3))) return false;
        int kept = drawn.length() - 3;
        int dots = mc.font.width("...");
        return mc.font.width(full) > width && mc.font.width(full.substring(0, kept)) <= width - dots
                && mc.font.width(full.substring(0, kept + 1)) > width - dots;
    }

    // ---- widgets ----

    private static KeyMapping mapping(Minecraft mc, String name) {
        for (KeyMapping mapping : mc.options.keyMappings) {
            if (mapping.getName().equals(name)) return mapping;
        }
        throw new IllegalStateException("no binding " + name);
    }

    private static Button button(Minecraft mc, Component message) {
        for (GuiEventListener child : SmokeVersion.screen(mc).children()) {
            if (child instanceof Button button && button.getMessage().equals(message)) return button;
        }
        throw new IllegalStateException("no button " + message.getString());
    }

    private static AbstractSelectionList<?> list(Minecraft mc) {
        for (GuiEventListener child : SmokeVersion.screen(mc).children()) {
            if (child instanceof AbstractSelectionList<?> list) return list;
        }
        throw new IllegalStateException("no list on " + SmokeVersion.screen(mc));
    }

    private static int listTop(AbstractSelectionList<?> list) {
        //#if <=1.20.1
        return ((gtnhqol.visualkeyboard.mixin.SelectionListAccessor) list).visualkeyboard$y0();
        //#else
        return list.getY();
        //#endif
    }

    private static int listBottom(AbstractSelectionList<?> list) {
        //#if <=1.20.1
        return ((gtnhqol.visualkeyboard.mixin.SelectionListAccessor) list).visualkeyboard$y1();
        //#else
        return list.getBottom();
        //#endif
    }

    private static boolean listed(Minecraft mc, String binding) {
        try {
            row(mc, binding);
            return true;
        } catch (IllegalStateException e) {
            return false;
        }
    }

    private static EditBox searchBox(Minecraft mc) {
        for (GuiEventListener child : SmokeVersion.screen(mc).children()) {
            if (child instanceof EditBox box) return box;
        }
        throw new IllegalStateException("no search box");
    }

    /** The top of the "Category" or "Key" box, which sit beside the Key Map button. */
    private static int boxTop(Minecraft mc, boolean key) {
        return button(mc, Component.translatable("visualkeyboard.keymap")).getY() - 2 + (key ? 13 : 0);
    }

    private static Row row(Minecraft mc, String binding) {
        List<GuiEventListener> widgets = new ArrayList<>();
        for (Object entry : list(mc).children()) {
            if (entry instanceof ContainerEventHandler container) widgets.addAll(container.children());
        }
        for (GuiEventListener widget : widgets) {
            if (widget instanceof AbstractWidget && ((KeyRowWidget) widget).visualkeyboard$row() != null) {
                Row row = ((KeyRowWidget) widget).visualkeyboard$row();
                if (row.key.getName().equals(binding)) return row;
            }
        }
        throw new IllegalStateException("no row for " + binding);
    }

    // ---- plumbing ----

    private void moveMouse(Minecraft mc, double gx, double gy) throws ReflectiveOperationException {
        Window w = mc.getWindow();
        lastX = gx;
        lastY = gy;
        SmokeVersion.move(mc, gx * w.getScreenWidth() / w.getGuiScaledWidth(), gy * w.getScreenHeight() / w.getGuiScaledHeight());
    }

    private void clickAt(Minecraft mc, double gx, double gy) throws ReflectiveOperationException {
        clickAt(mc, gx, gy, false);
    }

    private void clickAt(Minecraft mc, double gx, double gy, boolean right) throws ReflectiveOperationException {
        moveMouse(mc, gx, gy);
        SmokeVersion.click(mc, right);
        report("clicked " + Math.round(gx) + "," + Math.round(gy));
    }

    private void clickWidget(Minecraft mc, AbstractWidget widget) throws ReflectiveOperationException {
        clickAt(mc, widget.getX() + widget.getWidth() / 2.0, widget.getY() + widget.getHeight() / 2.0);
    }

    /** A screenshot cut to a rectangle of screen pixels, which is what the reference shots hold. */
    private void crop(Minecraft mc, String name, int x, int y, int w, int h, int whiteAbove)
            throws ReflectiveOperationException {
        Path file = dir.resolve("shots").resolve(name + ".png");
        frame(mc, file, full -> {
            save(file, full, x, y, w, h, whiteAbove);
            report("SHOT " + name + " " + x + "," + y + " " + w + "x" + h + " gui=" + (int) mc.getWindow().getGuiScale());
        });
    }

    /** With a name, saves the box round the yellow search highlight under it; without one, checks there is none. */
    private void highlight(Minecraft mc, String name, String line) throws ReflectiveOperationException {
        Path file = dir.resolve("shots").resolve((name == null ? "nohl-" + (passes + fails) : name) + ".png");
        frame(mc, file, full -> {
            int left = full.getWidth(), top = full.getHeight(), right = -1, bottom = -1;
            for (int y = 0; y < full.getHeight(); y++) {
                for (int x = 0; x < full.getWidth(); x++) {
                    if ((full.getRGB(x, y) & 0xFFFFFF) != 0xDFD407) continue;
                    left = Math.min(left, x);
                    right = Math.max(right, x);
                    top = Math.min(top, y);
                    bottom = Math.max(bottom, y);
                }
            }
            String found = right < 0 ? "none" : left + "," + top + "_" + (right - left + 1) + "x" + (bottom - top + 1);
            if (name == null) {
                check(line, right < 0, found);
                return;
            }
            check(line, right >= 0, found);
            if (right >= 0) {
                save(file, full, left, top, right - left + 1, bottom - top + 1, -1);
                report("SHOT " + name + " " + found + " gui=" + (int) mc.getWindow().getGuiScale());
            }
        });
    }

    private interface Frame {
        void use(BufferedImage full) throws IOException;
    }

    /** Hands over the game's frame, read through the file it is written to. */
    private void frame(Minecraft mc, Path file, Frame then) throws ReflectiveOperationException {
        if (lastX >= 0) moveMouse(mc, lastX, lastY);
        SmokeVersion.screenshot(mc, image -> {
            try (image) {
                image.writeToFile(file);
                then.use(ImageIO.read(file.toFile()));
            } catch (IOException e) {
                errors++;
                report("ERROR screenshot " + file + ": " + e);
            }
        });
    }

    private static void save(Path file, BufferedImage full, int x, int y, int w, int h, int whiteAbove)
            throws IOException {
        BufferedImage cut = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        for (int j = 0; j < h; j++) {
            for (int i = 0; i < w; i++) {
                int rgb = full.getRGB(x + i, y + j) & 0xFFFFFF;
                boolean white = (rgb >> 16 & 255) > whiteAbove && (rgb >> 8 & 255) > whiteAbove && (rgb & 255) > whiteAbove;
                cut.setRGB(i, j, whiteAbove < 0 ? rgb : white ? 0xFFFFFF : 0);
            }
        }
        ImageIO.write(cut, "png", file.toFile());
    }

    private void check(String what, boolean ok, String got) {
        if (ok) passes++;
        else fails++;
        report((ok ? "PASS " : "FAIL ") + section + ": " + what + (ok ? "" : "  -> got " + got));
    }

    private synchronized void report(String msg) {
        LOG.info("[VK-SMOKE] {}", msg);
        try {
            Files.writeString(out, msg + "\n", StandardOpenOption.APPEND);
        } catch (IOException ignored) {
        }
    }
}
