package More;
import Main.POSCAFE;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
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
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;


public class MoreScreen extends Main.POSCAFE.Screen{
    private GridPane table;
    private Label countPill;
    private Label messageLabel;
    private int accountCount = 0;

    private String PAGE_BACKGROUND_COLOR = "-fx-background-color: #1c130d;";
    private String PANEL_BACKGROUND_COLOR = "-fx-background-color: #2a1c14;";
    private String ELEMENT_BACKGROUND_COLOR = "-fx-background-color: #3d2b1f;";   
    private String INPUT_BACKGROUND_COLOR = "-fx-background-color: #34251b;";  
    private String PANEL_CORNER_RADIUS = "-fx-background-radius: 24;";
    private String FONT_COLOR_HEADING = "-fx-text-fill: #fff3e6;";
    private String FONT_COLOR_BODY = "-fx-text-fill: #f5e6d3;";
    private String FONT_COLOR_MUTED = "-fx-text-fill: #a8978a;";
    private String HEADER_FONT_SIZE = "-fx-font-size: 18px;";                   
    private String BODY_FONT_SIZE = "-fx-font-size: 12px;";
    private String SMALL_FONT_SIZE = "-fx-font-size: 11px;";
    private String FONT_BOLD = "-fx-font-weight: bold;";

    public MoreScreen(POSCAFE app){
        super(app);

        HBox body = new HBox(20, buildStaffManagement(), buildCreateAccount());
        body.setAlignment(Pos.TOP_LEFT);

        VBox content = new VBox(20);
        content.setPadding(new Insets(20, 24, 0, 24));
        content.setStyle(PAGE_BACKGROUND_COLOR);
        content.getChildren().addAll(buildHeader(), buildAppInfo(), body, buildHardware());

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.setStyle(PAGE_BACKGROUND_COLOR);

        root.setStyle(PAGE_BACKGROUND_COLOR);
        root.getChildren().add(scroll);
        VBox.setVgrow(scroll, Priority.ALWAYS);
    }

    private HBox buildHeader(){
        Label eyebrow = new Label("CONFIGURATION & ROLES");
        eyebrow.setStyle("-fx-text-fill: #e0a67a;" + BODY_FONT_SIZE);
        Label title = new Label("More");
        title.setStyle(FONT_COLOR_HEADING + FONT_BOLD + "-fx-font-size: 40px;");
        Label subtitle = new Label("System information and caf\u00e9 settings");
        subtitle.setStyle(FONT_COLOR_MUTED + BODY_FONT_SIZE);
        VBox left = new VBox(2, eyebrow, title, subtitle);

        Label uptime = new Label("Uptime: 14h 22m   \u2022   Last Database Backup: 12 : 00 AM");
        uptime.setStyle(ELEMENT_BACKGROUND_COLOR + "-fx-background-radius: 20; -fx-padding: 4 12 4 12; -fx-text-fill: #d9c7b5;" + SMALL_FONT_SIZE);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox header = new HBox(left, spacer, uptime);
        header.setAlignment(Pos.CENTER_LEFT);
        return header;
    }

    private HBox buildAppInfo(){
        Label name = new Label("CaPera v2.4.0");
        name.setStyle(FONT_COLOR_HEADING + FONT_BOLD + "-fx-font-size: 22px;");
        Label badge = new Label("NATIVE BUILD");
        badge.setStyle(ELEMENT_BACKGROUND_COLOR + "-fx-background-radius: 20; -fx-padding: 4 12 4 12; -fx-text-fill: #d9c7b5;" + SMALL_FONT_SIZE);
        HBox nameRow = new HBox(10, name, badge);
        nameRow.setAlignment(Pos.CENTER_LEFT);

        Label description = new Label("JavaFX Point-of-Sale Architecture (64-bit Native)");
        description.setStyle(FONT_COLOR_MUTED + BODY_FONT_SIZE);
        description.setWrapText(true);

        HBox chips = new HBox(10);
        Label chip = new Label("Terminal ID: POS-TERM-01");
        chip.setStyle(ELEMENT_BACKGROUND_COLOR + "-fx-background-radius: 20; -fx-padding: 4 12 4 12; -fx-text-fill: #d9c7b5;" + SMALL_FONT_SIZE);
        chips.getChildren().add(chip);

        VBox info = new VBox(8, nameRow, description, chips);
        HBox.setHgrow(info, Priority.ALWAYS);

        Label ready = new Label("System Ready & Operational");
        ready.setStyle("-fx-background-color: #4a5a43; -fx-background-radius: 20; -fx-padding: 5 14 5 14; -fx-text-fill: #d7f0cc;" + SMALL_FONT_SIZE + FONT_BOLD);
        Button checkUpdates = new Button("Check Updates");
        checkUpdates.setStyle(INPUT_BACKGROUND_COLOR + "-fx-background-radius: 16; -fx-padding: 8 18 8 18;" + FONT_COLOR_BODY);
        VBox status = new VBox(10, ready, checkUpdates);
        status.setAlignment(Pos.CENTER_RIGHT);

        HBox panel = new HBox(20, info, status);
        panel.setAlignment(Pos.CENTER_LEFT);
        panel.setPadding(new Insets(22));
        panel.setStyle(PANEL_BACKGROUND_COLOR + PANEL_CORNER_RADIUS);
        return panel;
    }

    private VBox buildStaffManagement(){
        Label staffTitle = new Label("Staff Management");
        staffTitle.setStyle(FONT_COLOR_HEADING + FONT_BOLD + HEADER_FONT_SIZE);
        Label staffSubtitle = new Label("Add, manage roles, or revoke active user accounts.");
        staffSubtitle.setStyle(FONT_COLOR_MUTED + BODY_FONT_SIZE);
        VBox staffTitleBox = new VBox(2, staffTitle, staffSubtitle);

        countPill = new Label(accountCount + " Accounts Active");
        countPill.setStyle(ELEMENT_BACKGROUND_COLOR + "-fx-background-radius: 20; -fx-padding: 4 12 4 12; -fx-text-fill: #d9c7b5;" + SMALL_FONT_SIZE);
        Region topSpacer = new Region();
        HBox.setHgrow(topSpacer, Priority.ALWAYS);
        HBox staffTop = new HBox(staffTitleBox, topSpacer, countPill);

        table = new GridPane();

        table.setHgap(10);
        table.setVgap(14);

        double[] widths = {28, 13, 20, 24, 15};
        for (int i = 0; i < widths.length; i++){
            ColumnConstraints col = new ColumnConstraints();
            col.setPercentWidth(widths[i]);
            table.getColumnConstraints().add(col);
        }

        String[] headers = {"Username", "Role", "Permissions", "Status", "Action"};
        for (int i = 0; i < headers.length; i++) {
            Label header = new Label(headers[i]);
            header.setStyle(FONT_COLOR_MUTED + FONT_BOLD + SMALL_FONT_SIZE);
            table.add(header, i, 0);
        }

        Label security = new Label("\u25CF Session Security: Auto-logout after 15 min inactivity");
        security.setStyle(FONT_COLOR_MUTED + SMALL_FONT_SIZE);
        Region footerSpacer = new Region();
        HBox.setHgrow(footerSpacer, Priority.ALWAYS);
        HBox staffFooter = new HBox(security, footerSpacer);
        staffFooter.setAlignment(Pos.CENTER_LEFT);

        VBox box = new VBox(18, staffTop, table, staffFooter);
        box.setPadding(new Insets(22));
        box.setStyle(PANEL_BACKGROUND_COLOR + PANEL_CORNER_RADIUS);
        HBox.setHgrow(box, Priority.ALWAYS);
        return box;
    }

    private VBox buildCreateAccount(){
        Label provisioning = new Label("Provisioning");
        provisioning.setStyle(ELEMENT_BACKGROUND_COLOR + "-fx-background-radius: 20; -fx-padding: 4 12 4 12; -fx-text-fill: #d9c7b5;" + SMALL_FONT_SIZE);
        Label formTitle = new Label("+ Add New Staff Account");
        formTitle.setStyle("-fx-text-fill: #f5c9a0;" + FONT_BOLD + HEADER_FONT_SIZE);
        Label formDescription = new Label("Configure credentials, role, and terminal permissions.");
        formDescription.setStyle(FONT_COLOR_MUTED + BODY_FONT_SIZE);
        formDescription.setWrapText(true);

        Label usernameLabel = new Label("Account Handle / Username");
        usernameLabel.setStyle(FONT_COLOR_BODY + FONT_BOLD + BODY_FONT_SIZE);
        TextField usernameInput = new TextField();
        usernameInput.setPromptText("barista_john");
        usernameInput.setStyle(INPUT_BACKGROUND_COLOR + "-fx-background-radius: 14; -fx-prompt-text-fill: #7d6d60; -fx-padding: 10 14 10 14;" + FONT_COLOR_BODY);

        Label pinLabel = new Label("Security PIN / Password");
        pinLabel.setStyle(FONT_COLOR_BODY + FONT_BOLD + BODY_FONT_SIZE);
        PasswordField pinInput = new PasswordField();
        pinInput.setPromptText("PIN / password");
        pinInput.setStyle(INPUT_BACKGROUND_COLOR + "-fx-background-radius: 14; -fx-prompt-text-fill: #7d6d60; -fx-padding: 10 14 10 14;" + FONT_COLOR_BODY);

        Label roleLabel = new Label("System Assigned Role");
        roleLabel.setStyle(FONT_COLOR_BODY + FONT_BOLD + BODY_FONT_SIZE);
        ComboBox<String> roleInput = new ComboBox<>();
        roleInput.getItems().addAll("STAFF (Cashier & Barista)", "ADMIN (Full Access)");
        roleInput.setValue("STAFF (Cashier & Barista)");
        roleInput.setMaxWidth(Double.MAX_VALUE);
        roleInput.setStyle(INPUT_BACKGROUND_COLOR + "-fx-background-radius: 14; -fx-padding: 4 6 4 6; -fx-text-base-color: #f5e6d3;");

        Label permissionsLabel = new Label("Assigned Permissions");
        permissionsLabel.setStyle(FONT_COLOR_BODY + FONT_BOLD + BODY_FONT_SIZE);
        CheckBox tender = new CheckBox("Allow Tender & Register Open");
        tender.setSelected(true);
        CheckBox history = new CheckBox("View Order History & Receipts");
        history.setSelected(true);
        CheckBox catalog = new CheckBox("Modify Product Catalog & Prices");
        CheckBox settings = new CheckBox("System Settings & Exports");
        for (CheckBox cb : new CheckBox[]{tender, history, catalog, settings}){
            cb.setStyle(FONT_COLOR_BODY);
        }

        messageLabel = new Label();
        messageLabel.setWrapText(true);

        Button create = new Button("Create Account");
        create.setStyle("-fx-background-color: #f5e6d3; -fx-background-radius: 16; -fx-text-fill: #3b2a1e; -fx-padding: 10 18 10 18;" + FONT_BOLD);
        create.setMaxWidth(Double.MAX_VALUE);
        create.setOnAction(e -> addDataTable(usernameInput, pinInput, roleInput, tender, history, catalog, settings));

        VBox usernameField = new VBox(6, usernameLabel, usernameInput);
        VBox passwordField = new VBox (6, pinLabel, pinInput);
        VBox roleChoice = new VBox(6, roleLabel, roleInput);
        VBox permissionsChecklist = new VBox(8, permissionsLabel, tender, history, catalog, settings);

        VBox formPanel = new VBox(12, provisioning, formTitle, formDescription, usernameField, passwordField, roleChoice, permissionsChecklist, messageLabel, create);
        formPanel.setPadding(new Insets(22));
        formPanel.setStyle(PANEL_BACKGROUND_COLOR + PANEL_CORNER_RADIUS);
        return formPanel;
    }

    private void addDataTable(TextField usernameInput, PasswordField pinInput, ComboBox<String> roleInput, CheckBox tender, CheckBox history, CheckBox catalog, CheckBox settings){
        String username = usernameInput.getText().trim();
        String role = roleInput.getValue();

        if (username.isEmpty()) {
            messageLabel.setText("Please enter a username.");
            messageLabel.setStyle("-fx-text-fill: #e57373;" + SMALL_FONT_SIZE);
            return;
        }

        StringBuilder permissions = new StringBuilder();

        if (tender.isSelected()){
            permissions.append("Tender, ");
        }
        if (history.isSelected()){
            permissions.append("History, ");
        }
        if (catalog.isSelected()){
            permissions.append("Catalog, ");
        }
        if (settings.isSelected()){
            permissions.append("Settings, ");
        }
        if (permissions.length() > 0) {
            permissions.setLength(permissions.length() - 2);
        } else {
            permissions.append("None");
        }

        int row = ++accountCount;

        Label usernameCell = new Label(username);
        Label roleCell = new Label(role);
        Label permissionsCell = new Label(permissions.toString());
        Label statusCell = new Label("Active");

        Button removeButton = new Button("Remove");

        usernameCell.setStyle(FONT_COLOR_BODY + BODY_FONT_SIZE);
        roleCell.setStyle(FONT_COLOR_BODY + BODY_FONT_SIZE);
        permissionsCell.setStyle(FONT_COLOR_BODY + BODY_FONT_SIZE);
        statusCell.setStyle("-fx-text-fill: #8fd18a;" + BODY_FONT_SIZE);

        removeButton.setStyle("-fx-background-color: #6b3b32;" +"-fx-background-radius: 10;" +"-fx-text-fill: #fff3e6;" +"-fx-padding: 5 10 5 10;");

        table.add(usernameCell, 0, row);
        table.add(roleCell, 1, row);
        table.add(permissionsCell, 2, row);
        table.add(statusCell, 3, row);
        table.add(removeButton, 4, row);

        removeButton.setOnAction(event -> {
            table.getChildren().removeAll(usernameCell, roleCell, permissionsCell, statusCell, removeButton);
            accountCount--;
            countPill.setText(accountCount + " Accounts active");
        });

        countPill.setText(accountCount + " Accounts active");
        messageLabel.setText("Account created successfully.");
        messageLabel.setStyle("-fx-text-fill: #8fd18a;" + SMALL_FONT_SIZE);

        usernameInput.clear();
        pinInput.clear();
        
        tender.setSelected(true);
        history.setSelected(true);
        catalog.setSelected(false);
        settings.setSelected(false);

        roleInput.setValue("STAFF (Cashier & Barista)");
    }

    private HBox buildHardware(){
        String[][] devices = {
            {"\u2399", "Thermal Printer", "Epson TM-T88VI (USB)"},
            {"\u2630", "Cash Drawer", "Auto-open on cash tender"},
            {"\u2601", "Cloud Sync", "Last sync 10:30 AM"}
        };

        HBox row = new HBox(15);
        for (String[] d : devices){
            Label icon = new Label(d[0]);
            icon.setStyle(FONT_COLOR_BODY + "-fx-font-size: 16px;");

            StackPane iconBox = new StackPane(icon);
            iconBox.setPrefSize(40, 40);
            iconBox.setMinSize(40, 40);
            iconBox.setStyle(ELEMENT_BACKGROUND_COLOR + "-fx-background-radius: 20;");

            Label deviceName = new Label(d[1]);
            deviceName.setStyle(FONT_COLOR_MUTED + SMALL_FONT_SIZE);
            Label deviceValue = new Label(d[2]);
            deviceValue.setStyle(FONT_COLOR_HEADING + FONT_BOLD + "-fx-font-size: 14px;");

            HBox panel = new HBox(12, iconBox, new VBox(1, deviceName, deviceValue));
            panel.setAlignment(Pos.CENTER_LEFT);
            panel.setPadding(new Insets(16));
            panel.setStyle(PANEL_BACKGROUND_COLOR + PANEL_CORNER_RADIUS);
            panel.setMaxWidth(Double.MAX_VALUE);

            HBox.setHgrow(panel, Priority.ALWAYS);
            row.getChildren().add(panel);
        }
        return row;
    }
}
