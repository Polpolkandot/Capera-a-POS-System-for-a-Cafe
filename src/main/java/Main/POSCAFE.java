package Main;

import Checkout.CheckoutScreen;
import History.HistoryScreen.OrderStore;
import History.HistoryScreen.ShiftStore;
import History.HistoryScreen;
import Inventory.InventoryScreen.InventoryStore;
import Inventory.InventoryScreen.OptionStore;
import Inventory.InventoryScreen;
import Login.LogInScreen.Account;
import Login.LogInScreen.AccountStore;
import Login.LogInScreen.ResetRequestStore;
import Inventory.InventoryScreen.ProductImages;
import More.MoreScreen;
import Login.LogInScreen;
import Menu.MenuScreen;
import Admin.AccountsScreen;
import Inventory.InventoryScreen.CategoryStore;
import Admin.SettingsScreen;
import Setup.SetupScreen;
import Reports.ReportsScreen;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Collection;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javafx.application.Application;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.KeyCode;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.SVGPath;
import javafx.scene.text.Font;
import javafx.scene.transform.Scale;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

public class POSCAFE extends Application {

    private Stage stage;
    private Scene scene;
    private BorderPane shell;
    private Region dim;
    private HBox topBar;
    private HBox navBar;
    private Button posBtn, inventoryBtn, historyBtn, reportsBtn, accountsBtn, settingsBtn, moreBtn;
    private Settings settings;

    private AccountStore accounts;
    private ResetRequestStore resetRequests;
    private InventoryStore inventory;
    private OptionStore options;
    private OrderStore orders;
    private ShiftStore shifts;
    private Account currentUser;

    public abstract static class Screen {
        protected final Pane root;
        protected final POSCAFE app;

        protected Screen(POSCAFE app){
            this(app, new VBox());
        }

        protected Screen(POSCAFE app, Pane root){
            this.app = app;
            this.root = root;
        }

        public abstract String getTitle();

        public Pane getView(){
            return root;
        }
    }

    public interface Priced {
        BigDecimal getLineTotal();

        static BigDecimal sum(Collection<? extends Priced> items){
            BigDecimal total = BigDecimal.ZERO;
            for (Priced item : items){
                total = total.add(item.getLineTotal());
            }
            return total;
        }
    }

    public abstract static class CsvStore<T> {
        private final DataFile file;
        protected final List<T> items = new ArrayList<>();

        protected CsvStore(Path path){
            file = new DataFile(path);
        }

        protected abstract T fromRow(String[] row);

        protected abstract String[] toRow(T item);

        protected boolean exists(){
            return file.exists();
        }

        protected void load(){
            items.clear();
            for (String[] row : file.readRows()){
                items.add(fromRow(row));
            }
        }

        public void save(){
            file.writeRows(toRows(items));
        }

        protected List<String[]> toRows(List<T> list){
            List<String[]> rows = new ArrayList<>();
            for (T item : list){
                rows.add(toRow(item));
            }
            return rows;
        }

        public List<T> all(){
            return new ArrayList<>(items);
        }
    }

    /** Flag for trying the first-time setup safely: mvn javafx:run -Djavafx.args=--preview-setup */
    public static final String PREVIEW_FLAG = "--preview-setup";
    /** Throwaway data folder used by the preview. It lives in target/, so "mvn clean" also removes it. */
    public static final Path PREVIEW_DIR = Path.of("target", "setup-preview");

    private boolean preview;

    /**
     * The folder the app reads and writes. Normally data/. With --preview-setup it is an emptied preview folder,
     * so setup runs from the start every launch and the real data/ folder is never opened.
     */
    static Path chooseDataDir(List<String> args, Path previewDir){
        if (!args.contains(PREVIEW_FLAG)) return Path.of("data");
        try {
            if (Files.exists(previewDir)) {
                try (java.util.stream.Stream<Path> files = Files.walk(previewDir)) {
                    for (Path f : (Iterable<Path>) files.sorted(java.util.Comparator.reverseOrder())::iterator){
                        Files.delete(f);
                    }
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot reset " + previewDir, e);
        }
        return previewDir;
    }

    @Override
    public void start(Stage stage) {
        this.stage = stage;
        // No parameters when the app is created directly instead of through launch().
        List<String> args = getParameters() == null ? List.of() : getParameters().getRaw();
        preview = args.contains(PREVIEW_FLAG);
        Path dataDir = chooseDataDir(args, PREVIEW_DIR);
        settings = new Settings(dataDir);
        accounts = new AccountStore(dataDir);
        resetRequests = new ResetRequestStore(dataDir);
        ProductImages.setDataDir(dataDir);
        inventory = new InventoryStore(dataDir, new CategoryStore(dataDir));
        options = new OptionStore(dataDir);
        orders = new OrderStore(dataDir, inventory);
        shifts = new ShiftStore(dataDir, orders);
        for (String weight : new String[]{"Regular", "SemiBold", "Bold", "ExtraBold"}){
            Font.loadFont(POSCAFE.class.getResourceAsStream("/fonts/PlusJakartaSans-" + weight + ".ttf"), 14);
        }
        shell = new BorderPane();
        dim = new Region();
        dim.getStyleClass().add("dim");
        dim.setVisible(false);
        scene = new Scene(new StackPane(shell, dim), 1280, 760);
        // All styling is Java: inline styles from Styles, for this window and every dialog or pop-up opened later.
        Styles.setTheme(settings.getTheme());
        Styles.watchWindows();
        Styles.install(scene);
        stage.setMinWidth(1100);
        stage.setMinHeight(700);
        stage.setScene(scene);
        if (settings.isSetupDone()) {
            showLogIn();
        } else {
            showSetup();
        }
        stage.show();
    }
    public static void main(String[] args) {
        launch(args);
    }

    private void showScreen(Screen screen, Button active){
        stage.setTitle((preview ? "[Setup preview \u2022 nothing is saved to data/] " : "") + settings.getBusinessName() + " \u2014 " + screen.getTitle());
        shell.setCenter(screen.getView());
        if (active == null){
            shell.setBottom(null);
            shell.setTop(null);
            return;
        }
        shell.setBottom(navBar);
        shell.setTop(topBar);
        for (Node b : ((HBox) navBar.getChildren().get(0)).getChildren()){
            b.getStyleClass().remove("active");
            if (b == active) b.getStyleClass().add("active");
        }
    }

    public void setDimmed(boolean dimmed){
        dim.setVisible(dimmed);
    }

    public void setTheme(Theme theme){
        settings.setTheme(theme);
        Styles.setTheme(theme);
    }

    public void showSetup(){
        currentUser = null;
        showScreen(new SetupScreen(this), null);
    }

    public void showLogIn(){
        currentUser = null;
        LogInScreen login = new LogInScreen(this);
        showScreen(login, null);
    }

    public boolean login(String username, String password){
        Account account = accounts.authenticate(username, password);
        if (account == null) return false;
        currentUser = account;
        topBar();
        navBar();
        ((Button) ((HBox) navBar.getChildren().get(0)).getChildren().get(0)).fire();
        return true;
    }

    private boolean isStaff(){
        return currentUser != null && !currentUser.isAdmin();
    }

    private boolean isAdmin(){
        return currentUser != null && currentUser.isAdmin();
    }

    public void showMenuScreen(){
        if (!isStaff()) return;
        if (shifts.current() == null && !CheckoutScreen.openShift(this)) {
            showLogIn();
            return;
        }
        CheckoutScreen checkout = new CheckoutScreen(this);
        MenuScreen menu = new MenuScreen(this, checkout);

        checkout.SetContent(menu.getView());

        showScreen(checkout, posBtn);
    }

    public void showInventoryScreen(){
        if (!isAdmin()) return;
        InventoryScreen inventory = new InventoryScreen(this);
        showScreen(inventory, inventoryBtn);
    }

    public void showHistoryScreen(){
        showHistoryScreen(LocalDate.now());
    }

    public void showHistoryScreen(LocalDate day){
        if (currentUser == null) return;
        HistoryScreen history = new HistoryScreen(this, day);
        showScreen(history, historyBtn);
    }

    public void showReportsScreen(){
        if (!isAdmin()) return;
        showScreen(new ReportsScreen(this), reportsBtn);
    }

    public void showAccountsScreen(){
        if (!isAdmin()) return;
        updateTicketCount();
        showScreen(new AccountsScreen(this), accountsBtn);
    }

    /** "Accounts (2)" while staff password-reset tickets are open. */
    private void updateTicketCount(){
        int tickets = resetRequests.all().size();
        accountsBtn.setText(tickets > 0 ? "Accounts (" + tickets + ")" : "Accounts");
    }

    public void showSettingsScreen(){
        if (!isAdmin()) return;
        showScreen(new SettingsScreen(this), settingsBtn);
    }

    public void showMoreScreen(){
        if (!isStaff()) return;
        showScreen(new MoreScreen(this), moreBtn);
    }

    /** Signed-in user changes their own password. Returns an error message, or null when changed. */
    public String changePassword(String current, String next){
        if (accounts.authenticate(currentUser.getUsername(), current) == null) return "Your current password is incorrect.";
        String error = accounts.resetPassword(currentUser.getUsername(), next);
        if (error != null) return error;
        currentUser = accounts.find(currentUser.getUsername()); // the old object still holds the old hash
        resetRequests.resolve(currentUser.getUsername());
        return null;
    }

    public Settings getSettings(){
        return settings;
    }

    /** Re-reads the business name and logo into the top bar after they change. */
    public void refreshBranding(){
        if (currentUser == null) return;
        topBar();
        shell.setTop(topBar);
    }

    public Stage getStage(){
        return stage;
    }

    public AccountStore getAccounts(){
        return accounts;
    }

    public ResetRequestStore getResetRequests(){
        return resetRequests;
    }

    public InventoryStore getInventory(){
        return inventory;
    }

    public OrderStore getOrders(){
        return orders;
    }

    public OptionStore getOptions(){
        return options;
    }

    public ShiftStore getShifts(){
        return shifts;
    }

    public Account getCurrentUser(){
        return currentUser;
    }

    /** The business logo (or the default one) as a round image. */
    public ImageView logoView(double size){
        ImageView view = new ImageView(new Image(settings.getLogoUrl(), size * 2, size * 2, true, true));
        view.setFitWidth(size);
        view.setFitHeight(size);
        view.setPreserveRatio(false);
        Rectangle clip = new Rectangle(size, size);
        clip.setArcWidth(size);
        clip.setArcHeight(size);
        view.setClip(clip);
        return view;
    }

    /** The account's profile picture as a circle, or its initials when it has none. */
    public Node avatarView(String username, double size){
        String url = settings.getAvatarUrl(username);
        if (url != null) {
            ImageView view = new ImageView(new Image(url, size * 2, size * 2, false, true));
            view.setFitWidth(size);
            view.setFitHeight(size);
            view.setClip(new Circle(size / 2, size / 2, size / 2));
            return view;
        }
        Label initials = UI.label(username.substring(0, Math.min(2, username.length())).toUpperCase(), "badge", "badge-peach");
        initials.setMinSize(size, size);
        initials.setMaxSize(size, size);
        initials.setAlignment(Pos.CENTER);
        if (size > 40) initials.setStyle("-fx-font-size: " + Math.round(size / 3) + "px;");
        return initials;
    }

    private void topBar(){
        HBox nameRow = UI.row(8, UI.label(settings.getBusinessName(), "title"), UI.label("POS", "badge"));
        VBox brandText = new VBox(1, nameRow, UI.label(currentUser.isAdmin() ? "Admin console" : "Point-of-Sale", "muted", "small"));
        HBox brand = UI.row(12, logoView(44), brandText);

        Node avatar = avatarView(currentUser.getUsername(), 36);
        Label role = UI.label(currentUser.isAdmin() ? "ADMIN" : "STAFF", "badge");
        VBox who = new VBox(2, UI.label(currentUser.getUsername(), "body-bold"), role);
        who.setAlignment(Pos.CENTER_LEFT);

        Button logout = UI.button("logout", "Log out", "btn-ghost", this::showLogIn);

        topBar = UI.row(14, brand, UI.spacer(), avatar, who, logout);
        topBar.getStyleClass().add("top-bar");
    }

    private void navBar(){
        posBtn = UI.button("point_of_sale", "POS", "nav-button", this::showMenuScreen);
        inventoryBtn = UI.button("inventory_2", "Inventory", "nav-button", this::showInventoryScreen);
        historyBtn = UI.button("receipt_long", "History", "nav-button", this::showHistoryScreen);
        reportsBtn = UI.button("bar_chart", "Reports", "nav-button", this::showReportsScreen);
        accountsBtn = UI.button("person_add", "Accounts", "nav-button", this::showAccountsScreen);
        settingsBtn = UI.button("more_horiz", "Settings", "nav-button", this::showSettingsScreen);
        moreBtn = UI.button("more_horiz", "More", "nav-button", this::showMoreScreen);
        updateTicketCount();

        HBox pill = new HBox(4);
        pill.getStyleClass().add("nav-pill");

        // Two separate apps: admins manage the business and never ring up sales; staff run the counter.
        if (currentUser.isAdmin()) {
            pill.getChildren().addAll(reportsBtn, historyBtn, inventoryBtn, accountsBtn, settingsBtn);
        } else {
            historyBtn.setText("Sales");
            pill.getChildren().addAll(posBtn, historyBtn, moreBtn);
        }
        pill.setMaxWidth(Region.USE_PREF_SIZE);

        navBar = new HBox(pill);
        navBar.setAlignment(Pos.CENTER);
        navBar.getStyleClass().add("nav-bar");
    }

    /** The colour palettes. Styles declares these as variables (-canvas, -peach, ...) on each window's root. */
    public enum Theme {
        ESPRESSO("Espresso", "Warm dark brown (default)",
            "#1e120c", "#2a1810", "#2f1e16", "#3d261c", "#4a2e22", "#f7d9c4", "#e8b996", "#fdf9f4", "#e6d7cc", "#a8968a", "#1e120c",
            "#8fa98f", "#e0a35c", "#d46a55", "rgba(247, 217, 196, 0.12)", "#fbe6d6", "rgba(247, 217, 196, 0.08)",
            "rgba(247, 217, 196, 0.15)", "rgba(247, 217, 196, 0.35)", "rgba(247, 217, 196, 0.25)", "#6e5a4e", "#ffb4ab", "rgba(10, 6, 4, 0.55)"),
        // Light theme: text colours flip dark, and "espresso" (text on accent buttons) becomes light.
        LATTE("Latte", "Light cream with brown accents",
            "#f4ece3", "#fbf6f0", "#ffffff", "#efe4d8", "#e1d0bf", "#6b4430", "#9a5f3a", "#2a1a12", "#4e3a2e", "#85705f", "#fff8f1",
            "#4e7d55", "#a8661a", "#b9472f", "rgba(42, 26, 18, 0.10)", "#7d5139", "rgba(107, 68, 48, 0.07)",
            "rgba(107, 68, 48, 0.14)", "rgba(107, 68, 48, 0.35)", "rgba(107, 68, 48, 0.25)", "#bba898", "#b3261e", "rgba(60, 40, 25, 0.18)"),
        MATCHA("Matcha", "Deep green with sage accents",
            "#0f1a14", "#16241c", "#1b2b22", "#24382c", "#2f4839", "#cfe3b8", "#a8c98a", "#f3f7ef", "#d6e2cf", "#8ea393", "#0f1a14",
            "#9cc59a", "#e0b45c", "#e07a63", "rgba(207, 227, 184, 0.12)", "#dceccb", "rgba(207, 227, 184, 0.08)",
            "rgba(207, 227, 184, 0.15)", "rgba(207, 227, 184, 0.35)", "rgba(207, 227, 184, 0.25)", "#4f6658", "#ffb4ab", "rgba(3, 8, 5, 0.55)"),
        MIDNIGHT("Midnight", "Neutral charcoal with blue accents",
            "#111318", "#181b22", "#1d2129", "#262b35", "#323845", "#9ec5ff", "#7aa7f0", "#f2f4f8", "#d3d8e2", "#8a93a5", "#0d1220",
            "#8fc0a0", "#e6b062", "#e57373", "rgba(158, 197, 255, 0.12)", "#b8d4ff", "rgba(158, 197, 255, 0.08)",
            "rgba(158, 197, 255, 0.15)", "rgba(158, 197, 255, 0.35)", "rgba(158, 197, 255, 0.25)", "#4f5768", "#ffb4ab", "rgba(0, 0, 0, 0.55)");

        /**
         * Variable names, in the order the colours are listed above. canvas/section/card/raised/edge go from the window
         * background to borders; peach is the accent; cream/oat/muted are text from strong to faint; espresso is text on
         * accent buttons.
         */
        public static final List<String> VARIABLES = Names.ALL;

        // Separate holder: an enum's constructor may not read the enum's own static fields.
        private static final class Names {
            static final List<String> ALL = List.of("canvas", "section", "card", "raised", "edge", "peach", "tan", "cream", "oat",
                "muted", "espresso", "sage", "amber", "terracotta", "line", "accent-hover", "tint", "tint-strong", "ghost-line", "glow",
                "faded", "error", "shadow");
        }

        private final String label;
        private final String description;
        private final Map<String, String> colors = new java.util.LinkedHashMap<>();
        /** Swatch colours for the theme picker preview. */
        public final String background, card, accent, text;

        Theme(String label, String description, String... palette){
            this.label = label;
            this.description = description;
            if (palette.length != Names.ALL.size()) throw new IllegalArgumentException(label + " needs " + Names.ALL.size() + " colours");
            for (int i = 0; i < palette.length; i++){
                colors.put(Names.ALL.get(i), palette[i]);
            }
            background = colors.get("canvas");
            card = colors.get("card");
            accent = colors.get("peach");
            text = colors.get("cream");
        }

        public String getLabel(){
            return label;
        }

        public String getDescription(){
            return description;
        }

        public String color(String variable){
            return colors.get(variable);
        }

        /** The palette as inline variable declarations, e.g. "-canvas: #1e120c; -section: ...". */
        public String css(){
            StringBuilder css = new StringBuilder();
            for (Map.Entry<String, String> e : colors.entrySet()){
                css.append('-').append(e.getKey()).append(": ").append(e.getValue()).append("; ");
            }
            return css.toString();
        }
    }

    /** Business name, logo, theme and setup state, kept as key,value rows in data/settings.csv. */
    public static class Settings {
        public static final String DEFAULT_NAME = "CaPera";
        private static final List<String> LOGO_TYPES = List.of("png", "jpg", "jpeg", "gif");

        private final Path dataDir;
        private final DataFile file;
        private final Map<String, String> values = new java.util.LinkedHashMap<>();

        /** The folder all data files are in (data/, or the preview folder). */
        public Path getDataDir(){
            return dataDir;
        }

        public Settings(Path dataDir){
            this.dataDir = dataDir;
            file = new DataFile(dataDir.resolve("settings.csv"));
            for (String[] row : file.readRows()){
                values.put(row[0], row.length > 1 ? row[1] : "");
            }
        }

        public boolean isSetupDone(){
            return Boolean.parseBoolean(values.get("setupDone"));
        }

        public void markSetupDone(){
            values.put("setupDone", "true");
            save();
        }

        public String getBusinessName(){
            String name = values.get("businessName");
            return name == null || name.isBlank() ? DEFAULT_NAME : name;
        }

        /** Returns an error message, or null when saved. */
        public String setBusinessName(String name){
            String clean = name == null ? "" : name.trim();
            if (clean.isEmpty()) return "Please enter your business name.";
            if (clean.length() > 40) return "Keep the business name to 40 characters or fewer.";
            values.put("businessName", clean);
            save();
            return null;
        }

        public Theme getTheme(){
            try {
                return Theme.valueOf(values.getOrDefault("theme", Theme.ESPRESSO.name()));
            } catch (IllegalArgumentException ex) {
                return Theme.ESPRESSO;
            }
        }

        public void setTheme(Theme theme){
            values.put("theme", theme.name());
            save();
        }

        public boolean hasCustomLogo(){
            return hasImage("logo");
        }

        private boolean hasImage(String key){
            String file = values.get(key);
            return file != null && !file.isBlank() && Files.exists(dataDir.resolve(file));
        }

        private static String avatarKey(String username){
            return "avatar." + username.toLowerCase();
        }

        /** The account's profile picture, or null when it has none (show initials instead). */
        public String getAvatarUrl(String username){
            return hasImage(avatarKey(username)) ? dataDir.resolve(values.get(avatarKey(username))).toUri().toString() : null;
        }

        public void setAvatar(String username, Path source){
            storeImage(avatarKey(username), "avatar", source);
        }

        public void clearAvatar(String username){
            clearImage(avatarKey(username));
        }

        public String getLogoUrl(){
            if (hasCustomLogo()) return dataDir.resolve(values.get("logo")).toUri().toString();
            return POSCAFE.class.getResource("/logo.png").toExternalForm();
        }

        /** Copies the picked image into data/ so the logo survives the original file being moved. */
        public void setLogo(Path source){
            storeImage("logo", "logo", source);
        }

        private void storeImage(String key, String prefix, Path source){
            String name = source.getFileName().toString();
            String ext = name.contains(".") ? name.substring(name.lastIndexOf('.') + 1).toLowerCase() : "";
            if (!LOGO_TYPES.contains(ext)) throw new IllegalArgumentException("Use a PNG, JPG or GIF image.");
            // A new file name each time, so JavaFX never shows a cached copy of the old logo.
            String target = prefix + "-" + System.currentTimeMillis() + "." + ext;
            try {
                Files.createDirectories(dataDir);
                Files.copy(source, dataDir.resolve(target), StandardCopyOption.REPLACE_EXISTING);
                if (hasImage(key)) Files.deleteIfExists(dataDir.resolve(values.get(key)));
            } catch (IOException e) {
                throw new UncheckedIOException("Cannot copy " + prefix, e);
            }
            values.put(key, target);
            save();
        }

        public void clearLogo(){
            clearImage("logo");
        }

        private void clearImage(String key){
            values.remove(key);
            save();
        }

        private void save(){
            List<String[]> rows = new ArrayList<>();
            for (Map.Entry<String, String> e : values.entrySet()){
                rows.add(new String[]{e.getKey(), e.getValue()});
            }
            file.writeRows(rows);
        }
    }

    public static class DataFile {
        private final Path path;

        public DataFile(Path path){
            this.path = path;
        }

        public boolean exists(){
            return Files.exists(path);
        }

        public List<String[]> readRows(){
            List<String[]> rows = new ArrayList<>();
            if (!exists()) return rows;
            try {
                for (String line : Files.readAllLines(path, StandardCharsets.UTF_8)){
                    if (!line.isBlank()) rows.add(parseLine(line));
                }
            } catch (IOException e) {
                throw new UncheckedIOException("Cannot read " + path, e);
            }
            return rows;
        }

        public void writeRows(List<String[]> rows){
            StringBuilder out = new StringBuilder();
            for (String[] row : rows){
                out.append(formatLine(row)).append('\n');
            }
            try {
                Path parent = path.toAbsolutePath().getParent();
                Files.createDirectories(parent);
                Path temp = Files.createTempFile(parent, path.getFileName().toString(), ".tmp");
                Files.writeString(temp, out.toString(), StandardCharsets.UTF_8);
                Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException e) {
                throw new UncheckedIOException("Cannot save " + path, e);
            }
        }

        public static String formatLine(String[] row){
            StringBuilder line = new StringBuilder();
            for (int i = 0; i < row.length; i++){
                if (i > 0) line.append(',');
                String field = row[i] == null ? "" : row[i];
                if (field.contains(",") || field.contains("\"") || field.contains("\n")) {
                    line.append('"').append(field.replace("\"", "\"\"")).append('"');
                } else {
                    line.append(field);
                }
            }
            return line.toString();
        }

        public static String[] parseLine(String line){
            List<String> fields = new ArrayList<>();
            StringBuilder field = new StringBuilder();
            boolean quoted = false;
            for (int i = 0; i < line.length(); i++){
                char c = line.charAt(i);
                if (quoted) {
                    if (c == '"' && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        field.append('"');
                        i++;
                    } else if (c == '"') {
                        quoted = false;
                    } else {
                        field.append(c);
                    }
                } else if (c == '"') {
                    quoted = true;
                } else if (c == ',') {
                    fields.add(field.toString());
                    field.setLength(0);
                } else {
                    field.append(c);
                }
            }
            fields.add(field.toString());
            return fields.toArray(new String[0]);
        }
    }

    public static class UI {
        public static Group icon(String name, double size){
            String d = Icons.path(name);
            SVGPath path = new SVGPath();
            path.setContent(d);
            path.getStyleClass().add("icon");

            path.getTransforms().add(new Scale(size / 960, size / 960));
            return new Group(path);
        }

        public static Button button(String icon, String text, String style, Runnable action){
            Button b = button(text, style, action);
            b.setGraphic(icon(icon, 18));
            b.setGraphicTextGap(8);
            return b;
        }

        public static Label iconBadge(String icon, double size, String... styles){
            Label l = new Label();
            l.setGraphic(icon(icon, size));
            l.getStyleClass().addAll(styles);
            return l;
        }

        public static Label label(String text, String... styles){
            Label l = new Label(text);
            l.getStyleClass().addAll(styles);

            if (l.getStyleClass().contains("badge")) l.setMinWidth(Region.USE_PREF_SIZE);
            return l;
        }

        public static Button button(String text, String style, Runnable action){
            Button b = new Button(text);
            b.getStyleClass().add(style);
            b.setMinWidth(Region.USE_PREF_SIZE);
            b.setOnAction(e -> action.run());
            return b;
        }

        public static ToggleButton chip(String text){
            ToggleButton t = new ToggleButton(text);
            t.getStyleClass().add("chip");
            t.setMinWidth(Region.USE_PREF_SIZE);
            return t;
        }

        public static ToggleButton toggleSwitch(boolean on, String accessibleText){
            Circle knob = new Circle(10);
            knob.getStyleClass().add("knob");
            ToggleButton t = new ToggleButton();
            t.setGraphic(knob);
            t.getStyleClass().add("switch");
            t.setSelected(on);
            t.setAccessibleText(accessibleText);
            return t;
        }

        public static StackPane revealable(PasswordField hidden){
            TextField shown = new TextField();
            shown.setPromptText(hidden.getPromptText());
            shown.setVisible(false);
            shown.setManaged(false);
            shown.textProperty().bindBidirectional(hidden.textProperty());

            shown.setOnAction(e -> hidden.fireEvent(new javafx.event.ActionEvent()));

            Button toggle = new Button();
            toggle.getStyleClass().add("eye-toggle");
            toggle.setGraphic(icon("visibility_off", 18));
            toggle.setAccessibleText("Show password");
            toggle.setFocusTraversable(false);
            toggle.setOnAction(e -> {
                boolean show = hidden.isVisible();
                hidden.setVisible(!show);
                hidden.setManaged(!show);
                shown.setVisible(show);
                shown.setManaged(show);
                toggle.setGraphic(icon(show ? "visibility" : "visibility_off", 18));
                toggle.setAccessibleText(show ? "Hide password" : "Show password");
                (show ? shown : hidden).requestFocus();
            });
            StackPane stack = new StackPane(hidden, shown, toggle);
            StackPane.setAlignment(toggle, Pos.CENTER_RIGHT);
            StackPane.setMargin(toggle, new javafx.geometry.Insets(0, 8, 0, 0));
            return stack;
        }

        /** One row of chips that scrolls sideways instead of wrapping onto more lines. */
        public static ScrollPane chipStrip(List<? extends Node> chips){
            HBox row = new HBox(8);
            row.getChildren().addAll(chips);
            row.setAlignment(Pos.CENTER_LEFT);
            row.setPadding(new javafx.geometry.Insets(0, 0, 4, 0));
            ScrollPane scroll = new ScrollPane(row);
            scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
            scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
            scroll.setFitToHeight(true);
            scroll.getStyleClass().add("chip-strip");
            scroll.setMinWidth(120);
            HBox.setHgrow(scroll, Priority.ALWAYS);
            // A normal mouse wheel only scrolls up/down; turn that into left/right here.
            scroll.addEventFilter(ScrollEvent.SCROLL, e -> {
                double overflow = row.getWidth() - scroll.getViewportBounds().getWidth();
                if (e.getDeltaX() != 0 || e.getDeltaY() == 0 || overflow <= 0) return;
                scroll.setHvalue(Math.max(0, Math.min(1, scroll.getHvalue() - e.getDeltaY() / overflow)));
                e.consume();
            });
            return scroll;
        }

        /**
         * Big clickable cards where exactly one is picked (like radio buttons). Plain panes instead of
         * ToggleButtons, because wrapped text inside a button graphic reports a wrong height.
         */
        public static class CardGroup {
            private final List<Region> cards = new ArrayList<>();

            public <T extends Region> T add(T card, Runnable onSelect){
                card.getStyleClass().add("select-card");
                card.setFocusTraversable(true);
                card.setAccessibleRole(javafx.scene.AccessibleRole.RADIO_BUTTON);
                card.setOnMouseClicked(e -> pick(card, onSelect));
                card.setOnKeyPressed(e -> {
                    if (e.getCode() == KeyCode.SPACE || e.getCode() == KeyCode.ENTER) {
                        pick(card, onSelect);
                        e.consume();
                    }
                });
                cards.add(card);
                return card;
            }

            private void pick(Region card, Runnable onSelect){
                if (card.isDisabled()) return;
                select(card);
                onSelect.run();
            }

            public void select(Region card){
                for (Region c : cards){
                    c.getStyleClass().remove("selected");
                    c.setAccessibleHelp(null);
                }
                card.getStyleClass().add("selected");
                card.setAccessibleHelp("Selected");
            }

            public boolean isSelected(Region card){
                return card.getStyleClass().contains("selected");
            }
        }

        public static Region spacer(){
            Region r = new Region();
            HBox.setHgrow(r, Priority.ALWAYS);
            VBox.setVgrow(r, Priority.ALWAYS);
            return r;
        }

        public static Region divider(){
            Region r = new Region();
            r.getStyleClass().add("divider");
            return r;
        }

        public static HBox row(double gap, Node... children){
            HBox box = new HBox(gap, children);
            box.setAlignment(Pos.CENTER_LEFT);
            return box;
        }

        public static HBox pair(String label, String value, String... styles){
            Label l = label(label, styles);
            Label v = label(value, styles);
            return row(8, l, spacer(), v);
        }

        public static VBox field(String label, Node input){
            return new VBox(6, label(label, "field-label"), input);
        }

        public static <T extends Region> T styled(T node, String... styles){
            node.getStyleClass().addAll(styles);
            return node;
        }
    }

    public static class Modal {
        private final POSCAFE app;
        private final Stage stage;
        private boolean confirmed;

        public Modal(POSCAFE app, Node content, double width){
            this.app = app;
            VBox card = new VBox(content);
            card.getStyleClass().add("modal");
            card.setMaxWidth(width);
            card.setPrefWidth(width);
            card.setMaxHeight(Region.USE_PREF_SIZE);

            StackPane holder = new StackPane(card);
            holder.setStyle("-fx-background-color: transparent; -fx-padding: 30;");
            Scene scene = new Scene(holder, Color.TRANSPARENT);
            scene.setOnKeyPressed(e -> { if (e.getCode() == KeyCode.ESCAPE) close(false); });

            stage = new Stage(StageStyle.TRANSPARENT);
            stage.initOwner(app.getStage());
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setScene(scene);

            stage.setOnShown(e -> {
                Stage owner = app.getStage();
                stage.setX(owner.getX() + (owner.getWidth() - stage.getWidth()) / 2);
                stage.setY(owner.getY() + (owner.getHeight() - stage.getHeight()) / 2);
            });
        }

        public boolean showAndWait(){
            app.setDimmed(true);
            try {
                stage.showAndWait();
            } finally {
                app.setDimmed(false);
            }
            return confirmed;
        }

        public void close(boolean confirmed){
            this.confirmed = confirmed;
            stage.close();
        }

        public static VBox header(String icon, String title, String subtitle, boolean danger){
            Label badge = UI.iconBadge(icon, 26, "modal-icon");
            if (danger) badge.getStyleClass().add("danger");
            VBox box = new VBox(8, badge, UI.label(title, "headline"));
            if (subtitle != null) box.getChildren().add(UI.label(subtitle, "muted"));
            box.setAlignment(Pos.CENTER);
            return box;
        }

        public static HBox buttons(Button... buttons){
            HBox row = new HBox(12, buttons);
            for (Button b : buttons){
                b.setMaxWidth(Double.MAX_VALUE);
                HBox.setHgrow(b, javafx.scene.layout.Priority.ALWAYS);
            }
            return row;
        }

        public static void error(POSCAFE app, String title, String message){
            VBox body = new VBox(18);
            Label text = UI.label(message, "oat");
            text.setWrapText(true);
            Modal modal = new Modal(app, body, 420);
            Button ok = UI.button("OK", "btn-primary", () -> modal.close(true));
            ok.setDefaultButton(true);
            VBox box = UI.styled(new VBox(text), "inset");
            box.setStyle("-fx-padding: 16;");
            body.getChildren().addAll(header("warning", title, null, true), box, Modal.buttons(ok));
            modal.showAndWait();
        }
    }
}
