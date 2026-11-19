package Admin;

import Login.LogInScreen.Account;
import Login.LogInScreen.AccountStore;
import Login.LogInScreen.ResetRequest;
import Login.LogInScreen.Role;
import Main.POSCAFE.Modal;
import Main.POSCAFE.UI;
import Main.POSCAFE;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

public class AccountsScreen extends Main.POSCAFE.Screen {
    @Override
    public String getTitle(){
        return "Accounts";
    }

    private final AccountStore accounts;
    private final GridPane table = new GridPane();
    private final Label countPill = UI.label("", "badge");
    private final Label messageLabel = new Label();

    public AccountsScreen(POSCAFE app){
        super(app);
        accounts = app.getAccounts();

        VBox header = new VBox(4,
            UI.label("PEOPLE", "eyebrow"),
            UI.label("Accounts", "display"),
            UI.label("Staff run the POS and close shifts. Admins manage the menu, sales history and settings.", "muted"));

        HBox body = new HBox(20, buildList(), buildCreateForm());
        VBox content = new VBox(24, header, body);
        if (!app.getResetRequests().all().isEmpty()) content.getChildren().add(1, buildRequests());
        content.setPadding(new Insets(24));
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        root.getChildren().add(scroll);
    }

    private VBox buildList(){
        VBox titles = new VBox(2, UI.label("All Accounts", "headline"), UI.label("Reset a forgotten PIN or remove someone who left.", "muted"));
        HBox top = UI.row(12, titles, UI.spacer(), countPill);
        table.setHgap(16);
        table.setVgap(4);
        ColumnConstraints grow = new ColumnConstraints();
        grow.setHgrow(Priority.ALWAYS);
        table.getColumnConstraints().addAll(grow, new ColumnConstraints());
        refreshTable();

        VBox box = new VBox(18, top, UI.divider(), table);
        box.getStyleClass().add("section");
        box.setPadding(new Insets(22));
        HBox.setHgrow(box, Priority.ALWAYS);
        return box;
    }

    private VBox buildRequests(){
        java.util.List<ResetRequest> requests = app.getResetRequests().all();
        VBox titles = new VBox(2, UI.label("Password Reset Requests", "headline"), UI.label("Staff who forgot their password. Set a new one, then tell them in person.", "muted"));
        VBox box = new VBox(12, UI.row(12, titles, UI.spacer(), UI.label(requests.size() + " open", "badge", "badge-amber")), UI.divider());
        java.time.format.DateTimeFormatter when = java.time.format.DateTimeFormatter.ofPattern("MMM d, h:mm a");
        for (ResetRequest r : requests.reversed()){
            Account account = accounts.find(r.username());
            VBox info = new VBox(2, UI.label(r.username(), "body-bold"),
                UI.label(r.requestedAt().format(when) + (r.note().isBlank() ? "" : "  \u2022  " + r.note()), "muted", "small"));
            Button reset = UI.button("edit", "Reset PIN", "btn-primary", () -> resetPassword(account));
            reset.setDisable(account == null);
            Button dismiss = UI.button("Dismiss", "btn-ghost", () -> {
                if (!Modal.confirm(app, "close", "Dismiss Request", "Password reset for " + r.username(),
                    r.username() + "'s request will be deleted and their password stays the same. They will have to ask again.", "Dismiss Request", true)) return;
                app.getResetRequests().resolve(r.username());
                app.showAccountsScreen();
            });
            HBox row = UI.row(12, UI.iconBadge("badge", 20, "stat-icon", "amber"), info, UI.spacer(), dismiss, reset);
            row.getStyleClass().add("list-row");
            box.getChildren().add(row);
        }
        box.getStyleClass().add("section");
        box.setPadding(new Insets(22));
        return box;
    }

    private VBox buildCreateForm(){
        TextField usernameInput = new TextField();
        usernameInput.setPromptText("barista_john");
        PasswordField pinInput = new PasswordField();
        pinInput.setPromptText("At least 4 characters");
        ComboBox<Role> roleInput = new ComboBox<>();
        roleInput.getItems().addAll(Role.STAFF, Role.ADMIN);
        roleInput.setValue(Role.STAFF);
        roleInput.setMaxWidth(Double.MAX_VALUE);
        roleInput.setCellFactory(list -> new RoleCell());
        roleInput.setButtonCell(new RoleCell());

        messageLabel.setWrapText(true);
        Button create = UI.button("person_add", "Add Account", "btn-primary", () -> {
            String username = usernameInput.getText().trim();
            // blank input skips the prompt so add() can explain what's missing
            if (!username.isEmpty() && !Modal.confirm(app, "person_add", "Add Account?", null,
                "Create a " + roleInput.getValue().getLabel().toLowerCase() + " account for \"" + username + "\"?", "Add Account", false)) return;
            String error = accounts.add(username, pinInput.getText(), roleInput.getValue());
            if (error != null) {
                showMessage(error, false);
                return;
            }
            showMessage("Added " + usernameInput.getText().trim() + ".", true);
            usernameInput.clear();
            pinInput.clear();
            roleInput.setValue(Role.STAFF);
            refreshTable();
        });
        create.setMaxWidth(Double.MAX_VALUE);

        VBox form = new VBox(14,
            UI.label("NEW ACCOUNT", "eyebrow"),
            UI.label("Add Someone", "headline"),
            UI.field("Username", usernameInput),
            UI.field("Password / PIN", UI.revealable(pinInput)),
            UI.field("Role", roleInput),
            messageLabel, create);
        form.getStyleClass().add("section");
        form.setPadding(new Insets(22));
        form.setPrefWidth(360);
        form.setMinWidth(300);
        return form;
    }

    private void refreshTable(){
        table.getChildren().clear();
        table.add(UI.label("USER", "table-header"), 0, 0);
        table.add(UI.label("ROLE", "table-header"), 1, 0);
        int row = 1;
        for (Account account : accounts.all()){
            String name = account.getUsername();
            Label avatar = UI.label(name.substring(0, Math.min(2, name.length())).toUpperCase(), "badge", "badge-peach");
            avatar.setMinSize(34, 34);
            avatar.setAlignment(Pos.CENTER);
            boolean you = name.equals(app.getCurrentUser().getUsername());
            HBox user = UI.row(10, avatar, new VBox(1, UI.label(name, "body-bold"), UI.label(you ? "You" : "@" + name, "muted", "small")));

            Label role = UI.label(account.isAdmin() ? "ADMIN" : "STAFF", "badge", account.isAdmin() ? "badge-amber" : "badge-sage");
            Button reset = UI.button("edit", "Reset PIN", "btn-ghost", () -> resetPassword(account));
            Button remove = UI.button("delete", "Remove", "btn-danger", () -> {
                if (!Modal.confirm(app, "delete", "Remove Account", "Remove " + name + " from this register",
                    name + " will no longer be able to sign in. This cannot be undone.", "Remove Account", true)) return;
                String error = accounts.remove(name, app.getCurrentUser());
                if (error != null) {
                    showMessage(error, false);
                    return;
                }
                app.getResetRequests().resolve(name);
                refreshTable();
                showMessage("Removed " + name + ".", true);
            });
            remove.setDisable(you);

            Node[] cells = {user, role, UI.row(8, reset, remove)};
            for (int c = 0; c < cells.length; c++){
                GridPane.setMargin(cells[c], new Insets(10, 0, 10, 0));
                table.add(cells[c], c, row);
            }
            row++;
        }
        int count = accounts.all().size();
        countPill.setText(count + (count == 1 ? " account" : " accounts"));
    }

    private void resetPassword(Account account){
        VBox body = new VBox(16);
        Modal modal = new Modal(app, body, 420);
        PasswordField pin = new PasswordField();
        pin.setPromptText("At least 4 characters");
        Label error = UI.label("", "error-text");
        Button cancel = UI.button("Cancel", "btn-ghost", () -> modal.close(false));
        Button save = UI.button("check_circle", "Save", "btn-primary", () -> {
            if (!Modal.confirm(app, "edit", "Change Password?", "For " + account.getUsername(),
                "Their old password will stop working. Tell them the new one in person.", "Change Password", false)) return;
            String problem = accounts.resetPassword(account.getUsername(), pin.getText());
            if (problem != null) {
                error.setText("⚠  " + problem);
                return;
            }
            modal.close(true);
        });
        save.setDefaultButton(true);
        body.getChildren().addAll(
            Modal.header("edit", "Reset PIN", "New password for " + account.getUsername(), false),
            UI.field("New password / PIN", UI.revealable(pin)), error, Modal.buttons(cancel, save));
        javafx.application.Platform.runLater(pin::requestFocus);
        if (!modal.showAndWait()) return;
        if (app.getResetRequests().all().stream().anyMatch(r -> r.username().equalsIgnoreCase(account.getUsername()))) {
            app.getResetRequests().resolve(account.getUsername());
            app.showAccountsScreen();
            return;
        }
        showMessage("Password for " + account.getUsername() + " was changed.", true);
    }

    private void showMessage(String text, boolean success){
        messageLabel.setText(text);
        messageLabel.getStyleClass().setAll("label", "small", success ? "sage" : "danger");
    }

    private static class RoleCell extends javafx.scene.control.ListCell<Role> {
        @Override
        protected void updateItem(Role role, boolean empty){
            super.updateItem(role, empty);
            setText(empty || role == null ? null : role.getLabel());
        }
    }
}
