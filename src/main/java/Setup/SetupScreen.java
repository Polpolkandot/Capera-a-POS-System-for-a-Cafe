package Setup;

import Admin.SettingsScreen;
import javafx.scene.layout.Region;
import javafx.scene.layout.FlowPane;
import java.util.ArrayList;
import java.util.List;
import Login.LogInScreen.Account;
import Inventory.InventoryScreen.CategoryStore;
import History.HistoryScreen.Order;
import Inventory.InventoryScreen.Category;
import Inventory.InventoryScreen.InventoryStore;
import Inventory.InventoryScreen.Product;
import Inventory.InventoryScreen;
import Login.LogInScreen.AccountStore;
import Login.LogInScreen.Role;
import Main.POSCAFE.Modal;
import Main.POSCAFE.UI;
import Main.POSCAFE;
import java.math.BigDecimal;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

public class SetupScreen extends Main.POSCAFE.Screen {
    @Override
    public String getTitle(){
        return "Setup";
    }

    private static final String[][] STEPS = {
        {"storefront", "Your Business", "Name and logo"},
        {"edit", "Look & Feel", "Pick a theme"},
        {"person_add", "Accounts", "Secure admin, add staff"},
        {"inventory_2", "Menu", "Sample or empty"},
        {"bakery_dining", "Categories & Products", "Optional"},
        {"receipt_long", "Tour", "What each screen does"},
    };

    private final BorderPane layout;
    private final VBox sidebar = new VBox(6);
    private final VBox stepBody = new VBox(18);
    private final Label error = UI.label("", "error-text");
    private final Button back, next, skip;
    private int step;
    private Runnable validate = null;
    private boolean stepOk = true;

    private final TextField adminUser = new TextField();
    private final PasswordField adminPass = new PasswordField(), adminConfirm = new PasswordField();
    private final TextField staffUser = new TextField();
    private final PasswordField staffPass = new PasswordField();

    public SetupScreen(POSCAFE app){
        super(app, new BorderPane());
        layout = (BorderPane) root;
        layout.getStyleClass().add("page");

        back = UI.button("arrow_back", "Back", "btn-ghost", () -> show(step - 1));
        skip = UI.button("Skip for now", "btn-ghost", () -> show(step + 1));
        next = UI.button("Next", "btn-primary", this::goNext);
        next.setDefaultButton(true);
        error.setWrapText(true);

        sidebar.setPadding(new Insets(28, 20, 28, 20));
        sidebar.setPrefWidth(270);
        sidebar.setMinWidth(240);
        sidebar.getStyleClass().add("setup-sidebar");

        ScrollPane scroll = new ScrollPane(stepBody);
        scroll.setFitToWidth(true);
        scroll.viewportBoundsProperty().addListener((obs, old, now) -> stepBody.setMinHeight(now.getHeight()));
        VBox.setVgrow(scroll, Priority.ALWAYS);
        HBox footer = UI.row(12, error, UI.spacer(), back, skip, next);
        HBox.setHgrow(error, Priority.ALWAYS);
        error.setMaxWidth(Double.MAX_VALUE);
        VBox main = new VBox(20, scroll, UI.divider(), footer);
        main.getStyleClass().add("section");
        main.setPadding(new Insets(32));
        BorderPane.setMargin(main, new Insets(24));

        adminUser.setPromptText("e.g. owner");
        adminPass.setPromptText("At least 4 characters");
        adminConfirm.setPromptText("Type it again");
        staffUser.setPromptText("e.g. barista1 (optional)");
        staffPass.setPromptText("PIN, at least 4 characters");

        layout.setLeft(sidebar);
        layout.setCenter(main);
        show(0);
    }

    private void show(int index){
        step = Math.max(0, Math.min(STEPS.length, index));
        error.setText("");
        stepOk = true;
        validate = null;
        buildSidebar();
        stepBody.getChildren().clear();
        switch (step) {
            case 0 -> businessStep();
            case 1 -> themeStep();
            case 2 -> accountsStep();
            case 3 -> menuStep();
            case 4 -> productsStep();
            case 5 -> tourStep();
            default -> doneStep();
        }
        back.setVisible(step > 0 && step < STEPS.length);
        skip.setVisible(step == 4);
        next.setText(step == STEPS.length ? "Go to Sign In" : step == STEPS.length - 1 ? "Finish Setup" : "Next");
    }

    private void goNext(){
        if (step == STEPS.length) {
            app.getSettings().markSetupDone();
            app.showLogIn();
            return;
        }
        if (validate != null) {
            error.setText("");
            stepOk = true;
            validate.run();
            if (!stepOk) return;
        }
        show(step + 1);
    }

    private void fail(String message){
        stepOk = false;
        error.setText("⚠  " + message);
    }

    private void buildSidebar(){
        sidebar.getChildren().clear();
        Label name = UI.label(app.getSettings().getBusinessName(), "title");
        name.setWrapText(true);
        VBox brand = new VBox(10, app.logoView(56), name, UI.label("First-time setup", "muted", "small"));
        brand.setPadding(new Insets(0, 0, 18, 6));
        sidebar.getChildren().add(brand);
        for (int i = 0; i < STEPS.length; i++){
            Label number = UI.label(i < step ? "✓" : String.valueOf(i + 1), "step-num");
            VBox text = new VBox(1, UI.label(STEPS[i][1], "body-bold"), UI.label(STEPS[i][2], "muted", "small"));
            HBox row = UI.row(12, number, text);
            row.getStyleClass().add("setup-step");
            if (i == step) row.getStyleClass().add("active");
            if (i < step) row.getStyleClass().add("done");
            sidebar.getChildren().add(row);
        }
        sidebar.getChildren().addAll(UI.spacer(), UI.label("You can change all of this later in Admin → Settings.", "muted", "small"));
        ((Label) sidebar.getChildren().get(sidebar.getChildren().size() - 1)).setWrapText(true);
    }

    private void heading(String eyebrow, String title, String subtitle){
        Label sub = UI.label(subtitle, "muted");
        sub.setWrapText(true);
        stepBody.getChildren().add(new VBox(6, UI.label(eyebrow, "eyebrow"), UI.label(title, "display"), sub));
    }

    private void businessStep(){
        heading("WELCOME", "Let's set up your POS", "This takes about two minutes. First, tell us about your business.");
        Label message = new Label();
        message.setWrapText(true);
        VBox form = SettingsScreen.businessForm(app, message, true);
        VBox.setVgrow(form, Priority.ALWAYS);
        stepBody.getChildren().addAll(form, message);
        TextField nameField = (TextField) form.lookup(".text-field");
        validate = () -> {
            String problem = app.getSettings().setBusinessName(nameField.getText());
            if (problem != null) fail(problem);
        };
    }

    private void themeStep(){
        heading("APPEARANCE", "Pick a look", "Click a theme to try it. It changes the whole system right away, and you can switch any time.");
        // previews as big as the width allows (one row of 4), centred in the leftover height, with side margins
        VBox themes = new VBox();
        themes.setAlignment(Pos.CENTER);
        themes.setPadding(new Insets(0, 40, 0, 40));
        VBox.setVgrow(themes, Priority.ALWAYS);
        double[] shown = {0};
        themes.widthProperty().addListener((obs, old, now) -> {
            // the row of 4 cards needs about 700px per 1x of scale; round down so it always fits
            double scale = Math.max(0.6, Math.min(2.2, Math.floor((now.doubleValue() - 80) / 700 * 10) / 10));
            if (scale == shown[0]) return;
            shown[0] = scale;
            themes.getChildren().setAll(SettingsScreen.themePicker(app, t -> {}, scale));
        });
        stepBody.getChildren().add(themes);
    }

    private void accountsStep(){
        AccountStore accounts = app.getAccounts();
        boolean factory = accounts.hasDefaultAdmin();
        heading("ACCOUNTS", "Who uses the system?",
            "There are two kinds of accounts. Staff run the counter: the POS, the cash drawer and today's sales. "
                + "Admins manage the business: menu, accounts, sales history, reports and settings. Admins do not ring up sales.");

        VBox adminBox = new VBox(12, UI.label("YOUR ADMIN ACCOUNT", "eyebrow"));
        if (factory) {
            Label warn = UI.label("The system ships with admin / admin123. Create your own admin login now; the default one is removed.", "oat");
            warn.setWrapText(true);
            GridPane grid = twoColumns(UI.field("Admin username", adminUser), UI.field("Password", UI.revealable(adminPass)),
                UI.field("Confirm password", UI.revealable(adminConfirm)), null);
            adminBox.getChildren().addAll(warn, grid);
        } else {
            adminBox.getChildren().add(UI.label("✓  An admin account is already set up.", "sage"));
        }
        adminBox.getStyleClass().add("inset");
        adminBox.setPadding(new Insets(18));

        VBox staffBox = new VBox(12, UI.label("FIRST STAFF ACCOUNT (OPTIONAL)", "eyebrow"),
            twoColumns(UI.field("Staff username", staffUser), UI.field("PIN / password", UI.revealable(staffPass)), null, null),
            UI.label("Leave blank to add staff later in Admin → Accounts.", "muted", "small"));
        staffBox.getStyleClass().add("inset");
        staffBox.setPadding(new Insets(18));
        stepBody.getChildren().addAll(adminBox, staffBox);

        validate = () -> {
            String staffName = staffUser.getText().trim();
            if (!staffName.isEmpty() && staffName.equalsIgnoreCase(adminUser.getText().trim())) {
                fail("Use different usernames for the admin and the staff account.");
                return;
            }
            if (factory) {
                if (!adminPass.getText().equals(adminConfirm.getText())) {
                    fail("The two admin passwords do not match.");
                    return;
                }
                String problem = accounts.claimAdmin(adminUser.getText(), adminPass.getText());
                if (problem != null) {
                    fail(problem);
                    return;
                }
            }
            if (!staffName.isEmpty() && accounts.find(staffName) == null) {
                String problem = accounts.add(staffName, staffPass.getText(), Role.STAFF);
                if (problem != null) fail(problem);
            }
        };
    }

    private void menuStep(){
        InventoryStore inventory = app.getInventory();
        boolean canClear = app.getOrders().all().isEmpty();
        boolean hasMenu = !inventory.all().isEmpty() || !inventory.getCategories().all().isEmpty();
        heading("MENU", "How do you want to start?", "Pick one. You can edit every item, price and category afterwards.");

        List<Category> categories = hasMenu ? inventory.getCategories().all() : CategoryStore.sampleCategories();
        List<Product> products = hasMenu ? inventory.all() : inventory.sampleProducts();
        VBox sampleDetail = new VBox(12, UI.label("CATEGORIES", "eyebrow"), categoryChips(categories, 10),
            UI.label(hasMenu ? "ON THE MENU NOW" : "SAMPLE ITEMS", "eyebrow"));
        for (Product p : products.subList(0, Math.min(6, products.size()))){
            sampleDetail.getChildren().add(UI.pair(p.getName(), Order.peso(p.getPrice()), "oat"));
        }
        if (products.size() > 6) sampleDetail.getChildren().add(UI.label("+ " + (products.size() - 6) + " more", "muted", "small"));
        sampleDetail.getChildren().add(tip("sell", "Drinks come with sizes, temperature, sugar levels and add-ons."));
        VBox keep = menuCard("bakery_dining", hasMenu ? "Keep the current menu" : "Start with the sample caf\u00e9 menu",
            hasMenu ? categories.size() + " categories and " + products.size() + " products are already here. On a new install this is the sample caf\u00e9 menu."
                : "Coffee, non-coffee, pastries and more. Great for trying things out, then edit it into your own.",
            sampleDetail);

        VBox emptyDetail = new VBox(14, UI.label("WHAT YOU'LL DO NEXT", "eyebrow"),
            numbered(1, "Add your categories", "In the next step, e.g. Frappes, Rice Meals, Pasta."),
            numbered(2, "Quick-add products", "Name, category, price and starting stock. SKUs are made for you."),
            numbered(3, "Or import a spreadsheet", "Later in Admin \u2192 Settings \u2192 Import Products (CSV)."));
        if (!canClear) {
            Label why = UI.label("Not available: sales have already been recorded with the current menu.", "danger", "small");
            why.setWrapText(true);
            VBox warning = new VBox(why);
            warning.getStyleClass().add("warning-box");
            emptyDetail.getChildren().add(warning);
        }
        VBox empty = menuCard("inventory_2", "Start with an empty menu", "No categories or products. Best when your menu is nothing like a caf\u00e9's.", emptyDetail);

        boolean[] keepMenu = {true};
        UI.CardGroup group = new UI.CardGroup();
        group.add(keep, () -> keepMenu[0] = true);
        group.add(empty, () -> keepMenu[0] = false);
        empty.setDisable(!canClear);
        group.select(keep);

        HBox cards = new HBox(16, keep, empty);
        VBox.setVgrow(cards, Priority.ALWAYS);
        stepBody.getChildren().add(cards);

        validate = () -> {
            if (keepMenu[0]) {
                if (!hasMenu) {
                    inventory.getCategories().addSample();
                    inventory.addSample();
                }
            } else if (canClear) {
                inventory.clear();
                inventory.getCategories().clear();
            }
        };
    }

    private static VBox menuCard(String icon, String title, String text, Node detail){
        Label body = UI.label(text, "muted", "small");
        body.setWrapText(true);
        VBox words = new VBox(4, UI.label(title, "headline"), body);
        HBox.setHgrow(words, Priority.ALWAYS);
        Region dot = new Region();
        dot.getStyleClass().add("check-dot");
        HBox head = UI.row(14, UI.iconBadge(icon, 22, "stat-icon"), words, dot);
        head.setAlignment(Pos.TOP_LEFT);
        VBox card = new VBox(16, head, UI.divider(), detail);
        card.setAccessibleText(title + ". " + text);
        card.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        card.setPrefWidth(400);
        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }

    private static FlowPane categoryChips(List<Category> categories, int limit){
        FlowPane chips = new FlowPane(8, 8);
        for (Category c : categories.subList(0, Math.min(limit, categories.size()))){
            Label chip = UI.iconBadge(c.getIcon(), 14, "badge");
            chip.setText(c.getLabel());
            chip.setGraphicTextGap(6);
            chips.getChildren().add(chip);
        }
        if (categories.size() > limit) chips.getChildren().add(UI.label("+" + (categories.size() - limit), "badge"));
        if (categories.isEmpty()) chips.getChildren().add(UI.label("None yet", "muted", "small"));
        return chips;
    }

    private static HBox numbered(int n, String title, String text){
        Label body = UI.label(text, "muted", "small");
        body.setWrapText(true);
        VBox words = new VBox(2, UI.label(title, "body-bold"), body);
        HBox.setHgrow(words, Priority.ALWAYS);
        HBox row = UI.row(12, UI.label(String.valueOf(n), "step-num"), words);
        row.setAlignment(Pos.TOP_LEFT);
        return row;
    }

    private void productsStep(){
        InventoryStore inventory = app.getInventory();
        heading("CATEGORIES & PRODUCTS", "Build your menu",
            "Add categories, then add a few products. You can skip this and finish later in Admin → Inventory, which also has pictures, stock alerts and CSV import.");

        VBox categories = new VBox(10, UI.label("CATEGORIES", "eyebrow"), InventoryScreen.categoryEditor(app));
        categories.getStyleClass().add("inset");
        categories.setPadding(new Insets(18));

        TextField name = new TextField();
        name.setPromptText("e.g. Spanish Latte");
        ComboBox<Category> category = new ComboBox<>();
        category.setMaxWidth(Double.MAX_VALUE);
        Runnable loadCategories = () -> {
            Category keep = category.getValue();
            category.getItems().setAll(inventory.getCategories().all());
            category.setValue(category.getItems().contains(keep) ? keep : category.getItems().isEmpty() ? null : category.getItems().get(0));
        };
        loadCategories.run();
        category.setOnShowing(e -> loadCategories.run());
        TextField price = new TextField();
        price.setPromptText("0.00");
        TextField stock = new TextField("20");
        InventoryScreen.VariationEditor sizes = new InventoryScreen.VariationEditor("Add size variations", "Size", "");
        InventoryScreen.VariationEditor flavors = new InventoryScreen.VariationEditor("Add flavor variations", "Flavor", "");
        Label added = UI.label(menuCount(inventory), "muted", "small");
        added.setWrapText(true);
        Label message = UI.label("", "error-text");
        Button add = UI.button("add", "Add Product", "btn-ghost", () -> {
            loadCategories.run();
            String problem = addProduct(inventory, name.getText(), category.getValue(), price.getText(), stock.getText(), sizes.getText(), flavors.getText());
            if (problem != null) {
                message.setText("⚠  " + problem);
                return;
            }
            message.setText("");
            added.setText("Added " + name.getText().trim() + ". " + menuCount(inventory));
            name.clear();
            price.clear();
            sizes.clear();
            flavors.clear();
            name.requestFocus();
        });
        VBox products = new VBox(12, UI.label("QUICK ADD A PRODUCT", "eyebrow"),
            twoColumns(UI.field("Name", name), UI.field("Category", category), UI.field("Price (₱)", price), UI.field("Starting stock", stock)),
            sizes, flavors,
            add, added, message);
        products.getStyleClass().add("inset");
        products.setPadding(new Insets(18));
        HBox.setHgrow(categories, Priority.ALWAYS);
        HBox.setHgrow(products, Priority.ALWAYS);
        categories.setPrefWidth(420);
        products.setPrefWidth(420);
        stepBody.getChildren().add(new HBox(16, categories, products));
    }

    private static String menuCount(InventoryStore inventory){
        int n = inventory.all().size();
        return n + (n == 1 ? " product" : " products") + " on the menu.";
    }

    public static String addProduct(InventoryStore inventory, String name, Category category, String priceText, String stockText, String sizes, String flavors){
        if (category == null) return "Add a category first.";
        BigDecimal price;
        int stock;
        try {
            price = new BigDecimal(priceText.trim());
        } catch (NumberFormatException ex) {
            return "Enter a valid price, e.g. 120 or 120.50.";
        }
        try {
            stock = Integer.parseInt(stockText.trim());
        } catch (NumberFormatException ex) {
            return "Starting stock must be a whole number.";
        }
        String clean = name == null ? "" : name.trim();
        Product product = new Product(inventory.nextSku(category), clean, "", category, price, stock, Math.min(5, Math.max(0, stock / 4)), true);
        try {
            product.setSizes(sizes);
            product.setFlavors(flavors);
        } catch (IllegalArgumentException ex) {
            return ex.getMessage();
        }
        return inventory.add(product);
    }

    private void tourStep(){
        heading("TOUR", "What each screen does", "Staff and admins each get their own app. You can open this guide again from Admin \u2192 Settings \u2192 Quick Guide.");
        VBox guide = guide();
        VBox.setVgrow(guide, Priority.ALWAYS);
        stepBody.getChildren().add(guide);
    }

    private void doneStep(){
        InventoryStore inventory = app.getInventory();
        List<Account> accounts = app.getAccounts().all();
        long staffCount = accounts.stream().filter(a -> !a.isAdmin()).count();
        int productCount = inventory.all().size();

        Label sub = UI.label("Sign in with a staff account to sell, or with your admin account to manage the business.", "muted");
        sub.setWrapText(true);
        VBox words = new VBox(6, UI.label("ALL SET", "eyebrow"), UI.label("You're ready to open", "display"), sub);
        HBox.setHgrow(words, Priority.ALWAYS);
        Label name = UI.label(app.getSettings().getBusinessName(), "title");
        name.setWrapText(true);
        Region swatch = new Region();
        swatch.setMinSize(14, 14);
        swatch.setMaxSize(14, 14);
        swatch.setStyle("-fx-background-color: " + app.getSettings().getTheme().accent + "; -fx-background-radius: 999; -fx-border-color: rgba(128,128,128,0.4); -fx-border-radius: 999;");
        HBox themeRow = UI.row(8, swatch, UI.label(app.getSettings().getTheme().getLabel() + " theme", "muted", "small"));
        themeRow.setAlignment(Pos.CENTER);
        VBox identity = new VBox(8, app.logoView(64), name, themeRow);
        identity.setAlignment(Pos.CENTER);
        identity.getStyleClass().add("inset");
        identity.setPadding(new Insets(16));
        identity.setMinWidth(200);
        HBox hero = UI.row(20, UI.iconBadge("check_circle", 26, "modal-icon"), words, identity);
        hero.getStyleClass().add("info-card");

        HBox stats = new HBox(16,
            statTile("person_add", accounts.size() - staffCount, "Admin accounts"),
            statTile("point_of_sale", staffCount, "Staff accounts"),
            statTile("storefront", inventory.getCategories().all().size(), "Categories"),
            statTile("bakery_dining", productCount, "Products on the menu"));
        stepBody.getChildren().addAll(hero, stats);

        VBox todo = new VBox(10, UI.label("BEFORE YOU OPEN", "eyebrow"));
        if (staffCount == 0) todo.getChildren().add(tip("warning", "No staff yet. Add one in Admin → Accounts; admins can't ring up sales."));
        if (productCount == 0) todo.getChildren().add(tip("warning", "The menu is empty. Add products in Admin → Inventory."));
        if (todo.getChildren().size() > 1) {
            todo.getStyleClass().add("info-card");
            stepBody.getChildren().add(todo);
        }

        VBox staff = infoCard("point_of_sale", "Staff: a day at the counter", "Sign in with a staff account");
        staff.getChildren().addAll(
            numbered(1, "Open the drawer", "The first time POS opens, enter the cash in the drawer."),
            numbered(2, "Ring up orders", "Tap items to pick options, double-tap to quick add, or scan a SKU + Enter."),
            numbered(3, "Take payment", "Tick SC / PWD on the order if needed; the receipt shows right after payment."),
            numbered(4, "Close the shift", "Sales → Close Shift, count the cash and print the report."));
        VBox admin = infoCard("bar_chart", "Admin: running the business", "Sign in with your admin account");
        admin.getChildren().addAll(
            numbered(1, "Check Reports", "Best sellers, busiest hours and sales for any dates."),
            numbered(2, "Keep stock up", "Inventory flags low and sold-out items."),
            numbered(3, "Manage people", "Add staff and reset PINs in Accounts."),
            numbered(4, "Back up often", "Settings → Back Up All Data saves everything to one ZIP."));
        HBox routines = new HBox(16, staff, admin);
        VBox.setVgrow(routines, Priority.ALWAYS);
        stepBody.getChildren().addAll(UI.label("YOUR FIRST DAY", "eyebrow"), routines);
    }

    private static HBox statTile(String icon, long value, String label){
        VBox words = new VBox(0, UI.label(String.valueOf(value), "headline"), UI.label(label, "muted", "small"));
        HBox tile = UI.row(14, UI.iconBadge(icon, 20, "stat-icon"), words);
        tile.getStyleClass().add("info-card");
        tile.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(tile, Priority.ALWAYS);
        return tile;
    }

    private static VBox infoCard(String icon, String title, String subtitle){
        Label sub = UI.label(subtitle, "muted", "small");
        sub.setWrapText(true);
        VBox words = new VBox(2, UI.label(title, "title"), sub);
        HBox.setHgrow(words, Priority.ALWAYS);
        VBox card = new VBox(10, UI.row(12, UI.iconBadge(icon, 20, "stat-icon"), words), UI.divider());
        card.getStyleClass().add("info-card");
        card.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        card.setPrefWidth(300);
        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }

    private static HBox tip(String icon, String text){
        Label l = UI.label(text, "oat", "small");
        l.setWrapText(true);
        HBox.setHgrow(l, Priority.ALWAYS);
        return UI.row(10, UI.icon(icon, 18), l);
    }

    private static GridPane twoColumns(Node a, Node b, Node c, Node d){
        GridPane grid = new GridPane();
        grid.setHgap(16);
        grid.setVgap(14);
        javafx.scene.layout.ColumnConstraints half = new javafx.scene.layout.ColumnConstraints();
        half.setPercentWidth(50);
        grid.getColumnConstraints().addAll(half, half);
        Node[] cells = {a, b, c, d};
        for (int i = 0; i < cells.length; i++){
            if (cells[i] != null) grid.add(cells[i], i % 2, i / 2);
        }
        return grid;
    }

    private record GuideItem(String icon, String title, String summary, String... bullets) {}

    private static final GuideItem[] STAFF_GUIDE = {
        new GuideItem("point_of_sale", "POS", "Ring up orders",
            "Tap a product to pick size, sugar and add-ons", "Double-tap a product to quick add it with the default options",
            "Type or scan a SKU and press Enter", "Tick SC / PWD on the Current Order panel before checkout",
            "After payment the receipt preview shows right away; Print Receipt sends it to the printer"),
        new GuideItem("receipt_long", "Sales", "Today's sales and the cash drawer",
            "Today's orders, with receipt reprints", "Expected cash in the drawer, updated live", "Close Shift at day end: count the cash, print the report"),
        new GuideItem("inventory_2", "Inventory", "Stock at a glance (view only)",
            "See what's low or sold out before a customer asks", "Search by name or SKU, filter by category", "Only admins can change products, prices or stock"),
        new GuideItem("more_horiz", "More", "You and this register",
            "Your profile picture and password", "Theme and receipt printer status", "Forgot your password? Use “Forgot password?” on the sign-in screen"),
        new GuideItem("schedule", "Opening & closing", "Good to know",
            "The first sale of the day asks for the opening cash", "Only staff can sell; admins never ring up orders", "Close the shift before leaving so tomorrow starts clean"),
    };

    private static final GuideItem[] ADMIN_GUIDE = {
        new GuideItem("bar_chart", "Reports", "Sales trends",
            "Today, 7 or 30 days, this month, or any dates", "Best sellers, busiest hours, sales by category", "Export orders to CSV"),
        new GuideItem("receipt_long", "History", "Every order, any day",
            "Pick a date; search by order ID or cashier", "Reprint receipts", "Void a sale; the items go back to stock"),
        new GuideItem("inventory_2", "Inventory", "Your menu",
            "Products, prices, pictures and stock", "Low-stock alerts; show or hide items on the POS", "Add, rename and re-icon categories"),
        new GuideItem("person_add", "Accounts", "Who can sign in",
            "Add staff and admins", "Reset a forgotten PIN", "Remove people who have left"),
        new GuideItem("more_horiz", "Settings", "Your business and data",
            "Business name, logo and theme", "Receipt printer status", "CSV import/export and one-click backups"),
        new GuideItem("download", "Back up weekly", "Good to know",
            "Everything lives in the data/ folder", "Settings → Back Up All Data saves it to one ZIP", "Keep a copy off this computer"),
    };

    public static VBox guide(){
        return guide(true);
    }

    public static VBox guide(boolean withAdmin){
        VBox list = new VBox(8);
        list.setPrefWidth(290);
        list.setMinWidth(240);
        VBox detail = new VBox(14);
        detail.getStyleClass().add("info-card");
        detail.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(detail, Priority.ALWAYS);
        HBox panes = new HBox(16, list, detail);
        VBox.setVgrow(panes, Priority.ALWAYS);

        VBox guide = new VBox(16);
        if (withAdmin) {
            javafx.scene.control.ToggleGroup apps = new javafx.scene.control.ToggleGroup();
            javafx.scene.control.ToggleButton staffApp = UI.chip("Staff app • at the counter");
            javafx.scene.control.ToggleButton adminApp = UI.chip("Admin app • running the business");
            staffApp.setGraphic(UI.icon("point_of_sale", 16));
            adminApp.setGraphic(UI.icon("bar_chart", 16));
            staffApp.setToggleGroup(apps);
            adminApp.setToggleGroup(apps);
            staffApp.setSelected(true);
            staffApp.setOnAction(e -> fillGuide(list, detail, STAFF_GUIDE, "Staff app"));
            adminApp.setOnAction(e -> fillGuide(list, detail, ADMIN_GUIDE, "Admin app"));
            apps.selectedToggleProperty().addListener((obs, old, now) -> {
                if (now == null && old != null) old.setSelected(true);
            });
            guide.getChildren().add(UI.row(8, staffApp, adminApp));
        }
        guide.getChildren().add(panes);
        fillGuide(list, detail, STAFF_GUIDE, "Staff app");
        return guide;
    }

    private static void fillGuide(VBox list, VBox detail, GuideItem[] items, String appName){
        list.getChildren().clear();
        List<Runnable> pickers = new ArrayList<>();
        for (int i = 0; i < items.length; i++){
            GuideItem item = items[i];
            int number = i + 1;
            Label summary = UI.label(item.summary(), "muted", "small");
            summary.setWrapText(true);
            VBox words = new VBox(1, UI.label(item.title(), "body-bold"), summary);
            HBox.setHgrow(words, Priority.ALWAYS);
            HBox row = UI.row(12, UI.iconBadge(item.icon(), 18, "stat-icon"), words);
            row.getStyleClass().add("list-row");
            row.setFocusTraversable(true);
            row.setAccessibleText(item.title() + ": " + item.summary());
            Runnable pick = () -> {
                for (Node other : list.getChildren()) other.getStyleClass().remove("active");
                row.getStyleClass().add("active");
                showGuideItem(detail, item, appName, number, items.length);
            };
            row.setOnMouseClicked(e -> pick.run());
            row.setOnKeyPressed(e -> {
                if (e.getCode() == javafx.scene.input.KeyCode.ENTER || e.getCode() == javafx.scene.input.KeyCode.SPACE) pick.run();
            });
            pickers.add(pick);
            list.getChildren().add(row);
        }
        pickers.get(0).run();
    }

    private static void showGuideItem(VBox detail, GuideItem item, String appName, int number, int count){
        Label summary = UI.label(item.summary(), "muted");
        summary.setWrapText(true);
        VBox titles = new VBox(4, UI.label(appName.toUpperCase() + "  •  " + number + " OF " + count, "eyebrow"),
            UI.label(item.title(), "display"), summary);
        HBox.setHgrow(titles, Priority.ALWAYS);
        detail.getChildren().setAll(UI.row(16, UI.iconBadge(item.icon(), 26, "modal-icon"), titles), UI.divider());
        for (String bullet : item.bullets()){
            Label text = UI.label(bullet, "oat");
            text.setWrapText(true);
            HBox.setHgrow(text, Priority.ALWAYS);
            HBox line = UI.row(12, UI.icon("check_circle", 18), text);
            line.setAlignment(Pos.TOP_LEFT);
            detail.getChildren().add(line);
        }
    }

    public static void showGuide(POSCAFE app){
        VBox body = new VBox(16);
        Modal modal = new Modal(app, body, 960);
        Button close = UI.button("Got it", "btn-primary", () -> modal.close(true));
        close.setDefaultButton(true);
        VBox guide = guide(app.getCurrentUser() == null || app.getCurrentUser().isAdmin());
        guide.setPrefHeight(520);
        body.getChildren().addAll(UI.row(12, UI.iconBadge("receipt_long", 20, "stat-icon"),
                new VBox(2, UI.label("Quick Guide", "headline"), UI.label("Pick a screen to see what it does", "muted"))),
            guide, Modal.buttons(close));
        modal.showAndWait();
    }
}
