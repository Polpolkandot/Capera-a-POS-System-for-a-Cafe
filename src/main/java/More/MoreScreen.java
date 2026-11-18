package More;

import Admin.SettingsScreen;
import History.HistoryScreen.Order;
import History.HistoryScreen.OrderStore;
import History.HistoryScreen.Shift;
import Login.LogInScreen.Account;
import Main.POSCAFE.Modal;
import Main.POSCAFE.UI;
import Main.POSCAFE;
import Setup.SetupScreen;
import java.io.File;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.control.Tooltip;
import javafx.stage.FileChooser;

/** Staff only: their profile and password, the theme, printer status and system info. */
public class MoreScreen extends Main.POSCAFE.Screen {
    @Override
    public String getTitle(){
        return "More";
    }

    public MoreScreen(POSCAFE app){
        super(app);
        VBox header = new VBox(4,
            UI.label("MORE", "eyebrow"),
            UI.label("More", "display"),
            UI.label("Your profile, the look of the register, and system status", "muted"));

        VBox theme = SettingsScreen.section("APPEARANCE", "Theme", "Changes the look of this register for everyone who uses it.");
        theme.getChildren().add(SettingsScreen.themePicker(app, t -> {}));
        VBox left = new VBox(20, buildProfile(), theme);
        HBox.setHgrow(left, Priority.ALWAYS);
        VBox printer = SettingsScreen.printerCard(app, app::showMoreScreen);
        VBox right = new VBox(20, printer, buildSystemInfo());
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

    private VBox buildProfile(){
        Account me = app.getCurrentUser();
        String name = me.getUsername();
        // A pencil covers the picture on hover (or keyboard focus); clicking opens the picture dialog.
        Label pencil = new Label();
        pencil.setGraphic(UI.icon("edit", 22));
        pencil.setMinSize(72, 72);
        pencil.setMaxSize(72, 72);
        pencil.setAlignment(Pos.CENTER);
        pencil.setStyle("-fx-background-color: rgba(0, 0, 0, 0.55); -fx-background-radius: 999;");
        Button avatar = new Button();
        avatar.setGraphic(new StackPane(app.avatarView(name, 72), pencil));
        avatar.setStyle("-fx-background-color: transparent; -fx-padding: 0; -fx-background-radius: 999;");
        avatar.setAccessibleText("Change profile picture");
        avatar.setTooltip(new Tooltip("Change profile picture"));
        pencil.visibleProperty().bind(avatar.hoverProperty().or(avatar.focusedProperty()));
        avatar.setOnAction(e -> changePicture());
        VBox who = new VBox(4, UI.label(name, "headline"), UI.label("STAFF", "badge", "badge-sage"));
        Button password = UI.button("edit", "Change Password", "btn-ghost", this::changePassword);
        HBox top = UI.row(16, avatar, who, UI.spacer(), password);

        List<Order> mine = app.getOrders().between(LocalDate.now(), LocalDate.now()).stream()
            .filter(o -> o.getCashier().equalsIgnoreCase(name)).toList();
        Shift open = app.getShifts().current();
        GridPane stats = new GridPane();
        stats.setHgap(12);
        VBox[] tiles = {
            SettingsScreen.tile("sell", "YOUR SALES TODAY", Order.peso(OrderStore.sales(mine)), SettingsScreen.plural(mine.size(), "order", "orders")),
            SettingsScreen.tile("schedule", "SHIFT", open == null ? "No shift open" : open.getId(),
                open == null ? "Opens at the first sale" : "Open since " + open.getOpenedAt().format(DateTimeFormatter.ofPattern("h:mm a"))),
        };
        for (int i = 0; i < tiles.length; i++){
            ColumnConstraints half = new ColumnConstraints();
            half.setPercentWidth(50);
            stats.getColumnConstraints().add(half);
            stats.add(tiles[i], i, 0);
        }

        VBox box = SettingsScreen.section("PROFILE", "Your Account", "Signed in on this register.");
        box.getChildren().addAll(top, stats);
        return box;
    }

    private void changePicture(){
        String name = app.getCurrentUser().getUsername();
        VBox body = new VBox(16);
        Modal modal = new Modal(app, body, 420);
        StackPane preview = new StackPane(app.avatarView(name, 120));
        Label message = UI.label("", "error-text");
        message.setWrapText(true);
        Button remove = UI.button("delete", "Remove", "btn-ghost", () -> {});
        remove.setDisable(app.getSettings().getAvatarUrl(name) == null);
        Runnable changed = () -> {
            preview.getChildren().setAll(app.avatarView(name, 120));
            remove.setDisable(app.getSettings().getAvatarUrl(name) == null);
            message.setText("");
        };
        Button choose = UI.button("edit", "Choose Picture…", "btn-ghost", () -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Choose a profile picture");
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg", "*.gif"));
            File file = chooser.showOpenDialog(app.getStage());
            if (file == null) return;
            try {
                app.getSettings().setAvatar(name, file.toPath());
                changed.run();
            } catch (IllegalArgumentException | UncheckedIOException ex) {
                message.setText("\u26a0  " + ex.getMessage());
            }
        });
        remove.setOnAction(e -> {
            app.getSettings().clearAvatar(name);
            changed.run();
        });
        Button done = UI.button("Done", "btn-primary", () -> modal.close(true));
        done.setDefaultButton(true);
        HBox actions = UI.row(8, choose, remove);
        actions.setAlignment(Pos.CENTER);
        body.getChildren().addAll(
            Modal.header("badge", "Profile Picture", "Square pictures work best. It is shown in a circle.", false),
            preview, actions, message, Modal.buttons(done));
        modal.showAndWait();
        app.refreshBranding(); // top bar avatar
        app.showMoreScreen();
    }

    private void changePassword(){
        VBox body = new VBox(16);
        Modal modal = new Modal(app, body, 440);
        PasswordField current = new PasswordField();
        current.setPromptText("Current password");
        PasswordField next = new PasswordField();
        next.setPromptText("At least 4 characters");
        PasswordField again = new PasswordField();
        again.setPromptText("Type it again");
        Label error = UI.label("", "error-text");
        error.setWrapText(true);
        Button cancel = UI.button("Cancel", "btn-ghost", () -> modal.close(false));
        Button save = UI.button("check_circle", "Save", "btn-primary", () -> {
            if (!next.getText().equals(again.getText())) {
                error.setText("⚠  The new passwords do not match.");
                return;
            }
            String problem = app.changePassword(current.getText(), next.getText());
            if (problem != null) {
                error.setText("⚠  " + problem);
                return;
            }
            modal.close(true);
        });
        save.setDefaultButton(true);
        body.getChildren().addAll(
            Modal.header("edit", "Change Password", "For " + app.getCurrentUser().getUsername(), false),
            UI.field("Current password", UI.revealable(current)),
            UI.field("New password / PIN", UI.revealable(next)),
            UI.field("Confirm new password", UI.revealable(again)),
            error, Modal.buttons(cancel, save));
        javafx.application.Platform.runLater(current::requestFocus);
        if (!modal.showAndWait()) return;

        VBox done = new VBox(18);
        Modal ok = new Modal(app, done, 420);
        Button close = UI.button("OK", "btn-primary", () -> ok.close(true));
        close.setDefaultButton(true);
        done.getChildren().addAll(Modal.header("check_circle", "Password changed", "Use it next time you sign in.", false), Modal.buttons(close));
        ok.showAndWait();
    }

    private VBox buildSystemInfo(){
        Button guide = UI.button("receipt_long", "Quick Guide", "btn-ghost", () -> SetupScreen.showGuide(app));
        VBox box = SettingsScreen.section("ABOUT", "System Info", "Read live from this computer.");
        box.getChildren().addAll(
            UI.pair("Business", app.getSettings().getBusinessName(), "oat"),
            UI.pair("Version", "CaPera POS v2.4.0", "oat"),
            UI.pair("Java", System.getProperty("java.version"), "oat"),
            UI.pair("JavaFX", System.getProperty("javafx.runtime.version", "21"), "oat"),
            UI.pair("Products on the menu", String.valueOf(app.getInventory().countLive()), "oat"),
            UI.pair("Data folder", app.getSettings().getDataDir().getFileName() + "/", "oat"),
            guide);
        return box;
    }
}
