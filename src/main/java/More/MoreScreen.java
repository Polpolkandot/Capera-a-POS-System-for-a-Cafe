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
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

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
        Main.POSCAFE.PictureButton avatar = new Main.POSCAFE.PictureButton(app, "Profile Picture", size -> app.avatarView(name, size),
            () -> app.getSettings().getAvatarUrl(name) != null, file -> app.getSettings().setAvatar(name, file),
            () -> app.getSettings().clearAvatar(name), "Remove");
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
            if (!Modal.confirm(app, "edit", "Change Password?", "For " + app.getCurrentUser().getUsername(),
                "You will need the new password the next time you sign in.", "Change Password", false)) return;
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
