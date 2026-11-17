package Main;

import Main.POSCAFE.Theme;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import javafx.collections.ListChangeListener;
import javafx.collections.SetChangeListener;
import javafx.css.PseudoClass;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.PopupWindow;
import javafx.stage.Window;

/**
 * The app's look, written in Java. Instead of a stylesheet, every node gets an inline style (setStyle) built from
 * the rules below, based on its style classes ("btn-primary", "muted", ...), its state (hover, selected, ...) and
 * its ancestors (an icon inside a selected chip). Styles are recomputed whenever a node's classes or state change,
 * and new windows (dialogs, drop-downs, the date picker, tooltips) are picked up automatically.
 *
 * Colours are theme variables such as -canvas and -peach. Each window's root node declares them inline from the
 * current {@link Theme}, so switching theme only has to restyle the roots.
 */
public final class Styles {
    private Styles(){}

    private static final String OWN = "styles.own";
    private static final String APPLYING = "styles.applying";
    private static final String WATCHED = "styles.watched";

    private static Theme theme = Theme.ESPRESSO;
    private static final List<Rule> RULES = new ArrayList<>();
    /** Classes that some rule looks for on an ancestor. When such a node changes, its children are restyled too. */
    private static final Set<String> ANCESTOR_CLASSES = new HashSet<>();

    private record Rule(Cond self, Cond inside, String css) {}

    /** "Has all these style classes and pseudo-class states"; ":hover" style tokens are states, "@popup" means inside a pop-up window. */
    private static final class Cond implements Predicate<Node> {
        final List<String> classes = new ArrayList<>();
        final List<PseudoClass> states = new ArrayList<>();
        boolean popup;

        @Override
        public boolean test(Node node){
            for (String c : classes){
                if (!node.getStyleClass().contains(c)) return false;
            }
            for (PseudoClass p : states){
                if (!node.getPseudoClassStates().contains(p)) return false;
            }
            return !popup || (node.getScene() != null && node.getScene().getWindow() instanceof PopupWindow);
        }
    }

    private static Cond is(String... tokens){
        Cond cond = new Cond();
        for (String t : tokens){
            if (t.equals("@popup")) cond.popup = true;
            else if (t.startsWith(":")) cond.states.add(PseudoClass.getPseudoClass(t.substring(1)));
            else cond.classes.add(t);
        }
        return cond;
    }

    private static Cond inside(Cond ancestor){
        return ancestor;
    }

    private static void rule(Cond self, String css){
        RULES.add(new Rule(self, null, css));
    }

    private static void rule(Cond self, Cond inside, String css){
        RULES.add(new Rule(self, inside, css));
        ANCESTOR_CLASSES.addAll(inside.classes);
    }

    /* Later rules win over earlier ones, so each state comes after the plain rule it changes. */
    static {
        // Text
        rule(is("label"), "-fx-text-fill: -cream;");
        rule(is("display"), "-fx-font-size: 32px; -fx-font-weight: 800;");
        rule(is("headline"), "-fx-font-size: 22px; -fx-font-weight: 700;");
        rule(is("title"), "-fx-font-size: 16px; -fx-font-weight: 700;");
        rule(is("body-bold"), "-fx-font-weight: 600;");
        rule(is("muted"), "-fx-text-fill: -muted;");
        rule(is("oat"), "-fx-text-fill: -oat;");
        rule(is("small"), "-fx-font-size: 12px;");
        rule(is("eyebrow"), "-fx-font-size: 11px; -fx-font-weight: 700; -fx-text-fill: -tan;");
        rule(is("number"), "-fx-font-size: 28px; -fx-font-weight: 800;");
        rule(is("money-big"), "-fx-font-size: 40px; -fx-font-weight: 800;");
        rule(is("peach"), "-fx-text-fill: -peach;");
        rule(is("sage"), "-fx-text-fill: -sage;");
        rule(is("amber"), "-fx-text-fill: -amber;");
        rule(is("danger"), "-fx-text-fill: -terracotta;");
        rule(is("error-text"), "-fx-text-fill: -error; -fx-font-size: 12px;");
        rule(is("field-label"), "-fx-font-size: 12px; -fx-font-weight: 700; -fx-text-fill: -oat;");
        rule(is("table-header"), "-fx-font-size: 11px; -fx-font-weight: 700; -fx-text-fill: -muted;");
        rule(is("bullet"), "-fx-text-fill: -oat; -fx-font-size: 12px;");
        rule(is("on-photo"), "-fx-text-fill: rgba(255, 255, 255, 0.75);");

        // Surfaces
        rule(is("page"), "-fx-background-color: -canvas;");
        rule(is("section"), "-fx-background-color: -section; -fx-background-radius: 24; -fx-border-color: -line; -fx-border-radius: 24;");
        rule(is("card"), "-fx-background-color: -card; -fx-background-radius: 24; -fx-border-color: -line; -fx-border-radius: 24; "
            + "-fx-effect: dropshadow(gaussian, -shadow, 20, 0, 0, 4);");
        rule(is("inset"), "-fx-background-color: -canvas; -fx-background-radius: 16;");
        rule(is("divider"), "-fx-background-color: -line; -fx-min-height: 1; -fx-pref-height: 1; -fx-max-height: 1;");
        rule(is("dim"), "-fx-background-color: rgba(10, 6, 4, 0.7);");
        rule(is("modal"), "-fx-background-color: -card; -fx-background-radius: 28; -fx-border-color: -line; -fx-border-radius: 28; -fx-padding: 28; "
            + "-fx-effect: dropshadow(gaussian, rgba(0, 0, 0, 0.6), 40, 0, 0, 12);");
        rule(is("warning-box"), "-fx-background-color: rgba(212, 106, 85, 0.12); -fx-background-radius: 16; "
            + "-fx-border-color: rgba(212, 106, 85, 0.5); -fx-border-radius: 16; -fx-padding: 12 16 12 16;");
        rule(is("change-box"), "-fx-background-color: -raised; -fx-background-radius: 20; -fx-border-color: -tan; -fx-border-radius: 20; -fx-padding: 16;");
        rule(is("info-card"), "-fx-background-color: -raised; -fx-background-radius: 20; -fx-padding: 18;");
        rule(is("product-art"), "-fx-background-color: -raised; -fx-background-radius: 16;");

        // Scrolling
        rule(is("scroll-pane"), "-fx-background-color: transparent; -fx-background: transparent; -fx-padding: 0;");
        rule(is("viewport"), inside(is("scroll-pane")), "-fx-background-color: transparent; -fx-background: transparent;");
        rule(is("scroll-bar"), "-fx-background-color: transparent;");
        rule(is("thumb"), inside(is("scroll-bar")), "-fx-background-color: -edge; -fx-background-radius: 8;");
        rule(is("increment-button"), inside(is("scroll-bar")), "-fx-padding: 0; -fx-opacity: 0;");
        rule(is("decrement-button"), inside(is("scroll-bar")), "-fx-padding: 0; -fx-opacity: 0;");
        rule(is("scroll-bar", ":horizontal"), inside(is("chip-strip")), "-fx-pref-height: 6; -fx-padding: 0;");
        rule(is("track"), inside(is("chip-strip")), "-fx-background-color: transparent;");

        // App frame
        rule(is("top-bar"), "-fx-background-color: -section; -fx-border-color: transparent transparent -line transparent; -fx-padding: 12 24 12 24;");
        rule(is("nav-bar"), "-fx-background-color: -canvas; -fx-padding: 10 0 14 0;");
        rule(is("nav-pill"), "-fx-background-color: -section; -fx-background-radius: 999; -fx-border-color: -line; -fx-border-radius: 999; -fx-padding: 6;");
        rule(is("nav-button"), "-fx-background-color: transparent; -fx-background-radius: 999; -fx-text-fill: -oat; -fx-font-weight: 600; "
            + "-fx-padding: 10 26 10 26; -fx-cursor: hand;");
        rule(is("nav-button", ":hover"), "-fx-background-color: -tint;");
        rule(is("nav-button", "active"), "-fx-background-color: -peach; -fx-text-fill: -espresso;");

        // Buttons
        rule(is("button"), "-fx-cursor: hand; -fx-font-weight: 600;");
        rule(is("btn-primary"), "-fx-background-color: -peach; -fx-text-fill: -espresso; -fx-background-radius: 999; -fx-font-weight: 700; -fx-padding: 12 24 12 24;");
        rule(is("btn-primary", ":hover"), "-fx-background-color: -accent-hover; -fx-effect: dropshadow(gaussian, -glow, 20, 0, 0, 6);");
        rule(is("btn-primary", ":disabled"), "-fx-opacity: 0.4;");
        rule(is("btn-ghost"), "-fx-background-color: transparent; -fx-text-fill: -peach; -fx-background-radius: 999; -fx-border-color: -ghost-line; "
            + "-fx-border-radius: 999; -fx-border-width: 1.5; -fx-padding: 10 20 10 20;");
        rule(is("btn-ghost", ":hover"), "-fx-background-color: -tint;");
        rule(is("btn-danger"), "-fx-background-color: rgba(212, 106, 85, 0.15); -fx-text-fill: -cream; -fx-background-radius: 999; "
            + "-fx-border-color: -terracotta; -fx-border-radius: 999; -fx-padding: 10 20 10 20;");
        rule(is("btn-danger", ":hover"), "-fx-background-color: rgba(212, 106, 85, 0.3);");
        rule(is("btn-danger-solid"), "-fx-background-color: #d9342b; -fx-text-fill: white; -fx-background-radius: 999; -fx-font-weight: 700; -fx-padding: 12 24 12 24;");
        rule(is("btn-danger-solid", ":hover"), "-fx-background-color: #e5473e;");
        // 44px: comfortable finger target on a touchscreen register.
        rule(is("btn-icon"), "-fx-background-color: -raised; -fx-text-fill: -peach; -fx-background-radius: 999; -fx-min-width: 44; -fx-min-height: 44; "
            + "-fx-pref-width: 44; -fx-pref-height: 44; -fx-padding: 0; -fx-font-size: 15px;");
        rule(is("btn-icon", ":hover"), "-fx-background-color: -edge;");
        rule(is("eye-toggle"), "-fx-background-color: transparent; -fx-padding: 4; -fx-cursor: hand;");

        // Chips and badges
        rule(is("chip"), "-fx-background-color: -raised; -fx-text-fill: -oat; -fx-background-radius: 999; -fx-padding: 8 18 8 18; -fx-font-weight: 600;");
        rule(is("chip", ":hover"), "-fx-background-color: -edge;");
        rule(is("chip", ":selected"), "-fx-background-color: -peach; -fx-text-fill: -espresso;");
        rule(is("chip", "active"), "-fx-background-color: -peach; -fx-text-fill: -espresso;");
        rule(is("badge"), "-fx-background-color: -raised; -fx-text-fill: -oat; -fx-background-radius: 999; -fx-padding: 4 10 4 10; -fx-font-size: 11px; -fx-font-weight: 700;");
        rule(is("badge-peach"), "-fx-background-color: -peach; -fx-text-fill: -espresso;");
        rule(is("badge-sage"), "-fx-background-color: rgba(143, 169, 143, 0.18); -fx-text-fill: -sage;");
        rule(is("badge-amber"), "-fx-background-color: rgba(224, 163, 92, 0.18); -fx-text-fill: -amber;");
        rule(is("badge-danger"), "-fx-background-color: rgba(212, 106, 85, 0.18); -fx-text-fill: -terracotta;");

        // Text inputs
        String input = "-fx-background-color: -canvas; -fx-background-radius: 999; -fx-border-color: -edge; -fx-border-radius: 999; -fx-text-fill: -cream; "
            + "-fx-prompt-text-fill: -muted; -fx-padding: 10 16 10 16; -fx-highlight-fill: -tan; -fx-highlight-text-fill: -espresso;";
        for (String type : new String[]{"text-field", "text-area", "combo-box"}){
            rule(is(type), input);
            rule(is(type, ":focused"), "-fx-border-color: -tan;");
        }
        rule(is("text-field", "invalid"), "-fx-border-color: -terracotta;");
        rule(is("text-area"), "-fx-background-radius: 20; -fx-border-radius: 20; -fx-padding: 6;");
        rule(is("content"), inside(is("text-area")), "-fx-background-color: transparent;");

        // Drop-downs
        rule(is("combo-box"), "-fx-padding: 4 8 4 8;");
        rule(is("list-cell"), inside(is("combo-box")), "-fx-text-fill: -cream; -fx-background-color: transparent;");
        rule(is("arrow"), inside(is("combo-box")), "-fx-background-color: -peach;");
        rule(is("arrow-button"), inside(is("combo-box")), "-fx-background-color: transparent;");
        rule(is("list-view", "@popup"), "-fx-background-color: -card; -fx-background-radius: 12;");
        rule(is("list-cell", "@popup"), "-fx-background-color: -card; -fx-text-fill: -cream; -fx-padding: 8 14 8 14;");
        rule(is("list-cell", "@popup", ":hover"), "-fx-background-color: -raised;");
        rule(is("list-cell", "@popup", ":selected"), "-fx-background-color: -raised;");

        // Date picker and its calendar pop-up
        rule(is("date-picker"), "-fx-background-color: -canvas; -fx-background-radius: 999; -fx-border-color: -edge; -fx-border-radius: 999; "
            + "-fx-padding: 0 10 0 0; -fx-text-inner-color: -cream; -fx-min-height: 42; -fx-pref-height: 42;");
        rule(is("text-field"), inside(is("date-picker")), "-fx-background-color: transparent; -fx-border-color: transparent; -fx-text-fill: -cream; -fx-padding: 0 4 0 16;");
        rule(is("arrow-button"), inside(is("date-picker")), "-fx-background-color: transparent;");
        rule(is("arrow"), inside(is("date-picker")), "-fx-background-color: -peach;");
        rule(is("date-picker-popup"), "-fx-background-color: -card; -fx-background-radius: 16; -fx-border-color: -edge; -fx-border-radius: 16; "
            + "-fx-padding: 10; -fx-effect: dropshadow(gaussian, rgba(0, 0, 0, 0.6), 24, 0, 0, 8);");
        rule(is("month-year-pane"), "-fx-background-color: transparent; -fx-padding: 4 4 10 4;");
        rule(is("label"), inside(is("month-year-pane")), "-fx-text-fill: -cream; -fx-font-size: 14px; -fx-font-weight: 700;");
        rule(is("left-button"), inside(is("spinner")), "-fx-background-color: transparent; -fx-cursor: hand;");
        rule(is("right-button"), inside(is("spinner")), "-fx-background-color: transparent; -fx-cursor: hand;");
        rule(is("left-arrow"), inside(is("spinner")), "-fx-background-color: -peach;");
        rule(is("right-arrow"), inside(is("spinner")), "-fx-background-color: -peach;");
        rule(is("calendar-grid"), "-fx-background-color: transparent; -fx-hgap: 2; -fx-vgap: 2;");
        rule(is("date-cell"), inside(is("date-picker-popup")), "-fx-background-color: transparent; -fx-background-radius: 999; -fx-border-color: transparent; "
            + "-fx-text-fill: -cream; -fx-padding: 7 6 7 6; -fx-alignment: center; -fx-opacity: 1; -fx-min-width: 38;");
        rule(is("day-name-cell"), inside(is("date-picker-popup")), "-fx-text-fill: -muted; -fx-font-size: 11px; -fx-font-weight: 700; -fx-padding: 4 0 4 0;");
        rule(is("day-cell"), inside(is("date-picker-popup")), "-fx-cursor: hand;");
        rule(is("day-cell", ":hover"), inside(is("date-picker-popup")), "-fx-background-color: -edge;");
        rule(is("day-cell", ":focused"), inside(is("date-picker-popup")), "-fx-background-color: -edge;");
        rule(is("previous-month"), inside(is("date-picker-popup")), "-fx-text-fill: -faded;");
        rule(is("next-month"), inside(is("date-picker-popup")), "-fx-text-fill: -faded;");
        rule(is("today"), inside(is("date-picker-popup")), "-fx-border-color: -tan; -fx-border-radius: 999; -fx-font-weight: 700;");
        rule(is("day-cell", "selected"), inside(is("date-picker-popup")), "-fx-background-color: -peach; -fx-text-fill: -espresso; -fx-font-weight: 700;");

        // Check boxes and switches
        rule(is("check-box"), "-fx-text-fill: -oat;");
        rule(is("box"), inside(is("check-box")), "-fx-background-color: -canvas; -fx-border-color: -edge; -fx-border-radius: 6; -fx-background-radius: 6;");
        rule(is("box"), inside(is("check-box", ":selected")), "-fx-background-color: -peach; -fx-border-color: -peach;");
        rule(is("mark"), inside(is("check-box", ":selected")), "-fx-background-color: -espresso;");
        rule(is("switch"), "-fx-background-color: -edge; -fx-background-radius: 999; -fx-min-width: 52; -fx-pref-width: 52; -fx-max-width: 52; "
            + "-fx-min-height: 28; -fx-pref-height: 28; -fx-padding: 0 4 0 4; -fx-alignment: center-left;");
        rule(is("switch", ":selected"), "-fx-background-color: -peach; -fx-alignment: center-right;");
        rule(is("knob"), inside(is("switch")), "-fx-fill: -muted;");
        rule(is("knob"), inside(is("switch", ":selected")), "-fx-fill: -espresso;");

        // Lists and cards
        rule(is("product-card"), "-fx-background-color: -card; -fx-background-radius: 24; -fx-border-color: -line; -fx-border-radius: 24; -fx-padding: 12;");
        rule(is("product-card", ":hover"), "-fx-border-color: -tan;");
        rule(is("product-card", "unavailable"), "-fx-opacity: 0.45;");
        rule(is("table-row"), "-fx-background-color: transparent; -fx-background-radius: 16; -fx-padding: 10 12 10 12;");
        rule(is("table-row", ":hover"), "-fx-background-color: -tint;");
        rule(is("list-row"), "-fx-background-color: -raised; -fx-background-radius: 18; -fx-padding: 12 16 12 16;");
        rule(is("list-row", ":hover"), "-fx-background-color: -edge;");
        rule(is("list-row", "active"), "-fx-background-color: -edge; -fx-border-color: -tan; -fx-border-radius: 18;");
        rule(is("select-card"), "-fx-background-color: -raised; -fx-background-radius: 20; -fx-border-color: transparent; -fx-border-width: 2; "
            + "-fx-border-radius: 20; -fx-padding: 18; -fx-cursor: hand;");
        rule(is("select-card", ":hover"), "-fx-background-color: -edge;");
        rule(is("select-card", ":focused"), "-fx-border-color: -ghost-line;");
        rule(is("select-card", "selected"), "-fx-border-color: -peach;");
        rule(is("select-card", ":disabled"), "-fx-opacity: 0.45;");
        rule(is("check-dot"), "-fx-background-color: transparent; -fx-border-color: -muted; -fx-border-width: 2; -fx-border-radius: 999; "
            + "-fx-background-radius: 999; -fx-min-width: 22; -fx-min-height: 22; -fx-max-width: 22; -fx-max-height: 22;");
        rule(is("check-dot"), inside(is("selected")), "-fx-background-color: -peach; -fx-border-color: -peach;");

        // Round icon holders
        rule(is("stat-icon"), "-fx-background-color: -raised; -fx-background-radius: 999; -fx-min-width: 44; -fx-min-height: 44; "
            + "-fx-max-width: 44; -fx-max-height: 44; -fx-alignment: center;");
        rule(is("modal-icon"), "-fx-background-color: -raised; -fx-background-radius: 999; -fx-min-width: 56; -fx-min-height: 56; -fx-max-width: 56; "
            + "-fx-max-height: 56; -fx-font-size: 22px; -fx-alignment: center; -fx-text-fill: -peach;");
        rule(is("modal-icon", "danger"), "-fx-background-color: rgba(212, 106, 85, 0.18); -fx-text-fill: -terracotta; -fx-border-color: -terracotta; -fx-border-radius: 999;");

        // Number keypad
        for (String key : new String[]{"key", "key-alt"}){
            rule(is(key), "-fx-background-color: -raised; -fx-background-radius: 18; -fx-font-size: 22px; -fx-font-weight: 700; -fx-text-fill: -cream;");
        }
        rule(is("key-alt"), "-fx-text-fill: -peach; -fx-font-size: 16px;");
        for (String key : new String[]{"key", "key-alt"}){
            rule(is(key, ":hover"), "-fx-background-color: -edge;");
            rule(is(key, ":pressed"), "-fx-background-color: -tan; -fx-text-fill: -espresso;");
        }

        // First-time setup
        rule(is("setup-sidebar"), "-fx-background-color: -section; -fx-border-color: transparent -line transparent transparent;");
        rule(is("setup-step"), "-fx-background-radius: 14; -fx-padding: 10 12 10 12;");
        rule(is("setup-step", "active"), "-fx-background-color: -raised;");
        rule(is("step-num"), "-fx-background-color: -raised; -fx-background-radius: 999; -fx-min-width: 30; -fx-min-height: 30; -fx-max-width: 30; "
            + "-fx-max-height: 30; -fx-alignment: center; -fx-font-weight: 700; -fx-text-fill: -oat;");
        rule(is("step-num"), inside(is("setup-step", "active")), "-fx-background-color: -peach; -fx-text-fill: -espresso;");
        rule(is("step-num"), inside(is("setup-step", "done")), "-fx-text-fill: -sage;");

        // Icon colours depend on what they sit in (the closest match below wins because it comes later).
        rule(is("icon"), "-fx-fill: -peach;");
        rule(is("icon"), inside(is("muted")), "-fx-fill: -muted;");
        rule(is("icon"), inside(is("chip")), "-fx-fill: -oat;");
        rule(is("icon"), inside(is("nav-button")), "-fx-fill: -oat;");
        rule(is("icon"), inside(is("btn-danger")), "-fx-fill: -cream;");
        rule(is("icon"), inside(is("btn-danger-solid")), "-fx-fill: -cream;");
        rule(is("icon"), inside(is("badge-amber")), "-fx-fill: -amber;");
        rule(is("icon"), inside(is("stat-icon", "sage")), "-fx-fill: -sage;");
        rule(is("icon"), inside(is("stat-icon", "danger")), "-fx-fill: -terracotta;");
        rule(is("icon"), inside(is("stat-icon", "amber")), "-fx-fill: -amber;");
        rule(is("icon"), inside(is("modal-icon")), "-fx-fill: -peach;");
        rule(is("icon"), inside(is("modal-icon", "danger")), "-fx-fill: -terracotta;");
        rule(is("icon"), inside(is("product-art")), "-fx-fill: -tan; -fx-opacity: 0.7;");
        rule(is("icon"), inside(is("empty-art")), "-fx-fill: -edge;");
        rule(is("icon"), inside(is("eye-toggle")), "-fx-fill: -muted;");
        rule(is("icon"), inside(is("eye-toggle", ":hover")), "-fx-fill: -cream;");
        for (String dark : new String[]{"btn-primary", "badge-peach"}){
            rule(is("icon"), inside(is(dark)), "-fx-fill: -espresso;");
        }
        rule(is("icon"), inside(is("nav-button", "active")), "-fx-fill: -espresso;");
        rule(is("icon"), inside(is("chip", ":selected")), "-fx-fill: -espresso;");
        rule(is("icon"), inside(is("chip", "active")), "-fx-fill: -espresso;");
    }

    /** Declarations for a window's root: the theme's colour variables plus the app-wide defaults. */
    private static String rootStyle(Scene scene){
        String css = theme.css()
            + "-fx-font-family: \"Plus Jakarta Sans\", \"Segoe UI\", sans-serif; -fx-font-size: 14px; -fx-text-fill: -cream; "
            + "-fx-base: -raised; -fx-accent: -tan; -fx-focus-color: -tan; -fx-faint-focus-color: -tint-strong; "
            + "-fx-control-inner-background: -raised; -fx-text-base-color: -cream; -fx-text-background-color: -cream; -fx-prompt-text-fill: -muted; ";
        // Pop-ups (drop-downs, calendar, tooltips) stay see-through around their content.
        boolean popup = scene.getWindow() instanceof PopupWindow;
        return popup ? css : css + "-fx-background-color: -canvas; ";
    }

    public static Theme getTheme(){
        return theme;
    }

    /** Switches every open window to the theme. */
    public static void setTheme(Theme newTheme){
        theme = newTheme;
        for (Window w : Window.getWindows()){
            if (w.getScene() != null && w.getScene().getRoot() != null) restyleTree(w.getScene().getRoot());
        }
    }

    /** Call once at start-up: styles every window that opens from now on, including dialogs and pop-ups. */
    public static void watchWindows(){
        for (Window w : Window.getWindows()){
            watch(w);
        }
        Window.getWindows().addListener((ListChangeListener<Window>) change -> {
            while (change.next()){
                for (Window w : change.getAddedSubList()){
                    watch(w);
                }
            }
        });
    }

    private static void watch(Window window){
        if (window.getScene() != null) install(window.getScene());
        window.sceneProperty().addListener((obs, old, now) -> {
            if (now != null) install(now);
        });
    }

    public static void install(Scene scene){
        if (scene.getProperties().containsKey(WATCHED)) return;
        scene.getProperties().put(WATCHED, true);
        attach(scene.getRoot());
        scene.rootProperty().addListener((obs, old, now) -> attach(now));
        // A scene can be built before its window exists; restyle once it is shown so pop-up checks see the window.
        scene.windowProperty().addListener((obs, old, now) -> {
            if (scene.getRoot() != null) restyleTree(scene.getRoot());
        });
    }

    /** Styles a node and its children, and keeps them styled as they change or new children arrive. */
    private static void attach(Node node){
        if (node == null) return;
        if (!node.getProperties().containsKey(OWN)) {
            // Whatever inline style the code gave the node itself is kept and always wins over the rules.
            node.getProperties().put(OWN, node.getStyle() == null ? "" : node.getStyle());
            node.styleProperty().addListener((obs, old, now) -> {
                if (Boolean.TRUE.equals(node.getProperties().get(APPLYING))) return;
                node.getProperties().put(OWN, now == null ? "" : now);
                apply(node);
            });
            node.getStyleClass().addListener((ListChangeListener<String>) change -> changed(node));
            node.getPseudoClassStates().addListener((SetChangeListener<PseudoClass>) change -> changed(node));
            if (node instanceof Parent parent) {
                parent.getChildrenUnmodifiable().addListener((ListChangeListener<Node>) change -> {
                    while (change.next()){
                        for (Node added : change.getAddedSubList()){
                            attach(added);
                        }
                    }
                });
            }
        }
        apply(node);
        if (node instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()){
                attach(child);
            }
        }
    }

    /** A node's classes or state changed: restyle it, and its children too if some rule looks at it as an ancestor. */
    private static void changed(Node node){
        for (String c : node.getStyleClass()){
            if (ANCESTOR_CLASSES.contains(c)) {
                restyleTree(node);
                return;
            }
        }
        apply(node);
    }

    private static void restyleTree(Node node){
        apply(node);
        if (node instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()){
                restyleTree(child);
            }
        }
    }

    private static void apply(Node node){
        Object own = node.getProperties().get(OWN);
        if (own == null) return; // not attached yet
        StringBuilder css = new StringBuilder();
        Scene scene = node.getScene();
        if (scene != null && scene.getRoot() == node) css.append(rootStyle(scene));
        for (Rule rule : RULES){
            if (rule.self().test(node) && (rule.inside() == null || hasAncestor(node, rule.inside()))) {
                css.append(rule.css()).append(' ');
            }
        }
        css.append(own);
        String style = css.toString();
        if (style.equals(node.getStyle())) return;
        node.getProperties().put(APPLYING, true);
        try {
            node.setStyle(style);
        } finally {
            node.getProperties().remove(APPLYING);
        }
    }

    private static boolean hasAncestor(Node node, Cond cond){
        for (Parent p = node.getParent(); p != null; p = p.getParent()){
            if (cond.test(p)) return true;
        }
        return false;
    }
}
