package More;

import Login.LogInScreen.Account;
import Login.LogInScreen.AccountStore;
import Login.LogInScreen.Permission;
import Login.LogInScreen.Role;
import Main.POSCAFE.UI;
import Main.POSCAFE;
import java.util.EnumSet;
import java.util.Set;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.print.Printer;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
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

public class MoreScreen extends Main.POSCAFE.Screen{
    @Override
    public String getTitle(){
        return "More";
    }

    private GridPane table;
    private Label countPill;
    private Label messageLabel;
    private AccountStore accounts;

    public MoreScreen(POSCAFE app){
        super(app);
        accounts = app.getAccounts();

        VBox content = new VBox(24);
        content.setPadding(new Insets(24));
        content.getChildren().addAll(buildHeader(), buildAppInfo(), buildPrinterStatus());

        if (app.getCurrentUser().isAdmin()) {
            HBox body = new HBox(20, buildStaffManagement(), buildCreateAccount());
            content.getChildren().add(body);
        }

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        root.getChildren().add(scroll);
    }

    private VBox buildHeader(){
        return new VBox(4,
            UI.label("CONFIGURATION & ROLES", "eyebrow"),
            UI.label("More", "display"),
            UI.label("System information and staff accounts", "muted"));
    }

    private HBox buildAppInfo(){
        VBox info = new VBox(6,
            UI.row(10, UI.label("CaPera v2.4.0", "headline"), UI.label("JavaFX", "badge")),
            UI.label("Café point-of-sale • cash register • data saved locally in the data/ folder", "muted"));
        Label signedIn = UI.label("Signed in as " + app.getCurrentUser().getUsername(), "badge", "badge-sage");
        HBox panel = UI.row(20, info, UI.spacer(), signedIn);
        panel.getStyleClass().add("section");
        panel.setPadding(new Insets(22));
        return panel;
    }

    private HBox buildPrinterStatus(){
        Printer printer = Printer.getDefaultPrinter();
        int installed = Printer.getAllPrinters().size();
        Label status = printer != null ? UI.label("Ready", "badge", "badge-sage") : UI.label("Not connected", "badge", "badge-danger");
        String detail = printer != null
            ? "Default printer \u2022 " + installed + " printer" + (installed == 1 ? "" : "s") + " installed"
            : installed > 0 ? installed + " printer(s) installed, but none is set as default" : "Connect a printer and set it as the system default";

        VBox text = new VBox(2,
            UI.label("THERMAL PRINTER", "eyebrow"),
            UI.label(printer != null ? printer.getName() : "No printer found", "title"),
            UI.label(detail, "muted", "small"));
        Label icon = UI.iconBadge("print", 22, "stat-icon");
        if (printer == null) icon.getStyleClass().add("danger");

        Button recheck = UI.button("refresh", "Check again", "btn-ghost", app::showMoreScreen);
        HBox panel = UI.row(16, icon, text, UI.spacer(), status, recheck);
        panel.getStyleClass().add("section");
        panel.setPadding(new Insets(20, 22, 20, 22));
        return panel;
    }

    private VBox buildStaffManagement(){
        VBox titles = new VBox(2, UI.label("Staff Management", "headline"), UI.label("Add, manage roles, or remove user accounts.", "muted"));
        countPill = UI.label("", "badge");
        HBox top = UI.row(12, titles, UI.spacer(), countPill);

        table = new GridPane();
        table.setHgap(16);
        table.setVgap(4);

        ColumnConstraints grow = new ColumnConstraints();
        grow.setHgrow(Priority.ALWAYS);
        table.getColumnConstraints().addAll(grow, new ColumnConstraints(), grow);
        refreshStaffTable();

        VBox box = new VBox(18, top, UI.divider(), table);
        box.getStyleClass().add("section");
        box.setPadding(new Insets(22));
        HBox.setHgrow(box, Priority.ALWAYS);
        return box;
    }

    private VBox buildCreateAccount(){
        TextField usernameInput = new TextField();
        usernameInput.setPromptText("barista_john");
        PasswordField pinInput = new PasswordField();
        pinInput.setPromptText("PIN / password");

        ComboBox<String> roleInput = new ComboBox<>();
        roleInput.getItems().addAll(Role.STAFF.getLabel(), Role.ADMIN.getLabel());
        roleInput.setValue(Role.STAFF.getLabel());
        roleInput.setMaxWidth(Double.MAX_VALUE);

        CheckBox tender = new CheckBox("Take orders & payments");
        tender.setSelected(true);
        CheckBox history = new CheckBox("View order history & receipts");
        history.setSelected(true);
        CheckBox catalog = new CheckBox("Edit product catalog & prices");
        CheckBox settings = new CheckBox("System settings & staff");
        CheckBox[] boxes = {tender, history, catalog, settings};

        roleInput.valueProperty().addListener((obs, old, now) -> {
            boolean admin = Role.fromLabel(now) == Role.ADMIN;
            for (CheckBox cb : boxes){
                if (admin) cb.setSelected(true);
                cb.setDisable(admin);
            }
        });

        messageLabel = new Label();
        messageLabel.setWrapText(true);

        Button create = UI.button("person_add", "Add Account", "btn-primary", () -> addAccount(usernameInput, pinInput, roleInput, tender, history, catalog, settings));
        create.setMaxWidth(Double.MAX_VALUE);

        VBox permissions = new VBox(10, UI.label("Permissions", "field-label"), tender, history, catalog, settings);

        VBox formPanel = new VBox(14,
            UI.label("PROVISIONING", "eyebrow"),
            UI.label("Add New Staff Account", "headline"),
            UI.label("Set credentials, role, and permissions.", "muted"),
            UI.field("Username", usernameInput),
            UI.field("Password / PIN", UI.revealable(pinInput)),
            UI.field("Role", roleInput),
            permissions, messageLabel, create);
        formPanel.getStyleClass().add("section");
        formPanel.setPadding(new Insets(22));
        formPanel.setPrefWidth(360);
        formPanel.setMinWidth(300);
        return formPanel;
    }

    private void addAccount(TextField usernameInput, PasswordField pinInput, ComboBox<String> roleInput, CheckBox tender, CheckBox history, CheckBox catalog, CheckBox settings){
        Set<Permission> permissions = EnumSet.noneOf(Permission.class);
        if (tender.isSelected()) permissions.add(Permission.TENDER);
        if (history.isSelected()) permissions.add(Permission.HISTORY);
        if (catalog.isSelected()) permissions.add(Permission.CATALOG);
        if (settings.isSelected()) permissions.add(Permission.SETTINGS);

        String error = accounts.add(usernameInput.getText().trim(), pinInput.getText(), Role.fromLabel(roleInput.getValue()), permissions);
        if (error != null) {
            showMessage(error, false);
            return;
        }

        refreshStaffTable();
        showMessage("Account created successfully.", true);

        usernameInput.clear();
        pinInput.clear();
        roleInput.setValue(Role.STAFF.getLabel());
        tender.setSelected(true);
        history.setSelected(true);
        catalog.setSelected(false);
        settings.setSelected(false);
    }

    private void refreshStaffTable(){
        table.getChildren().clear();
        String[] headers = {"USER", "ROLE", "PERMISSIONS", ""};
        for (int i = 0; i < headers.length; i++) {
            table.add(UI.label(headers[i], "table-header"), i, 0);
        }

        int row = 1;
        for (Account account : accounts.all()){
            String name = account.getUsername();
            Label avatar = UI.label(name.substring(0, Math.min(2, name.length())).toUpperCase(), "badge", "badge-peach");
            avatar.setMinSize(34, 34);
            avatar.setAlignment(Pos.CENTER);
            HBox user = UI.row(10, avatar, new VBox(1, UI.label(name, "body-bold"), UI.label("@" + name, "muted", "small")));

            Label role = UI.label(account.getRole().name(), "badge", account.isAdmin() ? "badge-amber" : "badge-sage");
            Label permissions = UI.label(account.getPermissionsText(), "oat", "small");
            permissions.setWrapText(true);

            Button removeButton = UI.button("delete", "Remove", "btn-danger", () -> {
                String error = accounts.remove(account.getUsername(), app.getCurrentUser());
                if (error != null) {
                    showMessage(error, false);
                    return;
                }
                refreshStaffTable();
                showMessage("Removed " + account.getUsername() + ".", true);
            });

            Node[] cells = {user, role, permissions, removeButton};
            for (int c = 0; c < cells.length; c++){
                GridPane.setMargin(cells[c], new Insets(10, 0, 10, 0));
                table.add(cells[c], c, row);
            }
            row++;
        }
        int count = accounts.all().size();
        countPill.setText(count + (count == 1 ? " account" : " accounts"));
    }

    private void showMessage(String text, boolean success){
        messageLabel.setText(text);
        messageLabel.getStyleClass().setAll("label", "small", success ? "sage" : "danger");
    }
}
