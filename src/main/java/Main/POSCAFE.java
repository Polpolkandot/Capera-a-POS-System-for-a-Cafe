package Main;

import Checkout.CheckoutScreen;
import History.HistoryScreen.OrderStore;
import History.HistoryScreen;
import Inventory.InventoryScreen.InventoryStore;
import Inventory.InventoryScreen;
import Login.LogInScreen.Account;
import Login.LogInScreen.AccountStore;
import Login.LogInScreen.Permission;
import Login.LogInScreen;
import Menu.MenuScreen;
import More.MoreScreen;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.Collection;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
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
import javafx.scene.input.KeyCode;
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
    public static final String STYLESHEET = POSCAFE.class.getResource("/capera.css").toExternalForm();

    private Stage stage;
    private Scene scene;
    private BorderPane shell;
    private Region dim;
    private HBox topBar;
    private HBox navBar;
    private Button posBtn, inventoryBtn, historyBtn, moreBtn;

    private AccountStore accounts;
    private InventoryStore inventory;
    private OrderStore orders;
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

    @Override
    public void start(Stage stage) {
        this.stage = stage;
        stage.setTitle("CaPera v1.0 beta");
        Path dataDir = Path.of("data");
        accounts = new AccountStore(dataDir);
        inventory = new InventoryStore(dataDir);
        orders = new OrderStore(dataDir, inventory);
        for (String weight : new String[]{"Regular", "SemiBold", "Bold", "ExtraBold"}){
            Font.loadFont(POSCAFE.class.getResourceAsStream("/fonts/PlusJakartaSans-" + weight + ".ttf"), 14);
        }
        shell = new BorderPane();
        dim = new Region();
        dim.getStyleClass().add("dim");
        dim.setVisible(false);
        scene = new Scene(new StackPane(shell, dim), 1280, 760);
        scene.getStylesheets().add(STYLESHEET);
        stage.setMinWidth(1100);
        stage.setMinHeight(700);
        stage.setScene(scene);
        showLogIn();
        stage.show();
    }
    public static void main(String[] args) {
        launch();

    }

    private void showScreen(Screen screen, Button active){
        stage.setTitle("CaPera \u2014 " + screen.getTitle());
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

    private boolean allowed(Permission permission){
        return currentUser != null && currentUser.can(permission);
    }

    public void showMenuScreen(){
        if (!allowed(Permission.TENDER)) return;
        CheckoutScreen checkout = new CheckoutScreen(this);
        MenuScreen menu = new MenuScreen(this, checkout);

        checkout.SetContent(menu.getView());

        showScreen(checkout, posBtn);
    }

    public void showInventoryScreen(){
        if (!allowed(Permission.CATALOG)) return;
        InventoryScreen inventory = new InventoryScreen(this);
        showScreen(inventory, inventoryBtn);
    }

    public void showHistoryScreen(){
        if (!allowed(Permission.HISTORY)) return;
        HistoryScreen history = new HistoryScreen(this);
        showScreen(history, historyBtn);
    }

    public void showMoreScreen(){
        if (!allowed(Permission.SETTINGS)) return;
        MoreScreen more = new MoreScreen(this);
        showScreen(more, moreBtn);
    }

    public Stage getStage(){
        return stage;
    }

    public AccountStore getAccounts(){
        return accounts;
    }

    public InventoryStore getInventory(){
        return inventory;
    }

    public OrderStore getOrders(){
        return orders;
    }

    public Account getCurrentUser(){
        return currentUser;
    }

    private void topBar(){
        Image logo = new Image("/logo.png");
        ImageView logoView = new ImageView(logo);
        logoView.setFitWidth(44);
        logoView.setFitHeight(44);
        logoView.setPreserveRatio(false);
        Rectangle logoClip = new Rectangle(44, 44);
        logoClip.setArcWidth(44);
        logoClip.setArcHeight(44);
        logoView.setClip(logoClip);

        HBox nameRow = UI.row(8, UI.label("CaPera", "title"), UI.label("POS", "badge"));
        VBox brandText = new VBox(1, nameRow, UI.label("Caf\u00e9 Point-of-Sale System", "muted", "small"));
        HBox brand = UI.row(12, logoView, brandText);

        String initials = currentUser.getUsername().substring(0, Math.min(2, currentUser.getUsername().length())).toUpperCase();
        Label avatar = UI.label(initials, "badge", "badge-peach");
        avatar.setMinSize(36, 36);
        avatar.setAlignment(Pos.CENTER);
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
        moreBtn = UI.button("more_horiz", "More", "nav-button", this::showMoreScreen);

        HBox pill = new HBox(4);
        pill.getStyleClass().add("nav-pill");

        if (allowed(Permission.TENDER)) pill.getChildren().add(posBtn);
        if (allowed(Permission.CATALOG)) pill.getChildren().add(inventoryBtn);
        if (allowed(Permission.HISTORY)) pill.getChildren().add(historyBtn);
        if (allowed(Permission.SETTINGS)) pill.getChildren().add(moreBtn);
        pill.setMaxWidth(Region.USE_PREF_SIZE);

        navBar = new HBox(pill);
        navBar.setAlignment(Pos.CENTER);
        navBar.getStyleClass().add("nav-bar");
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
        private static final Map<String, String> ICON_PATHS = new HashMap<>();
        private static final Pattern PATH_DATA = Pattern.compile(" d=\"([^\"]+)\"");

        public static Group icon(String name, double size){
            String d = ICON_PATHS.computeIfAbsent(name, n -> {
                try (InputStream in = UI.class.getResourceAsStream("/icons/" + n + ".svg")) {
                    if (in == null) throw new IllegalArgumentException("Missing icon: " + n);
                    Matcher m = PATH_DATA.matcher(new String(in.readAllBytes(), StandardCharsets.UTF_8));
                    if (!m.find()) throw new IllegalArgumentException("No path in icon: " + n);
                    return m.group(1);
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            });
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
            scene.getStylesheets().add(POSCAFE.STYLESHEET);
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
