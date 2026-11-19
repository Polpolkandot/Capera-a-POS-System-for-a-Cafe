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
import java.util.HashSet;
import java.util.Set;
import java.util.function.Predicate;
import javafx.collections.ListChangeListener;
import javafx.collections.SetChangeListener;
import javafx.css.PseudoClass;
import javafx.scene.Parent;
import javafx.stage.PopupWindow;
import javafx.stage.Window;
import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.io.File;
import javafx.scene.Cursor;
import javafx.scene.control.Slider;
import javafx.scene.shape.Shape;
import javafx.scene.shape.StrokeType;
import javax.imageio.ImageIO;
import java.util.function.Consumer;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.AccessibleRole;
import javafx.scene.input.Dragboard;
import javafx.scene.input.TransferMode;
import javafx.stage.FileChooser;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleFunction;
import javafx.scene.control.Tooltip;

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

    public static final String PREVIEW_FLAG = "--preview-setup";
    public static final Path PREVIEW_DIR = Path.of("target", "setup-preview");

    private boolean preview;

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
        if (currentUser == null) return;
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

    public String changePassword(String current, String next){
        if (accounts.authenticate(currentUser.getUsername(), current) == null) return "Your current password is incorrect.";
        String error = accounts.resetPassword(currentUser.getUsername(), next);
        if (error != null) return error;
        currentUser = accounts.find(currentUser.getUsername());
        resetRequests.resolve(currentUser.getUsername());
        return null;
    }

    public Settings getSettings(){
        return settings;
    }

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

        if (currentUser.isAdmin()) {
            pill.getChildren().addAll(reportsBtn, historyBtn, inventoryBtn, accountsBtn, settingsBtn);
        } else {
            historyBtn.setText("Sales");
            pill.getChildren().addAll(posBtn, historyBtn, inventoryBtn, moreBtn);
        }
        pill.setMaxWidth(Region.USE_PREF_SIZE);

        navBar = new HBox(pill);
        navBar.setAlignment(Pos.CENTER);
        navBar.getStyleClass().add("nav-bar");
    }

    public enum Theme {
        ESPRESSO("Espresso", "Warm dark brown (default)",
            "#1e120c", "#2a1810", "#2f1e16", "#3d261c", "#4a2e22", "#f7d9c4", "#e8b996", "#fdf9f4", "#e6d7cc", "#a8968a", "#1e120c",
            "#8fa98f", "#e0a35c", "#d46a55", "rgba(247, 217, 196, 0.12)", "#fbe6d6", "rgba(247, 217, 196, 0.08)",
            "rgba(247, 217, 196, 0.15)", "rgba(247, 217, 196, 0.35)", "rgba(247, 217, 196, 0.25)", "#6e5a4e", "#ffb4ab", "rgba(10, 6, 4, 0.55)"),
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

        public static final List<String> VARIABLES = Names.ALL;

        private static final class Names {
            static final List<String> ALL = List.of("canvas", "section", "card", "raised", "edge", "peach", "tan", "cream", "oat",
                "muted", "espresso", "sage", "amber", "terracotta", "line", "accent-hover", "tint", "tint-strong", "ghost-line", "glow",
                "faded", "error", "shadow");
        }

        private final String label;
        private final String description;
        private final Map<String, String> colors = new java.util.LinkedHashMap<>();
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

        public String css(){
            StringBuilder css = new StringBuilder();
            for (Map.Entry<String, String> e : colors.entrySet()){
                css.append('-').append(e.getKey()).append(": ").append(e.getValue()).append("; ");
            }
            return css.toString();
        }
    }

    public static class Settings {
        public static final String DEFAULT_NAME = "CaPera";
        private static final List<String> LOGO_TYPES = List.of("png", "jpg", "jpeg", "gif");

        private final Path dataDir;
        private final DataFile file;
        private final Map<String, String> values = new java.util.LinkedHashMap<>();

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

        public void setLogo(Path source){
            storeImage("logo", "logo", source);
        }

        private void storeImage(String key, String prefix, Path source){
            String name = source.getFileName().toString();
            String ext = name.contains(".") ? name.substring(name.lastIndexOf('.') + 1).toLowerCase() : "";
            if (!LOGO_TYPES.contains(ext)) throw new IllegalArgumentException("Use a PNG, JPG or GIF image.");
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
            scroll.addEventFilter(ScrollEvent.SCROLL, e -> {
                double overflow = row.getWidth() - scroll.getViewportBounds().getWidth();
                if (e.getDeltaX() != 0 || e.getDeltaY() == 0 || overflow <= 0) return;
                scroll.setHvalue(Math.max(0, Math.min(1, scroll.getHvalue() - e.getDeltaY() / overflow)));
                e.consume();
            });
            return scroll;
        }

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
            boolean wasDimmed = app.dim.isVisible();
            app.setDimmed(true);
            try {
                stage.showAndWait();
            } finally {
                app.setDimmed(wasDimmed);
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

        /** Yes/no prompt before an important action, styled like Void Order when danger is true. */
        public static boolean confirm(POSCAFE app, String icon, String title, String subtitle, String message, String confirmText, boolean danger){
            VBox body = new VBox(18);
            Modal modal = new Modal(app, body, 440);
            Label text = UI.label((danger ? "\u26a0  " : "") + message, danger ? "danger" : "oat");
            text.setWrapText(true);
            VBox box = UI.styled(new VBox(text), danger ? "warning-box" : "inset");
            if (!danger) box.setStyle("-fx-padding: 16;");
            Button cancel = UI.button("Cancel", "btn-ghost", () -> modal.close(false));
            Button ok = UI.button(icon, confirmText, danger ? "btn-danger-solid" : "btn-primary", () -> modal.close(true));
            body.getChildren().addAll(header(danger ? "warning" : icon, title, subtitle, danger), box, Modal.buttons(cancel, ok));
            return modal.showAndWait();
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

    public static final class Styles {
        private Styles(){}

        private static final String OWN = "styles.own";
        private static final String APPLYING = "styles.applying";
        private static final String WATCHED = "styles.watched";

        private static Theme theme = Theme.ESPRESSO;
        private static final List<Rule> RULES = new ArrayList<>();
        private static final Set<String> ANCESTOR_CLASSES = new HashSet<>();

        private record Rule(Cond self, Cond inside, String css) {}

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

        static {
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

            rule(is("scroll-pane"), "-fx-background-color: transparent; -fx-background: transparent; -fx-padding: 0;");
            rule(is("viewport"), inside(is("scroll-pane")), "-fx-background-color: transparent; -fx-background: transparent;");
            rule(is("scroll-bar"), "-fx-background-color: transparent;");
            rule(is("thumb"), inside(is("scroll-bar")), "-fx-background-color: -edge; -fx-background-radius: 8;");
            rule(is("increment-button"), inside(is("scroll-bar")), "-fx-padding: 0; -fx-opacity: 0;");
            rule(is("decrement-button"), inside(is("scroll-bar")), "-fx-padding: 0; -fx-opacity: 0;");
            rule(is("scroll-bar", ":horizontal"), inside(is("chip-strip")), "-fx-pref-height: 6; -fx-padding: 0;");
            rule(is("track"), inside(is("chip-strip")), "-fx-background-color: transparent;");

            rule(is("top-bar"), "-fx-background-color: -section; -fx-border-color: transparent transparent -line transparent; -fx-padding: 12 24 12 24;");
            rule(is("nav-bar"), "-fx-background-color: -canvas; -fx-padding: 10 0 14 0;");
            rule(is("nav-pill"), "-fx-background-color: -section; -fx-background-radius: 999; -fx-border-color: -line; -fx-border-radius: 999; -fx-padding: 6;");
            rule(is("nav-button"), "-fx-background-color: transparent; -fx-background-radius: 999; -fx-text-fill: -oat; -fx-font-weight: 600; "
                + "-fx-padding: 10 26 10 26; -fx-cursor: hand;");
            rule(is("nav-button", ":hover"), "-fx-background-color: -tint;");
            rule(is("nav-button", "active"), "-fx-background-color: -peach; -fx-text-fill: -espresso;");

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
            rule(is("btn-icon"), "-fx-background-color: -raised; -fx-text-fill: -peach; -fx-background-radius: 999; -fx-min-width: 44; -fx-min-height: 44; "
                + "-fx-pref-width: 44; -fx-pref-height: 44; -fx-padding: 0; -fx-font-size: 15px;");
            rule(is("btn-icon", ":hover"), "-fx-background-color: -edge;");
            rule(is("drop-zone"), "-fx-background-color: -canvas; -fx-background-radius: 14; -fx-border-color: -edge; -fx-border-style: segments(6, 5); "
                + "-fx-border-width: 2; -fx-border-radius: 14;");
            rule(is("drop-zone", ":hover"), "-fx-border-color: -peach;");
            rule(is("drop-zone", ":focused"), "-fx-border-color: -peach;");
            rule(is("drop-zone", "drop-active"), "-fx-border-color: -peach; -fx-background-color: -tint;");
            rule(is("eye-toggle"), "-fx-background-color: transparent; -fx-padding: 4; -fx-cursor: hand;");

            rule(is("chip"), "-fx-background-color: -raised; -fx-text-fill: -oat; -fx-background-radius: 999; -fx-padding: 8 18 8 18; -fx-font-weight: 600;");
            rule(is("chip", ":hover"), "-fx-background-color: -edge;");
            rule(is("chip", ":selected"), "-fx-background-color: -peach; -fx-text-fill: -espresso;");
            rule(is("chip", "active"), "-fx-background-color: -peach; -fx-text-fill: -espresso;");
            rule(is("badge"), "-fx-background-color: -raised; -fx-text-fill: -oat; -fx-background-radius: 999; -fx-padding: 4 10 4 10; -fx-font-size: 11px; -fx-font-weight: 700;");
            rule(is("badge-peach"), "-fx-background-color: -peach; -fx-text-fill: -espresso;");
            rule(is("badge-sage"), "-fx-background-color: rgba(143, 169, 143, 0.18); -fx-text-fill: -sage;");
            rule(is("badge-amber"), "-fx-background-color: rgba(224, 163, 92, 0.18); -fx-text-fill: -amber;");
            rule(is("badge-danger"), "-fx-background-color: rgba(212, 106, 85, 0.18); -fx-text-fill: -terracotta;");

            String input = "-fx-background-color: -canvas; -fx-background-radius: 999; -fx-border-color: -edge; -fx-border-radius: 999; -fx-text-fill: -cream; "
                + "-fx-prompt-text-fill: -muted; -fx-padding: 10 16 10 16; -fx-highlight-fill: -tan; -fx-highlight-text-fill: -espresso;";
            for (String type : new String[]{"text-field", "text-area", "combo-box"}){
                rule(is(type), input);
                rule(is(type, ":focused"), "-fx-border-color: -tan;");
            }
            rule(is("text-field", "invalid"), "-fx-border-color: -terracotta;");
            rule(is("text-area"), "-fx-background-radius: 20; -fx-border-radius: 20; -fx-padding: 6;");
            rule(is("content"), inside(is("text-area")), "-fx-background-color: transparent;");

            rule(is("combo-box"), "-fx-padding: 4 8 4 8;");
            rule(is("list-cell"), inside(is("combo-box")), "-fx-text-fill: -cream; -fx-background-color: transparent;");
            rule(is("arrow"), inside(is("combo-box")), "-fx-background-color: -peach;");
            rule(is("arrow-button"), inside(is("combo-box")), "-fx-background-color: transparent;");
            rule(is("list-view", "@popup"), "-fx-background-color: -card; -fx-background-radius: 12;");
            rule(is("list-cell", "@popup"), "-fx-background-color: -card; -fx-text-fill: -cream; -fx-padding: 8 14 8 14;");
            rule(is("list-cell", "@popup", ":hover"), "-fx-background-color: -raised;");
            rule(is("list-cell", "@popup", ":selected"), "-fx-background-color: -raised;");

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

            rule(is("check-box"), "-fx-text-fill: -oat;");
            rule(is("box"), inside(is("check-box")), "-fx-background-color: -canvas; -fx-border-color: -edge; -fx-border-radius: 6; -fx-background-radius: 6;");
            rule(is("box"), inside(is("check-box", ":selected")), "-fx-background-color: -peach; -fx-border-color: -peach;");
            rule(is("mark"), inside(is("check-box", ":selected")), "-fx-background-color: -espresso;");
            rule(is("switch"), "-fx-background-color: -edge; -fx-background-radius: 999; -fx-min-width: 52; -fx-pref-width: 52; -fx-max-width: 52; "
                + "-fx-min-height: 28; -fx-pref-height: 28; -fx-padding: 0 4 0 4; -fx-alignment: center-left;");
            rule(is("switch", ":selected"), "-fx-background-color: -peach; -fx-alignment: center-right;");
            rule(is("knob"), inside(is("switch")), "-fx-fill: -muted;");
            rule(is("knob"), inside(is("switch", ":selected")), "-fx-fill: -espresso;");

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

            rule(is("stat-icon"), "-fx-background-color: -raised; -fx-background-radius: 999; -fx-min-width: 44; -fx-min-height: 44; "
                + "-fx-max-width: 44; -fx-max-height: 44; -fx-alignment: center;");
            rule(is("modal-icon"), "-fx-background-color: -raised; -fx-background-radius: 999; -fx-min-width: 56; -fx-min-height: 56; -fx-max-width: 56; "
                + "-fx-max-height: 56; -fx-font-size: 22px; -fx-alignment: center; -fx-text-fill: -peach;");
            rule(is("modal-icon", "danger"), "-fx-background-color: rgba(212, 106, 85, 0.18); -fx-text-fill: -terracotta; -fx-border-color: -terracotta; -fx-border-radius: 999;");

            for (String key : new String[]{"key", "key-alt"}){
                rule(is(key), "-fx-background-color: -raised; -fx-background-radius: 18; -fx-font-size: 22px; -fx-font-weight: 700; -fx-text-fill: -cream;");
            }
            rule(is("key-alt"), "-fx-text-fill: -peach; -fx-font-size: 16px;");
            for (String key : new String[]{"key", "key-alt"}){
                rule(is(key, ":hover"), "-fx-background-color: -edge;");
                rule(is(key, ":pressed"), "-fx-background-color: -tan; -fx-text-fill: -espresso;");
            }

            rule(is("setup-sidebar"), "-fx-background-color: -section; -fx-border-color: transparent -line transparent transparent;");
            rule(is("setup-step"), "-fx-background-radius: 14; -fx-padding: 10 12 10 12;");
            rule(is("setup-step", "active"), "-fx-background-color: -raised;");
            rule(is("step-num"), "-fx-background-color: -raised; -fx-background-radius: 999; -fx-min-width: 30; -fx-min-height: 30; -fx-max-width: 30; "
                + "-fx-max-height: 30; -fx-alignment: center; -fx-font-weight: 700; -fx-text-fill: -oat;");
            rule(is("step-num"), inside(is("setup-step", "active")), "-fx-background-color: -peach; -fx-text-fill: -espresso;");
            rule(is("step-num"), inside(is("setup-step", "done")), "-fx-text-fill: -sage;");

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

        private static String rootStyle(Scene scene){
            String css = theme.css()
                + "-fx-font-family: \"Plus Jakarta Sans\", \"Segoe UI\", sans-serif; -fx-font-size: 14px; -fx-text-fill: -cream; "
                + "-fx-base: -raised; -fx-accent: -tan; -fx-focus-color: -tan; -fx-faint-focus-color: -tint-strong; "
                + "-fx-control-inner-background: -raised; -fx-text-base-color: -cream; -fx-text-background-color: -cream; -fx-prompt-text-fill: -muted; ";
            boolean popup = scene.getWindow() instanceof PopupWindow;
            return popup ? css : css + "-fx-background-color: -canvas; ";
        }

        public static Theme getTheme(){
            return theme;
        }

        public static void setTheme(Theme newTheme){
            theme = newTheme;
            for (Window w : Window.getWindows()){
                if (w.getScene() != null && w.getScene().getRoot() != null) restyleTree(w.getScene().getRoot());
            }
        }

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
            scene.windowProperty().addListener((obs, old, now) -> {
                if (scene.getRoot() != null) restyleTree(scene.getRoot());
            });
        }

        private static void attach(Node node){
            if (node == null) return;
            if (!node.getProperties().containsKey(OWN)) {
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
            if (own == null) return;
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

    public static final class Icons {
        private Icons(){}

        private static final Map<String, String> PATHS = Map.ofEntries(
            Map.entry("add", "M440-440H240q-17 0-28.5-11.5T200-480q0-17 11.5-28.5T240-520h200v-200q0-17 11.5-28.5T480-760q17 0 28.5 11.5T520-720v200h200q17 0 28.5 11.5T760-480q0 17-11.5 28.5T720-440H520v200q0 17-11.5 28.5T480-200q-17 0-28.5-11.5T440-240v-200Z"),
            Map.entry("arrow_back", "m313-440 196 196q12 12 11.5 28T508-188q-12 11-28 11.5T452-188L188-452q-6-6-8.5-13t-2.5-15q0-8 2.5-15t8.5-13l264-264q11-11 27.5-11t28.5 11q12 12 12 28.5T508-715L313-520h447q17 0 28.5 11.5T800-480q0 17-11.5 28.5T760-440H313Z"),
            Map.entry("backspace", "M360-200q-20 0-37.5-9T294-234L153-434q-15-21-15-46t15-46l141-200q11-16 28.5-25t37.5-9h400q33 0 56.5 23.5T840-680v400q0 33-23.5 56.5T760-200H360Zm400-80v-400 400Zm-400 0h400v-400H360L218-480l142 200Zm200-144 76 76q11 11 28 11t28-11q11-11 11-28t-11-28l-76-76 76-76q11-11 11-28t-11-28q-11-11-28-11t-28 11l-76 76-76-76q-11-11-28-11t-28 11q-11 11-11 28t11 28l76 76-76 76q-11 11-11 28t11 28q11 11 28 11t28-11l76-76Z"),
            Map.entry("badge", "M240-240h240v-18q0-17-9.5-31.5T444-312q-20-9-40.5-13.5T360-330q-23 0-43.5 4.5T276-312q-17 8-26.5 22.5T240-258v18Zm350-60h100q13 0 21.5-8.5T720-330q0-13-8.5-21.5T690-360H590q-13 0-21.5 8.5T560-330q0 13 8.5 21.5T590-300Zm-230-60q25 0 42.5-17.5T420-420q0-25-17.5-42.5T360-480q-25 0-42.5 17.5T300-420q0 25 17.5 42.5T360-360Zm230-60h100q13 0 21.5-8.5T720-450q0-13-8.5-21.5T690-480H590q-13 0-21.5 8.5T560-450q0 13 8.5 21.5T590-420ZM160-80q-33 0-56.5-23.5T80-160v-440q0-33 23.5-56.5T160-680h200v-120q0-33 23.5-56.5T440-880h80q33 0 56.5 23.5T600-800v120h200q33 0 56.5 23.5T880-600v440q0 33-23.5 56.5T800-80H160Zm0-80h640v-440H600q0 33-23.5 56.5T520-520h-80q-33 0-56.5-23.5T360-600H160v440Zm280-440h80v-200h-80v200Zm40 220Z"),
            Map.entry("bakery_dining", "M804-282q17 9 30-4t4-30l-58-108-42 108 66 34Zm-200-38h48l96-238q3-8-1.5-13.5T736-580l-80-32q-9-3-17.5 2T628-596l-24 276Zm-296 0h48l-24-276q-2-11-10.5-15t-17.5-1l-80 32q-8 3-11.5 8.5T212-558l96 238Zm-152 38 66-34-42-108-58 108q-9 17 4 30t30 4Zm280-38h88l30-338q2-9-4.5-15.5T534-680H426q-8 0-14.5 6.5T406-658l30 338ZM138-200q-42 0-70-31.5T40-306q0-12 3.5-23.5T52-352l88-168q-14-40 1-79t53-55l80-32q14-5 28-7t28 1q14-29 39-48.5t57-19.5h108q32 0 57 19.5t39 48.5q14-2 28-.5t28 6.5l80 32q40 16 56 55t-2 77l88 168q6 11 9 23t3 25q0 45-30.5 75.5T814-200q-11 0-22-2.5t-22-7.5l-62-30H250l-56 30q-13 7-27.5 8.5T138-200Zm342-280Z"),
            Map.entry("bar_chart", "M640-160v-280h160v280H640Zm-240 0v-640h160v640H400Zm-240 0v-440h160v440H160Z"),
            Map.entry("block", "M480-80q-83 0-156-31.5T197-197q-54-54-85.5-127T80-480q0-83 31.5-156T197-763q54-54 127-85.5T480-880q83 0 156 31.5T763-763q54 54 85.5 127T880-480q0 83-31.5 156T763-197q-54 54-127 85.5T480-80Zm0-80q54 0 104-17.5t92-50.5L228-676q-33 42-50.5 92T160-480q0 134 93 227t227 93Zm252-124q33-42 50.5-92T800-480q0-134-93-227t-227-93q-54 0-104 17.5T284-732l448 448Z"),
            Map.entry("cake", "M160-80q-17 0-28.5-11.5T120-120v-200q0-33 23.5-56.5T200-400v-160q0-33 23.5-56.5T280-640h160v-58q-18-12-29-29t-11-41q0-15 6-29.5t18-26.5l42-42q2-2 14-6 2 0 14 6l42 42q12 12 18 26.5t6 29.5q0 24-11 41t-29 29v58h160q33 0 56.5 23.5T760-560v160q33 0 56.5 23.5T840-320v200q0 17-11.5 28.5T800-80H160Zm120-320h400v-160H280v160Zm-80 240h560v-160H200v160Zm80-240h400-400Zm-80 240h560-560Zm560-240H200h560Z"),
            Map.entry("check_circle", "m424-408-86-86q-11-11-28-11t-28 11q-11 11-11 28t11 28l114 114q12 12 28 12t28-12l226-226q11-11 11-28t-11-28q-11-11-28-11t-28 11L424-408Zm56 328q-83 0-156-31.5T197-197q-54-54-85.5-127T80-480q0-83 31.5-156T197-763q54-54 127-85.5T480-880q83 0 156 31.5T763-763q54 54 85.5 127T880-480q0 83-31.5 156T763-197q-54 54-127 85.5T480-80Zm0-80q134 0 227-93t93-227q0-134-93-227t-227-93q-134 0-227 93t-93 227q0 134 93 227t227 93Zm0-320Z"),
            Map.entry("close", "M480-424 284-228q-11 11-28 11t-28-11q-11-11-11-28t11-28l196-196-196-196q-11-11-11-28t11-28q11-11 28-11t28 11l196 196 196-196q11-11 28-11t28 11q11 11 11 28t-11 28L536-480l196 196q11 11 11 28t-11 28q-11 11-28 11t-28-11L480-424Z"),
            Map.entry("coffee", "M440-240q-117 0-198.5-81.5T160-520v-240q0-33 23.5-56.5T240-840h500q58 0 99 41t41 99q0 58-41 99t-99 41h-20v40q0 117-81.5 198.5T440-240ZM240-640h400v-120H240v120Zm200 320q83 0 141.5-58.5T640-520v-40H240v40q0 83 58.5 141.5T440-320Zm280-320h20q25 0 42.5-17.5T800-700q0-25-17.5-42.5T740-760h-20v120ZM200-120q-17 0-28.5-11.5T160-160q0-17 11.5-28.5T200-200h560q17 0 28.5 11.5T800-160q0 17-11.5 28.5T760-120H200Zm240-440Z"),
            Map.entry("delete", "M280-120q-33 0-56.5-23.5T200-200v-520q-17 0-28.5-11.5T160-760q0-17 11.5-28.5T200-800h160q0-17 11.5-28.5T400-840h160q17 0 28.5 11.5T600-800h160q17 0 28.5 11.5T800-760q0 17-11.5 28.5T760-720v520q0 33-23.5 56.5T680-120H280Zm400-600H280v520h400v-520ZM400-280q17 0 28.5-11.5T440-320v-280q0-17-11.5-28.5T400-640q-17 0-28.5 11.5T360-600v280q0 17 11.5 28.5T400-280Zm160 0q17 0 28.5-11.5T600-320v-280q0-17-11.5-28.5T560-640q-17 0-28.5 11.5T520-600v280q0 17 11.5 28.5T560-280ZM280-720v520-520Z"),
            Map.entry("download", "M480-337q-8 0-15-2.5t-13-8.5L308-492q-12-12-11.5-28t11.5-28q12-12 28.5-12.5T365-549l75 75v-286q0-17 11.5-28.5T480-800q17 0 28.5 11.5T520-760v286l75-75q12-12 28.5-11.5T652-548q11 12 11.5 28T652-492L508-348q-6 6-13 8.5t-15 2.5ZM240-160q-33 0-56.5-23.5T160-240v-80q0-17 11.5-28.5T200-360q17 0 28.5 11.5T240-320v80h480v-80q0-17 11.5-28.5T760-360q17 0 28.5 11.5T800-320v80q0 33-23.5 56.5T720-160H240Z"),
            Map.entry("edit", "M200-200h57l391-391-57-57-391 391v57Zm-40 80q-17 0-28.5-11.5T120-160v-97q0-16 6-30.5t17-25.5l505-504q12-11 26.5-17t30.5-6q16 0 31 6t26 18l55 56q12 11 17.5 26t5.5 30q0 16-5.5 30.5T817-647L313-143q-11 11-25.5 17t-30.5 6h-97Zm600-584-56-56 56 56Zm-141 85-28-29 57 57-29-28Z"),
            Map.entry("emoji_food_beverage", "M200-120q-17 0-28.5-11.5T160-160q0-17 11.5-28.5T200-200h560q17 0 28.5 11.5T800-160q0 17-11.5 28.5T760-120H200Zm120-160q-66 0-113-47t-47-113v-311q0-37 26-63t63-26h551q33 0 56.5 23.5T880-760v120q0 33-23.5 56.5T800-560h-80v120q0 66-47 113t-113 47H320Zm0-480h320-400 80Zm400 120h80v-120h-80v120ZM560-360q33 0 56.5-23.5T640-440v-320H400v16l72 58q2 2 8 16v170q0 8-6 14t-14 6H300q-8 0-14-6t-6-14v-170q0-2 8-16l72-58v-16H240v320q0 33 23.5 56.5T320-360h240ZM360-760h40-40Z"),
            Map.entry("inventory_2", "M200-80q-33 0-56.5-23.5T120-160v-451q-18-11-29-28.5T80-680v-120q0-33 23.5-56.5T160-880h640q33 0 56.5 23.5T880-800v120q0 23-11 40.5T840-611v451q0 33-23.5 56.5T760-80H200Zm0-520v440h560v-440H200Zm-40-80h640v-120H160v120Zm240 280h160q17 0 28.5-11.5T600-440q0-17-11.5-28.5T560-480H400q-17 0-28.5 11.5T360-440q0 17 11.5 28.5T400-400Zm80 20Z"),
            Map.entry("logout", "M200-120q-33 0-56.5-23.5T120-200v-560q0-33 23.5-56.5T200-840h240q17 0 28.5 11.5T480-800q0 17-11.5 28.5T440-760H200v560h240q17 0 28.5 11.5T480-160q0 17-11.5 28.5T440-120H200Zm487-320H400q-17 0-28.5-11.5T360-480q0-17 11.5-28.5T400-520h287l-75-75q-11-11-11-27t11-28q11-12 28-12.5t29 11.5l143 143q12 12 12 28t-12 28L669-309q-12 12-28.5 11.5T612-310q-11-12-10.5-28.5T613-366l74-74Z"),
            Map.entry("lunch_dining", "M160-120q-33 0-56.5-23.5T80-200v-80q0-17 11.5-28.5T120-320h720q17 0 28.5 11.5T880-280v80q0 33-23.5 56.5T800-120H160Zm0-120v40h640v-40H160Zm320-180q-36 0-57 20t-77 20q-56 0-76-20t-56-20q-28 0-45.5 13.5T121-385q-16 5-28.5-6.5T80-420q0-17 11.5-29.5T119-470q17-9 37-19.5t58-10.5q56 0 76 20t56 20q36 0 57-20t77-20q56 0 77 20t57 20q36 0 56-20t76-20q36 0 57 10t38 19q16 8 27.5 21t11.5 30q0 17-12 28.5t-28 6.5q-29-8-45.5-21.5T750-420q-36 0-58 20t-78 20q-56 0-77-20t-57-20Zm0-420q74 0 145.5 13.5t128 42q56.5 28.5 91.5 74T880-600q0 17-11.5 28.5T840-560H120q-17 0-28.5-11.5T80-600q0-65 35-110.5t91.5-74q56.5-28.5 128-42T480-840Zm0 80q-124 0-207.5 31T166-640h628q-23-58-106.5-89T480-760Zm0 520Zm0-400Z"),
            Map.entry("more_horiz", "M240-400q-33 0-56.5-23.5T160-480q0-33 23.5-56.5T240-560q33 0 56.5 23.5T320-480q0 33-23.5 56.5T240-400Zm240 0q-33 0-56.5-23.5T400-480q0-33 23.5-56.5T480-560q33 0 56.5 23.5T560-480q0 33-23.5 56.5T480-400Zm240 0q-33 0-56.5-23.5T640-480q0-33 23.5-56.5T720-560q33 0 56.5 23.5T800-480q0 33-23.5 56.5T720-400Z"),
            Map.entry("payments", "M560-440q-50 0-85-35t-35-85q0-50 35-85t85-35q50 0 85 35t35 85q0 50-35 85t-85 35ZM280-320q-33 0-56.5-23.5T200-400v-320q0-33 23.5-56.5T280-800h560q33 0 56.5 23.5T920-720v320q0 33-23.5 56.5T840-320H280Zm80-80h400q0-33 23.5-56.5T840-480v-160q-33 0-56.5-23.5T760-720H360q0 33-23.5 56.5T280-640v160q33 0 56.5 23.5T360-400Zm400 240H120q-33 0-56.5-23.5T40-240v-400q0-17 11.5-28.5T80-680q17 0 28.5 11.5T120-640v400h640q17 0 28.5 11.5T800-200q0 17-11.5 28.5T760-160ZM280-400v-320 320Z"),
            Map.entry("person_add", "M720-520h-80q-17 0-28.5-11.5T600-560q0-17 11.5-28.5T640-600h80v-80q0-17 11.5-28.5T760-720q17 0 28.5 11.5T800-680v80h80q17 0 28.5 11.5T920-560q0 17-11.5 28.5T880-520h-80v80q0 17-11.5 28.5T760-400q-17 0-28.5-11.5T720-440v-80Zm-360 40q-66 0-113-47t-47-113q0-66 47-113t113-47q66 0 113 47t47 113q0 66-47 113t-113 47ZM40-240v-32q0-34 17.5-62.5T104-378q62-31 126-46.5T360-440q66 0 130 15.5T616-378q29 15 46.5 43.5T680-272v32q0 33-23.5 56.5T600-160H120q-33 0-56.5-23.5T40-240Zm80 0h480v-32q0-11-5.5-20T580-306q-54-27-109-40.5T360-360q-56 0-111 13.5T140-306q-9 5-14.5 14t-5.5 20v32Zm240-320q33 0 56.5-23.5T440-640q0-33-23.5-56.5T360-720q-33 0-56.5 23.5T280-640q0 33 23.5 56.5T360-560Zm0-80Zm0 400Z"),
            Map.entry("point_of_sale", "M280-640q-33 0-56.5-23.5T200-720v-80q0-33 23.5-56.5T280-880h400q33 0 56.5 23.5T760-800v80q0 33-23.5 56.5T680-640H280Zm40-80h320q16 0 22.5-14.5T680-760q0-17-11.5-28.5T640-800H320q-17 0-28.5 11.5T280-760q11 11 17.5 25.5T320-720ZM160-80q-33 0-56.5-23.5T80-160v-40h800v40q0 33-23.5 56.5T800-80H160ZM80-240l139-313q10-22 30-34.5t43-12.5h376q23 0 43 12.5t30 34.5l139 313H80Zm260-80h40q8 0 14-6t6-14q0-8-6-14t-14-6h-40q-8 0-14 6t-6 14q0 8 6 14t14 6Zm0-80h40q8 0 14-6t6-14q0-8-6-14t-14-6h-40q-8 0-14 6t-6 14q0 8 6 14t14 6Zm0-80h40q8 0 14-6t6-14q0-8-6-14t-14-6h-40q-8 0-14 6t-6 14q0 8 6 14t14 6Zm120 160h40q8 0 14-6t6-14q0-8-6-14t-14-6h-40q-8 0-14 6t-6 14q0 8 6 14t14 6Zm0-80h40q8 0 14-6t6-14q0-8-6-14t-14-6h-40q-8 0-14 6t-6 14q0 8 6 14t14 6Zm0-80h40q8 0 14-6t6-14q0-8-6-14t-14-6h-40q-8 0-14 6t-6 14q0 8 6 14t14 6Zm120 160h40q8 0 14-6t6-14q0-8-6-14t-14-6h-40q-8 0-14 6t-6 14q0 8 6 14t14 6Zm0-80h40q8 0 14-6t6-14q0-8-6-14t-14-6h-40q-8 0-14 6t-6 14q0 8 6 14t14 6Zm0-80h40q8 0 14-6t6-14q0-8-6-14t-14-6h-40q-8 0-14 6t-6 14q0 8 6 14t14 6Z"),
            Map.entry("print", "M320-120q-33 0-56.5-23.5T240-200v-80h-80q-33 0-56.5-23.5T80-360v-160q0-51 35-85.5t85-34.5h560q51 0 85.5 34.5T880-520v160q0 33-23.5 56.5T800-280h-80v80q0 33-23.5 56.5T640-120H320ZM160-360h80q0-33 23.5-56.5T320-440h320q33 0 56.5 23.5T720-360h80v-160q0-17-11.5-28.5T760-560H200q-17 0-28.5 11.5T160-520v160Zm480-280v-120H320v120h-80v-120q0-33 23.5-56.5T320-840h320q33 0 56.5 23.5T720-760v120h-80Zm80 180q17 0 28.5-11.5T760-500q0-17-11.5-28.5T720-540q-17 0-28.5 11.5T680-500q0 17 11.5 28.5T720-460Zm-80 260v-160H320v160h320ZM160-560h640-640Z"),
            Map.entry("receipt_long", "M240-80q-50 0-85-35t-35-85v-80q0-17 11.5-28.5T160-320h80v-536q0-7 6-9.5t11 2.5l29 29q6 6 14 6t14-6l32-32q6-6 14-6t14 6l32 32q6 6 14 6t14-6l32-32q6-6 14-6t14 6l32 32q6 6 14 6t14-6l32-32q6-6 14-6t14 6l32 32q6 6 14 6t14-6l32-32q6-6 14-6t14 6l32 32q6 6 14 6t14-6l29-29q5-5 11-2.5t6 9.5v656q0 50-35 85t-85 35H240Zm480-80q17 0 28.5-11.5T760-200v-560H320v440h320q17 0 28.5 11.5T680-280v80q0 17 11.5 28.5T720-160ZM400-680h160q17 0 28.5 11.5T600-640q0 17-11.5 28.5T560-600H400q-17 0-28.5-11.5T360-640q0-17 11.5-28.5T400-680Zm0 120h160q17 0 28.5 11.5T600-520q0 17-11.5 28.5T560-480H400q-17 0-28.5-11.5T360-520q0-17 11.5-28.5T400-560Zm280-40q-17 0-28.5-11.5T640-640q0-17 11.5-28.5T680-680q17 0 28.5 11.5T720-640q0 17-11.5 28.5T680-600Zm0 120q-17 0-28.5-11.5T640-520q0-17 11.5-28.5T680-560q17 0 28.5 11.5T720-520q0 17-11.5 28.5T680-480ZM240-160h360v-80H200v40q0 17 11.5 28.5T240-160Zm-40 0v-80 80Z"),
            Map.entry("refresh", "M480-160q-134 0-227-93t-93-227q0-134 93-227t227-93q69 0 132 28.5T720-690v-70q0-17 11.5-28.5T760-800q17 0 28.5 11.5T800-760v200q0 17-11.5 28.5T760-520H560q-17 0-28.5-11.5T520-560q0-17 11.5-28.5T560-600h128q-32-56-87.5-88T480-720q-100 0-170 70t-70 170q0 100 70 170t170 70q68 0 124.5-34.5T692-367q8-14 22.5-19.5t29.5-.5q16 5 23 21t-1 30q-41 80-117 128t-169 48Z"),
            Map.entry("remove", "M240-440q-17 0-28.5-11.5T200-480q0-17 11.5-28.5T240-520h480q17 0 28.5 11.5T760-480q0 17-11.5 28.5T720-440H240Z"),
            Map.entry("restaurant", "M280-600v-240q0-17 11.5-28.5T320-880q17 0 28.5 11.5T360-840v240h40v-240q0-17 11.5-28.5T440-880q17 0 28.5 11.5T480-840v240q0 56-34.5 98T360-446v326q0 17-11.5 28.5T320-80q-17 0-28.5-11.5T280-120v-326q-51-14-85.5-56T160-600v-240q0-17 11.5-28.5T200-880q17 0 28.5 11.5T240-840v240h40Zm400 200h-80q-17 0-28.5-11.5T560-440v-240q0-70 51.5-135T718-880q18 0 30 14t12 33v713q0 17-11.5 28.5T720-80q-17 0-28.5-11.5T680-120v-280Z"),
            Map.entry("schedule", "M520-496v-144q0-17-11.5-28.5T480-680q-17 0-28.5 11.5T440-640v159q0 8 3 15.5t9 13.5l132 132q11 11 28 11t28-11q11-11 11-28t-11-28L520-496ZM480-80q-83 0-156-31.5T197-197q-54-54-85.5-127T80-480q0-83 31.5-156T197-763q54-54 127-85.5T480-880q83 0 156 31.5T763-763q54 54 85.5 127T880-480q0 83-31.5 156T763-197q-54 54-127 85.5T480-80Zm0-400Zm0 320q133 0 226.5-93.5T800-480q0-133-93.5-226.5T480-800q-133 0-226.5 93.5T160-480q0 133 93.5 226.5T480-160Z"),
            Map.entry("search", "M380-320q-109 0-184.5-75.5T120-580q0-109 75.5-184.5T380-840q109 0 184.5 75.5T640-580q0 44-14 83t-38 69l224 224q11 11 11 28t-11 28q-11 11-28 11t-28-11L532-372q-30 24-69 38t-83 14Zm0-80q75 0 127.5-52.5T560-580q0-75-52.5-127.5T380-760q-75 0-127.5 52.5T200-580q0 75 52.5 127.5T380-400Z"),
            Map.entry("sell", "M856-390 570-104q-12 12-27 18t-30 6q-15 0-30-6t-27-18L103-457q-11-11-17-25.5T80-513v-287q0-33 23.5-56.5T160-880h287q16 0 31 6.5t26 17.5l352 353q12 12 17.5 27t5.5 30q0 15-5.5 29.5T856-390ZM513-160l286-286-353-354H160v286l353 354ZM260-640q25 0 42.5-17.5T320-700q0-25-17.5-42.5T260-760q-25 0-42.5 17.5T200-700q0 25 17.5 42.5T260-640Zm220 160Z"),
            Map.entry("storefront", "M201-120q-33 0-56.5-23.5T121-200v-318q-23-21-35.5-54t-.5-72l42-136q8-26 28.5-43t47.5-17h556q27 0 47 16.5t29 43.5l42 136q12 39-.5 71T841-518v318q0 33-23.5 56.5T761-120H201Zm368-440q27 0 41-18.5t11-41.5l-22-140h-78v148q0 21 14 36.5t34 15.5Zm-180 0q23 0 37.5-15.5T441-612v-148h-78l-22 140q-4 24 10.5 42t37.5 18Zm-178 0q18 0 31.5-13t16.5-33l22-154h-78l-40 134q-6 20 6.5 43t41.5 23Zm540 0q29 0 42-23t6-43l-42-134h-76l22 154q3 20 16.5 33t31.5 13ZM201-200h560v-282q-5 2-6.5 2H751q-27 0-47.5-9T663-518q-18 18-41 28t-49 10q-27 0-50.5-10T481-518q-17 18-39.5 28T393-480q-29 0-52.5-10T299-518q-21 21-41.5 29.5T211-480h-4.5q-2.5 0-5.5-2v282Zm560 0H201h560Z"),
            Map.entry("takeout_dining", "M312-240h338l19-280H292l20 280Zm-26-360h389l3-50-112-110H394L282-650l4 50Zm-76 68L108-634q-11-11-11-28t11-28q11-11 28-11t28 11l38 38v-8q2-13 7.5-24t14.5-20l113-113q11-11 25.5-17t30.5-6h174q16 0 30.5 6t25.5 17l113 113q9 9 14.5 20.5T758-659v7l38-38q11-11 28-11t28 11q11 11 11 28t-11 28L750-532H210Zm438 372H312q-32 0-55-21t-25-53l-22-298h540l-22 298q-2 32-25 53t-55 21ZM480-600Zm1 80Z"),
            Map.entry("visibility", "M480-320q75 0 127.5-52.5T660-500q0-75-52.5-127.5T480-680q-75 0-127.5 52.5T300-500q0 75 52.5 127.5T480-320Zm0-72q-45 0-76.5-31.5T372-500q0-45 31.5-76.5T480-608q45 0 76.5 31.5T588-500q0 45-31.5 76.5T480-392Zm0 192q-134 0-244.5-72T61-462q-5-9-7.5-18.5T51-500q0-10 2.5-19.5T61-538q64-118 174.5-190T480-800q134 0 244.5 72T899-538q5 9 7.5 18.5T909-500q0 10-2.5 19.5T899-462q-64 118-174.5 190T480-200Zm0-300Zm0 220q113 0 207.5-59.5T832-500q-50-101-144.5-160.5T480-720q-113 0-207.5 59.5T128-500q50 101 144.5 160.5T480-280Z"),
            Map.entry("visibility_off", "M607-627q29 29 42.5 66t9.5 76q0 15-11 25.5T622-449q-15 0-25.5-10.5T586-485q5-26-3-50t-25-41q-17-17-41-26t-51-4q-15 0-25.5-11T430-643q0-15 10.5-25.5T466-679q38-4 75 9.5t66 42.5Zm-127-93q-19 0-37 1.5t-36 5.5q-17 3-30.5-5T358-742q-5-16 3.5-31t24.5-18q23-5 46.5-7t47.5-2q137 0 250.5 72T904-534q4 8 6 16.5t2 17.5q0 9-1.5 17.5T905-466q-18 40-44.5 75T802-327q-12 11-28 9t-26-16q-10-14-8.5-30.5T753-392q24-23 44-50t35-58q-50-101-144.5-160.5T480-720Zm0 520q-134 0-245-72.5T60-463q-5-8-7.5-17.5T50-500q0-10 2-19t7-18q20-40 46.5-76.5T166-680l-83-84q-11-12-10.5-28.5T84-820q11-11 28-11t28 11l680 680q11 11 11.5 27.5T820-84q-11 11-28 11t-28-11L624-222q-35 11-71 16.5t-73 5.5ZM222-624q-29 26-53 57t-41 67q50 101 144.5 160.5T480-280q20 0 39-2.5t39-5.5l-36-38q-11 3-21 4.5t-21 1.5q-75 0-127.5-52.5T300-500q0-11 1.5-21t4.5-21l-84-82Zm319 93Zm-151 75Z"),
            Map.entry("warning", "M109-120q-11 0-20-5.5T75-140q-5-9-5.5-19.5T75-180l370-640q6-10 15.5-15t19.5-5q10 0 19.5 5t15.5 15l370 640q6 10 5.5 20.5T885-140q-5 9-14 14.5t-20 5.5H109Zm69-80h604L480-720 178-200Zm302-40q17 0 28.5-11.5T520-280q0-17-11.5-28.5T480-320q-17 0-28.5 11.5T440-280q0 17 11.5 28.5T480-240Zm0-120q17 0 28.5-11.5T520-400v-120q0-17-11.5-28.5T480-560q-17 0-28.5 11.5T440-520v120q0 17 11.5 28.5T480-360Zm0-100Z"));

        public static String path(String name){
            String d = PATHS.get(name);
            if (d == null) throw new IllegalArgumentException("Missing icon: " + name);
            return d;
        }
    }

    /** Lets the user pick the part of a picture to keep, then saves that part at full resolution. SQUARE crops are circles. */
    public static final class ImageCropper {
        public static final double SQUARE = 1, CARD = 16.0 / 10;
        private static final double VIEW_W = 460, VIEW_H = 340;

        private ImageCropper(){}

        /** Shows the crop dialog; returns a temporary PNG of the chosen area, or null if cancelled. */
        public static Path crop(POSCAFE app, File file, double aspect, String title){
            BufferedImage source;
            try {
                source = ImageIO.read(file);
            } catch (IOException e) {
                throw new UncheckedIOException("Cannot read picture", e);
            }
            if (source == null) throw new IllegalArgumentException("That file is not a picture we can open. Use PNG, JPG or GIF.");
            int iw = source.getWidth(), ih = source.getHeight();
            double scale = Math.min(VIEW_W / iw, VIEW_H / ih);
            double vw = iw * scale, vh = ih * scale;

            ImageView view = new ImageView(new Image(file.toURI().toString()));
            view.setFitWidth(vw);
            view.setFitHeight(vh);
            view.setSmooth(true);

            double maxW = Math.min(vw, vh * aspect);
            Rectangle frame = new Rectangle(maxW, maxW / aspect);
            frame.setX((vw - frame.getWidth()) / 2);
            frame.setY((vh - frame.getHeight()) / 2);
            frame.setFill(Color.TRANSPARENT);
            frame.setStroke(Color.WHITE);
            frame.setStrokeWidth(2);
            frame.setStrokeType(StrokeType.INSIDE);
            frame.setCursor(Cursor.MOVE);
            boolean round = aspect == SQUARE;
            if (round) {
                // a rectangle whose corner arcs equal its size is a circle
                frame.arcWidthProperty().bind(frame.widthProperty());
                frame.arcHeightProperty().bind(frame.heightProperty());
            }

            Pane canvas = new Pane(view, new Rectangle(), frame);
            canvas.setMinSize(vw, vh);
            canvas.setMaxSize(vw, vh);
            Runnable shade = () -> {
                Rectangle hole = new Rectangle(frame.getX(), frame.getY(), frame.getWidth(), frame.getHeight());
                hole.setArcWidth(frame.getArcWidth());
                hole.setArcHeight(frame.getArcHeight());
                Shape dark = Shape.subtract(new Rectangle(vw, vh), hole);
                dark.setFill(Color.rgb(0, 0, 0, 0.55));
                dark.setMouseTransparent(true);
                canvas.getChildren().set(1, dark);
            };
            shade.run();

            double[] grab = new double[2];
            frame.setOnMousePressed(e -> {
                grab[0] = e.getX() - frame.getX();
                grab[1] = e.getY() - frame.getY();
            });
            frame.setOnMouseDragged(e -> {
                frame.setX(clamp(e.getX() - grab[0], vw - frame.getWidth()));
                frame.setY(clamp(e.getY() - grab[1], vh - frame.getHeight()));
                shade.run();
            });

            // zoom = fraction of the largest frame that fits; keeps the frame centred where it was
            Slider zoom = new Slider(0.15, 1, 1);
            HBox.setHgrow(zoom, Priority.ALWAYS);
            zoom.setAccessibleText("Zoom");
            zoom.valueProperty().addListener((obs, old, now) -> {
                double cx = frame.getX() + frame.getWidth() / 2, cy = frame.getY() + frame.getHeight() / 2;
                frame.setWidth(maxW * now.doubleValue());
                frame.setHeight(frame.getWidth() / aspect);
                frame.setX(clamp(cx - frame.getWidth() / 2, vw - frame.getWidth()));
                frame.setY(clamp(cy - frame.getHeight() / 2, vh - frame.getHeight()));
                shade.run();
            });
            canvas.setOnScroll(e -> zoom.setValue(zoom.getValue() - e.getDeltaY() / 800));

            VBox body = new VBox(16);
            Modal modal = new Modal(app, body, 520);
            Button cancel = UI.button("Cancel", "btn-ghost", () -> modal.close(false));
            Button use = UI.button("check_circle", "Use Picture", "btn-primary", () -> modal.close(true));
            use.setDefaultButton(true);
            body.getChildren().addAll(
                Modal.header("edit", title, (round ? "Drag the circle" : "Drag the frame") + " to choose what shows. Zoom with the slider or scroll wheel.", false),
                new StackPane(canvas),
                UI.row(10, UI.label("Zoom", "muted", "small"), zoom),
                Modal.buttons(cancel, use));
            if (!modal.showAndWait()) return null;

            int x = (int) Math.round(frame.getX() / scale), y = (int) Math.round(frame.getY() / scale);
            int w = Math.max(1, Math.min(iw - x, (int) Math.round(frame.getWidth() / scale)));
            int h = Math.max(1, Math.min(ih - y, (int) Math.round(frame.getHeight() / scale)));
            return save(source, x, y, w, h, round);
        }

        /** Copies the area to a temp PNG; round leaves everything outside the circle transparent. */
        static Path save(BufferedImage source, int x, int y, int w, int h, boolean round){
            BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = out.createGraphics();
            if (round) {
                // paint a smooth circle mask, then draw the picture only where the mask is
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.fill(new Ellipse2D.Double(0, 0, w, h));
                g.setComposite(AlphaComposite.SrcIn);
            }
            g.drawImage(source.getSubimage(x, y, w, h), 0, 0, null);
            g.dispose();
            try {
                Path tmp = Files.createTempFile("capera-crop-", ".png");
                tmp.toFile().deleteOnExit();
                ImageIO.write(out, "png", tmp.toFile());
                return tmp;
            } catch (IOException e) {
                throw new UncheckedIOException("Cannot save cropped picture", e);
            }
        }

        private static double clamp(double value, double max){
            return Math.max(0, Math.min(max, value));
        }
    }

    /** Dashed area that takes a dropped picture file, or opens a file chooser when clicked. */
    public static class ImageDropZone extends VBox {
        /** preview is shown inside the zone; the caller keeps it up to date. */
        public ImageDropZone(POSCAFE app, String chooserTitle, Node preview, Consumer<File> onFile){
            super(8);
            setAlignment(Pos.CENTER);
            setPadding(new Insets(16));
            setMaxWidth(Double.MAX_VALUE);
            setCursor(Cursor.HAND);
            getStyleClass().add("drop-zone");
            getChildren().addAll(preview, UI.label("Drag a picture here, or click to browse", "oat", "small"), UI.label("PNG, JPG or GIF", "muted", "small"));

            Runnable browse = () -> {
                FileChooser chooser = new FileChooser();
                chooser.setTitle(chooserTitle);
                chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg", "*.gif"));
                File file = chooser.showOpenDialog(app.getStage());
                if (file != null) onFile.accept(file);
            };
            setOnMouseClicked(e -> browse.run());
            setFocusTraversable(true);
            setAccessibleRole(AccessibleRole.BUTTON);
            setAccessibleText(chooserTitle + ": drop a picture or press Enter to browse");
            setOnKeyPressed(e -> {
                if (e.getCode() == KeyCode.ENTER || e.getCode() == KeyCode.SPACE) browse.run();
            });

            setOnDragOver(e -> {
                if (imageFile(e.getDragboard()) != null) {
                    e.acceptTransferModes(TransferMode.COPY);
                    if (!getStyleClass().contains("drop-active")) getStyleClass().add("drop-active");
                }
                e.consume();
            });
            setOnDragExited(e -> getStyleClass().remove("drop-active"));
            setOnDragDropped(e -> {
                File file = imageFile(e.getDragboard());
                e.setDropCompleted(file != null);
                e.consume();
                // the crop dialog blocks, so open it after the drop gesture has finished
                if (file != null) Platform.runLater(() -> onFile.accept(file));
            });
        }

        static File imageFile(Dragboard board){
            if (!board.hasFiles()) return null;
            for (File f : board.getFiles()){
                if (f.getName().toLowerCase().matches(".*\\.(png|jpe?g|gif)")) return f;
            }
            return null;
        }
    }

    /** Round picture with a pencil on hover. Clicking opens a dialog to drop or browse a file, crop it to a circle, or reset it. */
    public static class PictureButton extends Button {
        private final double size;
        private final DoubleFunction<Node> view;
        private final Label pencil = new Label();

        /**
         * @param view    draws the current picture at a given size
         * @param custom  whether a custom picture is set (enables the reset button)
         * @param set     stores the cropped PNG
         * @param clear   goes back to no picture / the default
         */
        public PictureButton(POSCAFE app, String title, DoubleFunction<Node> view, BooleanSupplier custom, Consumer<Path> set, Runnable clear, String clearLabel){
            this(app, title, view, custom, set, clear, clearLabel, 72);
        }

        public PictureButton(POSCAFE app, String title, DoubleFunction<Node> view, BooleanSupplier custom, Consumer<Path> set, Runnable clear, String clearLabel, double size){
            this.view = view;
            this.size = size;
            pencil.setGraphic(UI.icon("edit", Math.max(22, size / 4)));
            pencil.setMinSize(size, size);
            pencil.setMaxSize(size, size);
            pencil.setAlignment(Pos.CENTER);
            pencil.setStyle("-fx-background-color: rgba(0, 0, 0, 0.55); -fx-background-radius: 999;");
            pencil.visibleProperty().bind(hoverProperty().or(focusedProperty()));
            setStyle("-fx-background-color: transparent; -fx-padding: 0; -fx-background-radius: 999;");
            setAccessibleText("Change " + title.toLowerCase());
            setTooltip(new Tooltip("Change " + title.toLowerCase()));
            redraw();
            setOnAction(e -> {
                openDialog(app, title, custom, set, clear, clearLabel);
                redraw();
                app.refreshBranding();
            });
        }

        private void redraw(){
            setGraphic(new StackPane(view.apply(size), pencil));
        }

        private void openDialog(POSCAFE app, String title, BooleanSupplier custom, Consumer<Path> set, Runnable clear, String clearLabel){
            VBox body = new VBox(16);
            Modal modal = new Modal(app, body, 420);
            StackPane preview = new StackPane(view.apply(120));
            Label message = UI.label("", "error-text");
            message.setWrapText(true);
            Button reset = UI.button("delete", clearLabel, "btn-ghost", () -> {});
            Runnable changed = () -> {
                preview.getChildren().setAll(view.apply(120));
                reset.setDisable(!custom.getAsBoolean());
                message.setText("");
            };
            changed.run();
            ImageDropZone choose = new ImageDropZone(app, "Choose a " + title.toLowerCase(), preview, file -> {
                try {
                    Path cropped = ImageCropper.crop(app, file, ImageCropper.SQUARE, "Crop " + title);
                    if (cropped == null) return;
                    set.accept(cropped);
                    changed.run();
                } catch (IllegalArgumentException | UncheckedIOException ex) {
                    message.setText("⚠  " + ex.getMessage());
                }
            });
            reset.setOnAction(e -> {
                clear.run();
                changed.run();
            });
            Button done = UI.button("Done", "btn-primary", () -> modal.close(true));
            done.setDefaultButton(true);
            HBox actions = UI.row(8, reset);
            actions.setAlignment(Pos.CENTER);
            body.getChildren().addAll(
                Modal.header("badge", title, "You can crop it to a circle after choosing.", false),
                choose, actions, message, Modal.buttons(done));
            modal.showAndWait();
        }
    }
}
