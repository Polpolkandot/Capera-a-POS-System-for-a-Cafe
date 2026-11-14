package Inventory;

import History.HistoryScreen.Order;
import Main.POSCAFE.CsvStore;
import Main.POSCAFE.DataFile;
import Main.POSCAFE.Modal;
import Main.POSCAFE.UI;
import Main.POSCAFE;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

public class InventoryScreen extends Main.POSCAFE.Screen{
    @Override
    public String getTitle(){
        return "Inventory";
    }

    private InventoryStore inventory;
    private Category selectedCategory = null;
    private TextField searchField;
    private GridPane table;

    public InventoryScreen(POSCAFE app){
        super(app);
        inventory = app.getInventory();

        VBox titleBox = new VBox(4,
            UI.label("CATALOG", "eyebrow"),
            UI.label("Inventory", "display"),
            UI.label("Menu management — edit prices, stock and availability", "muted"));
        Button exportButton = UI.button("download", "Export CSV", "btn-ghost", this::exportCsv);
        Button addButton = UI.button("add", "Add New Product", "btn-primary", () -> openProductDialog(null));
        Button editButton = UI.button("edit", "Edit Product", "btn-ghost", this::openProductPicker);
        HBox titleBar = UI.row(12, titleBox, UI.spacer(), exportButton, editButton, addButton);

        int total = inventory.all().size();
        int live = inventory.countLive();
        List<String> lowNames = new ArrayList<>();
        for (Product p : inventory.all()){
            if (p.isLowStock()) lowNames.add(p.getName());
        }
        HBox statsRow = new HBox(16,
            makeStatCard("inventory_2", "TOTAL ITEMS", String.valueOf(total), Category.values().length + " categories", ""),
            makeStatCard("storefront", "LIVE ON POS", String.valueOf(live), (total == 0 ? 0 : Math.round(100.0 * live / total)) + "% of catalog", "sage"),
            makeStatCard("block", "SOLD OUT", String.valueOf(inventory.countSoldOut()), "Needs restocking", "danger"),
            makeStatCard("warning", "LOW STOCK", String.valueOf(lowNames.size()), lowNames.isEmpty() ? "All stocked up" : String.join(", ", lowNames), "amber"));

        ToggleGroup group = new ToggleGroup();
        FlowPane tabs = new FlowPane(8, 8);
        HBox.setHgrow(tabs, Priority.ALWAYS);
        tabs.getChildren().add(makeTab("storefront", "All Items (" + total + ")", null, group));
        for (Category category : Category.values()){
            tabs.getChildren().add(makeTab(category.getIcon(), category.getLabel() + " (" + inventory.byCategory(category).size() + ")", category, group));
        }
        ((ToggleButton) tabs.getChildren().get(0)).setSelected(true);
        group.selectedToggleProperty().addListener((obs, old, now) -> {
            if (now == null && old != null) old.setSelected(true);
        });

        searchField = new TextField();
        searchField.setPromptText("Search name or SKU...");
        searchField.setPrefWidth(220);
        searchField.setMinWidth(180);
        searchField.textProperty().addListener((obs, old, now) -> refreshTable());

        table = new GridPane();
        table.setHgap(20);
        table.setVgap(4);

        ColumnConstraints productCol = new ColumnConstraints();
        productCol.setHgrow(Priority.ALWAYS);
        productCol.setMinWidth(160);
        table.getColumnConstraints().add(productCol);
        refreshTable();

        VBox tableCard = new VBox(16, UI.row(12, tabs, UI.spacer(), searchField), UI.divider(), table);
        tableCard.getStyleClass().add("section");
        tableCard.setPadding(new Insets(20));

        VBox content = new VBox(24, titleBar, statsRow, tableCard);
        content.setPadding(new Insets(24));

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        root.getChildren().add(scroll);
    }

    private ToggleButton makeTab(String icon, String text, Category category, ToggleGroup group){
        ToggleButton tab = UI.chip(text);
        tab.setGraphic(UI.icon(icon, 16));
        tab.setToggleGroup(group);
        tab.setOnAction(e -> {
            selectedCategory = category;
            refreshTable();
        });
        return tab;
    }

    private void refreshTable(){
        table.getChildren().clear();
        String[] headers = {"PRODUCT & SKU", "CATEGORY", "PRICE", "STOCK", "STATUS", "ON POS"};
        for (int i = 0; i < headers.length; i++){
            table.add(UI.label(headers[i], "table-header"), i, 0);
        }

        int row = 1;
        for (Product p : inventory.search(selectedCategory, searchField.getText())){
            Label description = UI.label(p.getSku() + (p.getDescription().isBlank() ? "" : "  •  " + p.getDescription()), "muted", "small");
            description.setWrapText(true);
            VBox name = new VBox(2, UI.label(p.getName(), "body-bold"), description);

            VBox stock = new VBox(1, UI.label(String.valueOf(p.getStock()), "body-bold"), UI.label("alert at " + p.getLowStockThreshold(), "muted", "small"));
            Label status = p.isSoldOut() ? UI.label("Sold out", "badge", "badge-danger")
                : p.isLowStock() ? UI.label("Low stock", "badge", "badge-amber")
                : UI.label("In stock", "badge", "badge-sage");

            ToggleButton live = UI.toggleSwitch(p.isAvailable(), "Show " + p.getName() + " on POS");
            live.setOnAction(e -> {
                p.setAvailable(live.isSelected());
                inventory.save();
            });

            Node[] cells = {name, UI.label(p.getCategory().getLabel(), "oat"), UI.label(Order.peso(p.getPrice()), "body-bold", "peach"), stock, status, live};
            for (int c = 0; c < cells.length; c++){
                GridPane.setMargin(cells[c], new Insets(10, 0, 10, 0));
                table.add(cells[c], c, row);
            }
            row++;
        }
        if (row == 1) {
            table.add(UI.label("No products match.", "muted"), 0, 1, 6, 1);
        }
    }

    private void openProductPicker(){
        VBox body = new VBox(16);
        Modal modal = new Modal(app, body, 520);
        Product[] picked = new Product[1];

        Button closeX = UI.button("", "btn-icon", () -> modal.close(false));
        closeX.setGraphic(UI.icon("close", 16));
        closeX.setAccessibleText("Close");
        VBox titles = new VBox(2, UI.label("Edit Product", "headline"), UI.label("Search by product name or SKU", "muted"));

        TextField query = new TextField();
        query.setPromptText("e.g. Latte or COF-002");
        VBox results = new VBox(8);
        ScrollPane scroll = new ScrollPane(results);
        scroll.setFitToWidth(true);
        scroll.setPrefViewportHeight(320);

        Runnable refresh = () -> {
            results.getChildren().clear();
            for (Product p : inventory.search(null, query.getText())){
                VBox info = new VBox(2, UI.label(p.getName(), "body-bold"),
                    UI.label(p.getSku() + " \u2022 " + p.getCategory().getLabel() + " \u2022 " + p.getStock() + " in stock", "muted", "small"));
                HBox content = UI.row(12, UI.icon(p.getCategory().getIcon(), 22), info, UI.spacer(), UI.label(Order.peso(p.getPrice()), "body-bold", "peach"));
                Button row = new Button();
                row.setGraphic(content);
                row.getStyleClass().add("list-row");
                row.setMaxWidth(Double.MAX_VALUE);
                content.prefWidthProperty().bind(row.widthProperty().subtract(36));
                row.setOnAction(e -> {
                    picked[0] = p;
                    modal.close(true);
                });
                results.getChildren().add(row);
            }
            if (results.getChildren().isEmpty()) results.getChildren().add(UI.label("No product matches \"" + query.getText().trim() + "\".", "muted"));
        };
        query.textProperty().addListener((obs, old, now) -> refresh.run());

        query.setOnAction(e -> {
            if (!results.getChildren().isEmpty() && results.getChildren().get(0) instanceof Button first) first.fire();
        });
        refresh.run();

        body.getChildren().addAll(UI.row(12, titles, UI.spacer(), closeX), query, scroll);
        javafx.application.Platform.runLater(query::requestFocus);
        if (modal.showAndWait()) openProductDialog(picked[0]);
    }

    private void openProductDialog(Product product){
        boolean isNew = product == null;
        VBox body = new VBox(16);
        Modal modal = new Modal(app, body, 640);

        Button closeX = UI.button("", "btn-icon", () -> modal.close(false));
        closeX.setGraphic(UI.icon("close", 16));
        closeX.setAccessibleText("Close");
        VBox titles = new VBox(2, UI.label(isNew ? "Add Product" : "Edit Product", "headline"),
            UI.label("Catalog details and stock levels", "muted"));
        HBox header = UI.row(12, titles, UI.spacer(), closeX);

        TextField nameInput = new TextField(isNew ? "" : product.getName());
        nameInput.setPromptText("e.g. Spanish Latte");
        TextField skuInput = new TextField(isNew ? "" : product.getSku());
        skuInput.setPromptText("COF-001");
        skuInput.setDisable(!isNew);
        ComboBox<Category> categoryInput = new ComboBox<>();
        categoryInput.getItems().addAll(Category.values());
        categoryInput.setValue(isNew ? (selectedCategory == null ? Category.COFFEE : selectedCategory) : product.getCategory());
        categoryInput.setMaxWidth(Double.MAX_VALUE);
        TextField priceInput = new TextField(isNew ? "" : product.getPrice().toPlainString());
        priceInput.setPromptText("0.00");
        TextArea descriptionInput = new TextArea(isNew ? "" : product.getDescription());
        descriptionInput.setPromptText("Short description shown on the POS menu card");
        descriptionInput.setPrefRowCount(2);
        descriptionInput.setWrapText(true);
        TextField stockInput = new TextField(isNew ? "0" : String.valueOf(product.getStock()));
        TextField lowInput = new TextField(isNew ? "5" : String.valueOf(product.getLowStockThreshold()));

        ComboBox<String> imageInput = new ComboBox<>();
        imageInput.getItems().add("");
        imageInput.getItems().addAll(ProductImages.all().keySet());
        imageInput.setValue(isNew ? "" : product.getImage());
        imageInput.setMaxWidth(Double.MAX_VALUE);
        imageInput.setVisibleRowCount(6);
        imageInput.setCellFactory(list -> new ImageCell());
        imageInput.setButtonCell(new ImageCell());
        ToggleButton liveInput = UI.toggleSwitch(isNew || product.isAvailable(), "Show on POS");

        Label error = UI.label("", "error-text");

        GridPane form = new GridPane();
        form.setHgap(16);
        form.setVgap(14);
        ColumnConstraints half = new ColumnConstraints();
        half.setPercentWidth(50);
        form.getColumnConstraints().addAll(half, half);
        form.add(UI.field("Product name *", nameInput), 0, 0);
        form.add(UI.field("SKU *", skuInput), 1, 0);
        form.add(UI.field("Category *", categoryInput), 0, 1);
        form.add(UI.field("Price (₱) *", priceInput), 1, 1);
        form.add(UI.field("Short description", descriptionInput), 0, 2, 2, 1);
        form.add(UI.field("Picture", imageInput), 0, 3, 2, 1);
        form.add(UI.field("Stock quantity *", stockInput), 0, 4);
        form.add(UI.field("Low-stock alert at", lowInput), 1, 4);

        VBox liveText = new VBox(2, UI.label("Show on POS", "body-bold"), UI.label("Cashiers can sell this item", "muted", "small"));
        HBox liveRow = UI.row(12, liveText, UI.spacer(), liveInput);
        liveRow.getStyleClass().add("list-row");

        Button cancel = UI.button("Cancel", "btn-ghost", () -> modal.close(false));
        Button save = UI.button("check_circle", "Save Product", "btn-primary", () -> {});
        save.setDefaultButton(true);

        save.setOnAction(e -> {
            priceInput.getStyleClass().remove("invalid");
            BigDecimal price = null;
            try {
                price = new BigDecimal(priceInput.getText().trim());
            } catch (NumberFormatException ex) {
                priceInput.getStyleClass().add("invalid");
            }
            String message;
            try {
                String name = nameInput.getText().trim();
                String description = descriptionInput.getText().trim();
                int stock = Integer.parseInt(stockInput.getText().trim());
                int low = Integer.parseInt(lowInput.getText().trim());
                message = price == null ? "Please enter a valid price, e.g. 155 or 155.50." : InventoryStore.validate(name, price, stock);
                if (message == null && low < 0) message = "Low stock level cannot be negative.";
                if (message == null && isNew) {
                    Product added = new Product(skuInput.getText().trim().toUpperCase(), name, description, categoryInput.getValue(), price, stock, low, liveInput.isSelected());
                    added.setImage(imageInput.getValue());
                    message = inventory.add(added);
                } else if (message == null) {
                    product.setName(name);
                    product.setDescription(description);
                    product.setImage(imageInput.getValue());
                    product.setCategory(categoryInput.getValue());
                    product.setPrice(price);
                    product.setStock(stock);
                    product.setLowStockThreshold(low);
                    product.setAvailable(liveInput.isSelected());
                    inventory.save();
                }
            } catch (NumberFormatException ex) {
                message = "Stock and low-stock alert must be whole numbers.";
            }
            if (message != null) {
                error.setText("⚠  " + message);
            } else {
                modal.close(true);
            }
        });

        HBox footer = UI.row(12, UI.spacer(), cancel, save);
        body.getChildren().addAll(header, UI.divider(), form, liveRow, error, footer);

        if (modal.showAndWait()) {
            app.showInventoryScreen();
        }
    }

    private void exportCsv(){
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export Inventory");
        chooser.setInitialFileName("capera-inventory.csv");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV files", "*.csv"));
        File target = chooser.showSaveDialog(app.getStage());
        if (target == null) return;
        try {
            inventory.exportTo(target.toPath());
        } catch (UncheckedIOException ex) {
            Modal.error(app, "Export failed", "Could not export inventory CSV: " + ex.getCause().getMessage());
        }
    }

    private VBox makeStatCard(String icon, String title, String number, String note, String tone){
        Label n = UI.label(number, "number");
        Label iconBadge = UI.iconBadge(icon, 22, "stat-icon");
        if (!tone.isEmpty()) {
            n.getStyleClass().add(tone);
            iconBadge.getStyleClass().add(tone);
        }
        Label noteLabel = UI.label(note, "muted", "small");
        noteLabel.setWrapText(true);
        VBox card = new VBox(6, UI.row(8, UI.label(title, "eyebrow"), UI.spacer(), iconBadge), n, noteLabel);
        card.getStyleClass().add("section");
        card.setPadding(new Insets(20));
        card.setMaxWidth(Double.MAX_VALUE);
        card.setPrefWidth(200);
        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }

    private static class ImageCell extends javafx.scene.control.ListCell<String> {
        @Override
        protected void updateItem(String file, boolean empty){
            super.updateItem(file, empty);
            if (empty || file == null) {
                setText(null);
                setGraphic(null);
                return;
            }
            String url = ProductImages.url(file);
            if (url == null) {
                setGraphic(UI.icon("block", 20));
                setText(file.isEmpty() ? "No picture (use category default)" : file + " (missing)");
                return;
            }
            javafx.scene.image.ImageView thumb = new javafx.scene.image.ImageView(new javafx.scene.image.Image(url, 64, 40, false, true, true));
            javafx.scene.shape.Rectangle clip = new javafx.scene.shape.Rectangle(64, 40);
            clip.setArcWidth(12);
            clip.setArcHeight(12);
            thumb.setClip(clip);
            setGraphic(thumb);
            setGraphicTextGap(12);
            setText(ProductImages.all().getOrDefault(file, file));
        }
    }

    public static class Product {
        private final String sku;
        private String name;
        private String description;
        private String image = "";
        private Category category;
        private BigDecimal price;
        private int stock;
        private int lowStockThreshold;
        private boolean available;

        public Product(String sku, String name, String description, Category category, BigDecimal price, int stock, int lowStockThreshold, boolean available){
            this.sku = sku;
            this.name = name;
            this.description = description == null ? "" : description;
            this.category = category;
            this.price = price;
            this.stock = stock;
            this.lowStockThreshold = lowStockThreshold;
            this.available = available;
        }

        public boolean isSoldOut(){
            return stock <= 0;
        }

        public boolean isLowStock(){
            return !isSoldOut() && stock <= lowStockThreshold;
        }

        public boolean isSellable(){
            return available && !isSoldOut();
        }

        public String getSku(){
            return sku;
        }

        public String getName(){
            return name;
        }

        public void setName(String name){
            this.name = name;
        }

        public String getDescription(){
            return description;
        }

        public void setDescription(String description){
            this.description = description == null ? "" : description;
        }

        public String getImage(){
            return image;
        }

        public void setImage(String image){
            this.image = image == null ? "" : image;
        }

        public Category getCategory(){
            return category;
        }

        public void setCategory(Category category){
            this.category = category;
        }

        public BigDecimal getPrice(){
            return price;
        }

        public void setPrice(BigDecimal price){
            this.price = price;
        }

        public int getStock(){
            return stock;
        }

        public void setStock(int stock){
            this.stock = stock;
        }

        public int getLowStockThreshold(){
            return lowStockThreshold;
        }

        public void setLowStockThreshold(int lowStockThreshold){
            this.lowStockThreshold = lowStockThreshold;
        }

        public boolean isAvailable(){
            return available;
        }

        public void setAvailable(boolean available){
            this.available = available;
        }
    }

    public static class ProductImages {
        private static Map<String, String> labels;

        public static synchronized Map<String, String> all(){
            if (labels == null) {
                labels = new LinkedHashMap<>();
                try (InputStream in = ProductImages.class.getResourceAsStream("/products/images.txt")) {
                    if (in != null) {
                        for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")){
                            line = line.trim();
                            int eq = line.indexOf('=');
                            if (line.isEmpty() || line.startsWith("#") || eq < 0) continue;
                            labels.put(line.substring(0, eq).trim(), line.substring(eq + 1).trim());
                        }
                    }
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            }
            return labels;
        }

        public static String url(Product product){
            String file = product.getImage();
            if (file.isBlank()) file = categoryDefault(product.getCategory());
            return url(file);
        }

        public static String url(String file){
            if (file == null || file.isBlank()) return null;
            URL url = ProductImages.class.getResource("/products/" + file);
            return url == null ? null : url.toExternalForm();
        }

        private static String categoryDefault(Category category){
            return switch (category) {
                case MEALS -> "sandwich.jpg";
                case DESSERTS -> "cheesecake.jpg";
                default -> null;
            };
        }
    }

    public static class InventoryStore extends CsvStore<Product> {
        public InventoryStore(Path dataDir){
            super(dataDir.resolve("products.csv"));
            if (exists()) {
                load();
            } else {
                seed();
                save();
            }
        }

        private void seed(){
            items.add(new Product("COF-001", "Americano", "Double espresso shot over hot water.", Category.COFFEE, new BigDecimal("120.00"), 50, 10, true));
            items.add(new Product("COF-002", "Latte", "Espresso with steamed milk and light foam.", Category.COFFEE, new BigDecimal("150.00"), 50, 10, true));
            items.add(new Product("COF-003", "Cappuccino", "Espresso, steamed milk and thick milk foam.", Category.COFFEE, new BigDecimal("150.00"), 50, 10, true));
            items.add(new Product("COF-004", "Espresso", "Single-origin double ristretto.", Category.COFFEE, new BigDecimal("100.00"), 50, 10, true));
            items.add(new Product("NCF-001", "Green Tea", "Brewed Japanese green tea.", Category.NON_COFFEE, new BigDecimal("110.00"), 40, 8, true));
            items.add(new Product("NCF-002", "Milk Tea", "Black tea with milk and brown sugar.", Category.NON_COFFEE, new BigDecimal("130.00"), 40, 8, true));
            items.add(new Product("NCF-003", "Lemon Tea", "Iced black tea with fresh lemon.", Category.NON_COFFEE, new BigDecimal("110.00"), 40, 8, true));
            items.add(new Product("PAS-001", "Croissant", "Flaky butter croissant, served warm.", Category.PASTRIES, new BigDecimal("95.00"), 20, 5, true));
            items.add(new Product("PAS-002", "Muffin", "Blueberry muffin with crumble top.", Category.PASTRIES, new BigDecimal("85.00"), 20, 5, true));
            items.add(new Product("PAS-003", "Cookie", "Chewy chocolate chip cookie.", Category.PASTRIES, new BigDecimal("60.00"), 30, 5, true));
            items.add(new Product("DES-001", "Cheesecake", "Burnt Basque cheesecake slice.", Category.DESSERTS, new BigDecimal("185.00"), 12, 3, true));
            String[] images = {"americano.jpg", "latte.jpg", "cappuccino.jpg", "espresso.jpg", "green-tea.jpg", "milk-tea.jpg",
                "lemon-tea.jpg", "croissant.jpg", "muffin.jpg", "cookie.jpg", "cheesecake.jpg"};
            for (int i = 0; i < images.length; i++){
                items.get(i).setImage(images[i]);
            }
        }

        @Override
        protected Product fromRow(String[] row){

            String description = row.length > 7 ? row[7] : "";
            Product p = new Product(row[0], row[1], description, Category.valueOf(row[2]), new BigDecimal(row[3]),
                Integer.parseInt(row[4]), Integer.parseInt(row[5]), Boolean.parseBoolean(row[6]));
            if (row.length > 8) p.setImage(row[8]);
            return p;
        }

        @Override
        protected String[] toRow(Product p){
            return new String[]{p.getSku(), p.getName(), p.getCategory().name(), p.getPrice().toPlainString(),
                String.valueOf(p.getStock()), String.valueOf(p.getLowStockThreshold()), String.valueOf(p.isAvailable()), p.getDescription(), p.getImage()};
        }

        public void exportTo(Path target){
            List<String[]> rows = new ArrayList<>();
            rows.add(new String[]{"SKU", "Name", "Category", "Price", "Stock", "Low Stock At", "Available", "Description", "Image"});
            rows.addAll(toRows(items));
            new DataFile(target).writeRows(rows);
        }

        public List<Product> byCategory(Category category){
            List<Product> result = new ArrayList<>();
            for (Product p : items){
                if (category == null || p.getCategory() == category) result.add(p);
            }
            return result;
        }

        public List<Product> search(Category category, String text){
            String query = text == null ? "" : text.trim().toLowerCase();
            List<Product> result = new ArrayList<>();
            for (Product p : byCategory(category)){
                if (query.isEmpty() || p.getName().toLowerCase().contains(query) || p.getSku().toLowerCase().contains(query)) {
                    result.add(p);
                }
            }
            return result;
        }

        public Product find(String sku){
            for (Product p : items){
                if (p.getSku().equalsIgnoreCase(sku)) return p;
            }
            return null;
        }

        public static String validate(String name, BigDecimal price, int stock){
            if (name == null || name.isBlank()) return "Please enter a product name.";
            if (price == null || price.signum() <= 0) return "Price must be greater than 0.";
            if (stock < 0) return "Stock cannot be negative.";
            return null;
        }

        public String add(Product product){
            if (product.getSku() == null || product.getSku().isBlank()) return "Please enter a SKU.";
            if (find(product.getSku()) != null) return "SKU \"" + product.getSku() + "\" already exists.";
            String error = validate(product.getName(), product.getPrice(), product.getStock());
            if (error != null) return error;
            items.add(product);
            save();
            return null;
        }

        public void deduct(String sku, int quantity){
            Product p = find(sku);
            if (p == null) return;
            p.setStock(Math.max(0, p.getStock() - quantity));
            save();
        }

        public void restock(String sku, int quantity){
            Product p = find(sku);
            if (p == null) return;
            p.setStock(p.getStock() + quantity);
            save();
        }

        public int countLive(){
            int count = 0;
            for (Product p : items){
                if (p.isSellable()) count++;
            }
            return count;
        }

        public int countSoldOut(){
            int count = 0;
            for (Product p : items){
                if (p.isSoldOut()) count++;
            }
            return count;
        }

        public int countLowStock(){
            int count = 0;
            for (Product p : items){
                if (p.isLowStock()) count++;
            }
            return count;
        }
    }

    public static enum Category {
        COFFEE("Coffee", "coffee"),
        NON_COFFEE("Non-Coffee", "emoji_food_beverage"),
        PASTRIES("Pastries", "bakery_dining"),
        MEALS("Meals", "lunch_dining"),
        DESSERTS("Desserts", "cake");

        private final String label;
        private final String icon;

        Category(String label, String icon){
            this.label = label;
            this.icon = icon;
        }

        public String getIcon(){
            return icon;
        }

        public String getLabel(){
            return label;
        }

        @Override
        public String toString(){
            return label;
        }
    }
}
