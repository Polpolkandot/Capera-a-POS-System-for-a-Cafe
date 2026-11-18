package Admin;

import History.HistoryScreen.Order;
import History.HistoryScreen.OrderStore;
import History.HistoryScreen.Shift;
import Login.LogInScreen.Account;
import Inventory.InventoryScreen.InventoryStore.ImportResult;
import Main.POSCAFE.Modal;
import Main.POSCAFE.Settings;
import Main.POSCAFE.Theme;
import Main.POSCAFE.UI;
import Main.POSCAFE;
import Setup.SetupScreen;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.print.Printer;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

/** Admin only: business details, look, printer, data import/export and backups. */
public class SettingsScreen extends Main.POSCAFE.Screen {
    @Override
    public String getTitle(){
        return "Settings";
    }


    public SettingsScreen(POSCAFE app){
        super(app);
        VBox header = new VBox(4,
            UI.label("CONFIGURATION", "eyebrow"),
            UI.label("Settings", "display"),
            UI.label("Your business, the look of the system, and your data", "muted"));
        // Both columns stretch to the same height: System Info (left) and the printer box (right) take up the slack.
        VBox info = buildSystemInfo();
        VBox.setVgrow(info, Priority.ALWAYS);
        VBox left = new VBox(20, buildBusiness(), buildTheme(), info);
        HBox.setHgrow(left, Priority.ALWAYS);
        VBox printer = printerCard(app, app::showSettingsScreen);
        VBox.setVgrow(printer, Priority.ALWAYS);
        VBox right = new VBox(20, buildData(), printer);
        right.setPrefWidth(420);
        right.setMinWidth(360);

        VBox content = new VBox(24, header, new HBox(20, left, right));
        content.setPadding(new Insets(24));
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        root.getChildren().add(scroll);
    }

    public static VBox section(String eyebrow, String title, String subtitle){
        VBox box = new VBox(14, UI.label(eyebrow, "eyebrow"), new VBox(2, UI.label(title, "headline"), UI.label(subtitle, "muted", "small")));
        box.getStyleClass().add("section");
        box.setPadding(new Insets(22));
        return box;
    }

    private VBox buildBusiness(){
        VBox box = section("BUSINESS", "Name & Logo", "Shown on the sign-in screen, the top bar and every receipt.");
        Label message = new Label();
        message.setWrapText(true);
        box.getChildren().addAll(businessForm(app, message), message);
        return box;
    }

    /** Business name + logo controls. Shared with first-time setup; changes save immediately. */
    public static VBox businessForm(POSCAFE app, Label message){
        Settings settings = app.getSettings();
        TextField name = new TextField(settings.getBusinessName());
        name.setPromptText("e.g. Kape ni Juan");
        Button saveName = UI.button("check_circle", "Save", "btn-ghost", () -> {});
        saveName.setOnAction(e -> {
            String error = settings.setBusinessName(name.getText());
            say(message, error == null ? "Business name saved." : error, error == null);
            if (error == null) app.refreshBranding();
        });
        name.setOnAction(e -> saveName.fire());
        HBox.setHgrow(name, Priority.ALWAYS);

        StackPane logoHolder = new StackPane(app.logoView(72));
        Runnable showLogo = () -> logoHolder.getChildren().setAll(app.logoView(72));
        Button choose = UI.button("edit", "Choose Logo…", "btn-ghost", () -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Choose your logo");
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg", "*.gif"));
            File file = chooser.showOpenDialog(app.getStage());
            if (file == null) return;
            try {
                settings.setLogo(file.toPath());
                showLogo.run();
                app.refreshBranding();
                say(message, "Logo updated.", true);
            } catch (IllegalArgumentException | UncheckedIOException ex) {
                say(message, ex.getMessage(), false);
            }
        });
        Button reset = UI.button("Use Default", "btn-ghost", () -> {
            settings.clearLogo();
            showLogo.run();
            app.refreshBranding();
            say(message, "Back to the default logo.", true);
        });
        VBox logoText = new VBox(4, UI.label("Logo", "field-label"), UI.label("Square PNG or JPG works best. It is shown in a circle.", "muted", "small"), UI.row(8, choose, reset));
        return new VBox(16, UI.field("Business name", UI.row(8, name, saveName)), UI.row(16, logoHolder, logoText));
    }

    private VBox buildTheme(){
        VBox box = section("APPEARANCE", "Theme", "Applies to every screen and every account right away.");
        box.getChildren().add(themePicker(app, t -> {}));
        return box;
    }

    /** One row of four compact theme cards, each with a tiny mock-up of the app. Picking one switches the whole app immediately. */
    public static GridPane themePicker(POSCAFE app, Consumer<Theme> onPick){
        GridPane grid = new GridPane();
        grid.setHgap(12);
        Theme[] themes = Theme.values();
        for (int i = 0; i < themes.length; i++){
            ColumnConstraints quarter = new ColumnConstraints();
            quarter.setPercentWidth(100.0 / themes.length);
            grid.getColumnConstraints().add(quarter);
        }
        UI.CardGroup group = new UI.CardGroup();
        for (int i = 0; i < themes.length; i++){
            Theme theme = themes[i];
            Region dot = new Region();
            dot.getStyleClass().add("check-dot");
            // Name only, so the card stays short; the description is in the tooltip and for screen readers.
            VBox card = new VBox(8, mockup(theme), UI.row(8, dot, UI.label(theme.getLabel(), "body-bold")));
            javafx.scene.control.Tooltip.install(card, new javafx.scene.control.Tooltip(theme.getDescription()));
            card.setPadding(new Insets(10));
            card.setMaxWidth(Double.MAX_VALUE);
            card.setAccessibleText(theme.getLabel() + " theme. " + theme.getDescription());
            group.add(card, () -> {
                app.setTheme(theme);
                onPick.accept(theme);
            });
            if (app.getSettings().getTheme() == theme) group.select(card);
            grid.add(card, i, 0);
        }
        return grid;
    }

    /** A tiny drawing of the POS (top bar, product tiles, order panel, nav) in the theme's own colours. */
    private static VBox mockup(Theme t){
        HBox top = new HBox(5, block(t.accent, 9, 9, 999, 1), block(t.text, 34, 5, 3, 0.85), UI.spacer(), block(t.text, 16, 5, 3, 0.35));
        top.setAlignment(Pos.CENTER_LEFT);
        top.setPadding(new Insets(5));
        top.setStyle(bg(t.card, 6));

        HBox tiles = new HBox(4);
        for (int i = 0; i < 3; i++){
            Region art = block(t.accent, 0, 14, 4, 0.22);
            art.setMaxWidth(Double.MAX_VALUE);
            VBox tile = new VBox(3, art, block(t.text, 18, 4, 2, 0.8), UI.row(2, block(t.accent, 12, 4, 2, 1), UI.spacer(), block(t.accent, 8, 6, 999, 1)));
            tile.setPadding(new Insets(4));
            tile.setStyle(bg(t.card, 5));
            tile.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(tile, Priority.ALWAYS);
            tiles.getChildren().add(tile);
        }
        Region pay = block(t.accent, 0, 7, 999, 1);
        pay.setMaxWidth(Double.MAX_VALUE);
        VBox order = new VBox(3, block(t.text, 22, 4, 2, 0.85), block(t.text, 16, 3, 2, 0.35), UI.spacer(), pay);
        order.setPadding(new Insets(4));
        order.setStyle(bg(t.card, 5));
        order.setPrefWidth(36);
        order.setMinWidth(30);
        HBox body = new HBox(4, tiles, order);
        HBox.setHgrow(tiles, Priority.ALWAYS);

        HBox nav = new HBox(4, block(t.accent, 12, 5, 999, 1), block(t.text, 8, 3, 2, 0.4), block(t.text, 8, 3, 2, 0.4));
        nav.setAlignment(Pos.CENTER);
        nav.setPadding(new Insets(3, 5, 3, 5));
        nav.setStyle(bg(t.card, 999));
        nav.setMaxWidth(Region.USE_PREF_SIZE);
        HBox navRow = new HBox(nav);
        navRow.setAlignment(Pos.CENTER);

        VBox frame = new VBox(4, top, body, navRow);
        frame.setPadding(new Insets(6));
        frame.setStyle(bg(t.background, 10) + "-fx-border-color: rgba(128,128,128,0.25); -fx-border-radius: 10;");
        return frame;
    }

    private static String bg(String color, double radius){
        return "-fx-background-color: " + color + "; -fx-background-radius: " + radius + ";";
    }

    /** A plain rounded bar (width 0 = stretch). */
    private static Region block(String color, double w, double h, double radius, double opacity){
        Region r = new Region();
        if (w > 0) r.setMinWidth(w);
        r.setPrefSize(w, h);
        r.setMinHeight(h);
        r.setMaxHeight(h);
        if (w > 0) r.setMaxWidth(w);
        r.setStyle(bg(color, radius));
        r.setOpacity(opacity);
        return r;
    }

    private VBox buildData(){
        VBox box = section("DATA", "Import, Export & Backup", "Everything is stored as CSV files in the data/ folder.");
        Label message = new Label();
        message.setWrapText(true);

        Button exportOrders = UI.button("download", "Export All Orders (CSV)", "btn-ghost", () -> {
            File target = saveDialog("Export all orders", "capera-all-orders.csv", "CSV files", "*.csv");
            if (target == null) return;
            run(message, "Exported " + app.getOrders().all().size() + " orders.", () -> OrderStore.exportTo(target.toPath(), app.getOrders().all()));
        });
        Button exportProducts = UI.button("download", "Export Products (CSV)", "btn-ghost", () -> {
            File target = saveDialog("Export products", "capera-products.csv", "CSV files", "*.csv");
            if (target == null) return;
            run(message, "Exported " + app.getInventory().all().size() + " products.", () -> app.getInventory().exportTo(target.toPath()));
        });
        Button importProducts = UI.button("add", "Import Products (CSV)", "btn-ghost", this::importProducts);
        Button backup = UI.button("download", "Back Up All Data (ZIP)", "btn-primary", () -> {
            File target = saveDialog("Back up data", "capera-backup-" + LocalDate.now() + ".zip", "ZIP archives", "*.zip");
            if (target == null) return;
            run(message, "Backup saved to " + target.getName() + ".", () -> backupTo(app.getSettings().getDataDir(), target.toPath()));
        });
        for (Button b : new Button[]{exportOrders, exportProducts, importProducts, backup}) b.setMaxWidth(Double.MAX_VALUE);

        box.getChildren().addAll(backup, exportOrders, exportProducts, importProducts,
            wrapped("Import uses the same columns as Export Products. Matching SKUs are updated, new SKUs are added, and unknown categories are created.", "muted", "small"),
            message);
        return box;
    }

    private void importProducts(){
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Import products");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV files", "*.csv"));
        File source = chooser.showOpenDialog(app.getStage());
        if (source == null) return;
        ImportResult result;
        try {
            result = app.getInventory().importFrom(source.toPath());
        } catch (UncheckedIOException ex) {
            Modal.error(app, "Import failed", "Could not read " + source.getName() + ".");
            return;
        }
        VBox body = new VBox(16);
        Modal modal = new Modal(app, body, 480);
        VBox details = new VBox(6, UI.pair("Added", String.valueOf(result.added()), "oat"), UI.pair("Updated", String.valueOf(result.updated()), "oat"),
            UI.pair("Skipped (errors)", String.valueOf(result.errors().size()), result.errors().isEmpty() ? "muted" : "danger"));
        List<String> shown = result.errors().subList(0, Math.min(8, result.errors().size()));
        for (String e : shown) details.getChildren().add(wrapped(e, "danger", "small"));
        if (result.errors().size() > shown.size()) details.getChildren().add(UI.label("…and " + (result.errors().size() - shown.size()) + " more", "muted", "small"));
        details.getStyleClass().add("inset");
        details.setPadding(new Insets(16));
        Button ok = UI.button("OK", "btn-primary", () -> modal.close(true));
        ok.setDefaultButton(true);
        body.getChildren().addAll(Modal.header("check_circle", "Import finished", source.getName(), !result.errors().isEmpty()), details, Modal.buttons(ok));
        modal.showAndWait();
    }

    /** Zips every file in the data folder (not subfolders) into target. */
    public static void backupTo(Path dataDir, Path target){
        try (OutputStream out = Files.newOutputStream(target); ZipOutputStream zip = new ZipOutputStream(out);
             Stream<Path> files = Files.list(dataDir)) {
            for (Path file : (Iterable<Path>) files.filter(Files::isRegularFile).sorted()::iterator){
                zip.putNextEntry(new ZipEntry("data/" + file.getFileName()));
                Files.copy(file, zip);
                zip.closeEntry();
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot write backup", e);
        }
    }

    /** Default-printer status. Shared with the staff More screen; recheck rebuilds the calling screen. */
    public static VBox printerCard(POSCAFE app, Runnable recheck){
        Printer printer = Printer.getDefaultPrinter();
        int installed = Printer.getAllPrinters().size();
        Label status = printer != null ? UI.label("Ready", "badge", "badge-sage") : UI.label("Not connected", "badge", "badge-danger");
        String detail = printer != null
            ? "Default printer • " + installed + " printer" + (installed == 1 ? "" : "s") + " installed"
            : installed > 0 ? installed + " printer(s) installed, but none is set as default" : "Connect a printer and set it as the system default";
        VBox box = section("RECEIPT PRINTER", printer != null ? printer.getName() : "No printer found", detail);
        box.getChildren().addAll(UI.row(12, status, UI.spacer(), UI.button("refresh", "Check again", "btn-ghost", recheck)),
            wrapped("Receipts and shift reports go to this computer's default printer. To use another printer, make it the default "
                + "in the computer's printer settings, then press Check again.", "muted", "small"));
        return box;
    }

    /** Version, where the data lives, and a count of everything in it. Fills the bottom of the left column. */
    private VBox buildSystemInfo(){
        Button guide = UI.button("receipt_long", "Quick Guide", "btn-ghost", () -> SetupScreen.showGuide(app));
        Button rerun = UI.button("refresh", "Run Setup Again", "btn-ghost", () -> {
            if (confirm("Run setup again?", "You will be signed out. Nothing is deleted unless you choose to start with an empty menu.")) app.showSetup();
        });
        VBox titles = new VBox(2, UI.label("System Info", "headline"), UI.label("Read live from this computer", "muted", "small"));
        HBox head = UI.row(12, titles, UI.spacer(), guide, rerun);

        List<Account> accounts = app.getAccounts().all();
        long admins = accounts.stream().filter(Account::isAdmin).count();
        List<Order> orders = app.getOrders().all();
        long voided = orders.stream().filter(Order::isVoided).count();
        List<Order> today = app.getOrders().between(LocalDate.now(), LocalDate.now());
        int closedShifts = app.getShifts().all().size() - (app.getShifts().current() == null ? 0 : 1);
        Shift open = app.getShifts().current();
        Path dataDir = app.getSettings().getDataDir();
        String java = System.getProperty("java.version");
        String javafx = System.getProperty("javafx.runtime.version", "21");

        VBox data = tile("inventory_2", "DATA", dataDir.getFileName() + "/ folder",
            plural(orders.size(), "order", "orders") + " (" + voided + " voided) \u2022 " + plural(closedShifts, "closed shift", "closed shifts")
);
        Tooltip.install(data, new Tooltip(dataDir.toAbsolutePath().toString()));
        VBox[] cards = {
            tile("point_of_sale", "VERSION", "CaPera POS v2.4.0", "Java " + java + " \u2022 JavaFX " + javafx),
            data,
            tile("person_add", "PEOPLE & MENU", plural(accounts.size(), "account", "accounts") + " \u2022 " + plural(app.getInventory().all().size(), "product", "products"),
                admins + " admin, " + (accounts.size() - admins) + " staff \u2022 " + plural(app.getInventory().getCategories().all().size(), "category", "categories")),
            tile("sell", "TODAY", Order.peso(OrderStore.sales(today)) + " sales",
                plural(today.size(), "order", "orders") + " \u2022 " + (open == null ? "no shift open" : open.getId() + " open since "
                    + open.getOpenedAt().format(DateTimeFormatter.ofPattern("h:mm a")))),
        };
        // One row of four, so the panel fits the space under the theme cards without making the page scroll.
        GridPane tiles = new GridPane();
        tiles.setHgap(12);
        for (int i = 0; i < cards.length; i++){
            ColumnConstraints quarter = new ColumnConstraints();
            quarter.setPercentWidth(100.0 / cards.length);
            tiles.getColumnConstraints().add(quarter);
            tiles.add(cards[i], i, 0);
        }
        javafx.scene.layout.RowConstraints grow = new javafx.scene.layout.RowConstraints();
        grow.setVgrow(Priority.ALWAYS); // tiles stretch when the panel is given extra height
        tiles.getRowConstraints().add(grow);
        VBox.setVgrow(tiles, Priority.ALWAYS);

        VBox box = new VBox(14, head, tiles);
        box.getStyleClass().add("section");
        box.setPadding(new Insets(18, 22, 18, 22));
        return box;
    }

    public static VBox tile(String icon, String eyebrow, String value, String detail){
        Label big = UI.label(value, "title");
        big.setWrapText(true);
        Label small = UI.label(detail, "muted", "small");
        small.setWrapText(true);
        VBox tile = new VBox(6, UI.row(8, UI.icon(icon, 16), UI.label(eyebrow, "eyebrow")), big, small);
        tile.getStyleClass().add("info-card");
        tile.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        return tile;
    }

    public static String plural(int n, String one, String many){
        return n + " " + (n == 1 ? one : many);
    }

    private boolean confirm(String title, String text){
        VBox body = new VBox(18);
        Modal modal = new Modal(app, body, 420);
        Button cancel = UI.button("Cancel", "btn-ghost", () -> modal.close(false));
        Button ok = UI.button("Continue", "btn-primary", () -> modal.close(true));
        body.getChildren().addAll(Modal.header("warning", title, null, false), wrapped(text, "oat"), Modal.buttons(cancel, ok));
        return modal.showAndWait();
    }

    private File saveDialog(String title, String name, String filterName, String pattern){
        FileChooser chooser = new FileChooser();
        chooser.setTitle(title);
        chooser.setInitialFileName(name);
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(filterName, pattern));
        return chooser.showSaveDialog(app.getStage());
    }

    private static void run(Label message, String success, Runnable action){
        try {
            action.run();
            say(message, success, true);
        } catch (UncheckedIOException ex) {
            say(message, "Failed: " + (ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage()), false);
        }
    }

    private static void say(Label message, String text, boolean success){
        message.setText(text);
        message.getStyleClass().setAll("label", "small", success ? "sage" : "danger");
    }

    private static Label wrapped(String text, String... styles){
        Label l = UI.label(text, styles);
        l.setWrapText(true);
        return l;
    }
}
