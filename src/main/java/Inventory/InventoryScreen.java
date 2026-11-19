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
import java.util.LinkedHashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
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
    private final boolean readOnly;

    public InventoryScreen(POSCAFE app){
        super(app);
        inventory = app.getInventory();
        readOnly = !app.getCurrentUser().isAdmin();

        VBox titleBox = new VBox(4,
            UI.label("CATALOG", "eyebrow"),
            UI.label("Inventory", "display"),
            UI.label(readOnly ? "View only — stock levels and what's on the POS. Ask an admin to make changes."
                : "Menu management — edit prices, stock and availability", "muted"));
        HBox titleBar = UI.row(12, titleBox, UI.spacer());
        if (readOnly) {
            titleBar.getChildren().add(UI.label("VIEW ONLY", "badge"));
        } else {
            Button exportButton = UI.button("download", "Export CSV", "btn-ghost", this::exportCsv);
            Button addButton = UI.button("add", "Add New Product", "btn-primary", () -> openProductDialog(null));
            Button editButton = UI.button("edit", "Edit Product", "btn-ghost", this::openProductPicker);
            Button categoriesButton = UI.button("storefront", "Categories", "btn-ghost", this::openCategoryManager);
            titleBar.getChildren().addAll(exportButton, categoriesButton, editButton, addButton);
        }

        int total = inventory.all().size();
        int live = inventory.countLive();
        List<String> lowNames = new ArrayList<>();
        for (Product p : inventory.all()){
            if (p.isLowStock()) lowNames.add(p.getName());
        }
        HBox statsRow = new HBox(16,
            makeStatCard("inventory_2", "TOTAL ITEMS", String.valueOf(total), inventory.getCategories().all().size() + " categories", ""),
            makeStatCard("storefront", "LIVE ON POS", String.valueOf(live), (total == 0 ? 0 : Math.round(100.0 * live / total)) + "% of catalog", "sage"),
            makeStatCard("block", "SOLD OUT", String.valueOf(inventory.countSoldOut()), "Needs restocking", "danger"),
            makeStatCard("warning", "LOW STOCK", String.valueOf(lowNames.size()), lowNames.isEmpty() ? "All stocked up" : String.join(", ", lowNames), "amber"));

        ToggleGroup group = new ToggleGroup();
        List<ToggleButton> tabs = new ArrayList<>();
        tabs.add(makeTab("storefront", "All Items (" + total + ")", null, group));
        for (Category category : inventory.getCategories().all()){
            tabs.add(makeTab(category.getIcon(), category.getLabel() + " (" + inventory.byCategory(category).size() + ")", category, group));
        }
        tabs.get(0).setSelected(true);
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

        VBox tableCard = new VBox(16, UI.row(12, UI.chipStrip(tabs), searchField), UI.divider(), table);
        tableCard.getStyleClass().add("section");
        tableCard.setPadding(new Insets(20));

        VBox content = new VBox(24, titleBar, statsRow, tableCard);
        content.setPadding(new Insets(24));

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        root.getChildren().add(scroll);
    }

    private void openCategoryManager(){
        VBox body = new VBox(16);
        Modal modal = new Modal(app, body, 560);
        Button closeX = UI.button("", "btn-icon", () -> modal.close(true));
        closeX.setGraphic(UI.icon("close", 16));
        closeX.setAccessibleText("Close");
        VBox titles = new VBox(2, UI.label("Categories", "headline"), UI.label("Rename, re-icon, add or remove menu categories", "muted"));
        Button done = UI.button("Done", "btn-primary", () -> modal.close(true));
        done.setMaxWidth(Double.MAX_VALUE);
        body.getChildren().addAll(UI.row(12, titles, UI.spacer(), closeX), UI.divider(), categoryEditor(app), done);
        modal.showAndWait();
        app.showInventoryScreen();
    }

    public static VBox categoryEditor(POSCAFE app){
        CategoryStore categories = app.getInventory().getCategories();
        VBox list = new VBox(8);
        Label message = UI.label("", "error-text");
        message.setWrapText(true);
        Runnable[] refresh = new Runnable[1];
        refresh[0] = () -> {
            list.getChildren().clear();
            for (Category c : categories.all()){
                TextField name = new TextField(c.getLabel());
                HBox.setHgrow(name, Priority.ALWAYS);
                Runnable rename = () -> {
                    if (name.getText().trim().equals(c.getLabel())) return;
                    String error = categories.rename(c, name.getText());
                    message.setText(error == null ? "" : "\u26a0  " + error);
                    if (error != null) name.setText(c.getLabel());
                };
                name.setOnAction(e -> rename.run());
                name.focusedProperty().addListener((obs, was, now) -> { if (!now) rename.run(); });
                ComboBox<String> icon = iconPicker(c.getIcon());
                icon.setOnAction(e -> {
                    c.setIcon(icon.getValue());
                    categories.save();
                });
                int count = app.getInventory().byCategory(c).size();
                Button remove = UI.button("", "btn-icon", () -> {
                    String error = categories.remove(c, app.getInventory());
                    message.setText(error == null ? "" : "\u26a0  " + error);
                    refresh[0].run();
                });
                remove.setGraphic(UI.icon("delete", 16));
                remove.setAccessibleText("Remove " + c.getLabel());
                Label used = UI.label(count + (count == 1 ? " item" : " items"), "muted", "small");
                used.setMinWidth(54);
                list.getChildren().add(UI.row(10, icon, name, used, remove));
            }
            if (list.getChildren().isEmpty()) list.getChildren().add(UI.label("No categories yet. Add your first one below.", "muted"));
        };
        refresh[0].run();

        TextField newName = new TextField();
        newName.setPromptText("New category, e.g. Frappes");
        HBox.setHgrow(newName, Priority.ALWAYS);
        ComboBox<String> newIcon = iconPicker("storefront");
        Button add = UI.button("add", "Add", "btn-ghost", () -> {});
        add.setOnAction(e -> {
            String error = categories.add(newName.getText(), newIcon.getValue());
            message.setText(error == null ? "" : "\u26a0  " + error);
            if (error == null) {
                newName.clear();
                refresh[0].run();
            }
        });
        newName.setOnAction(e -> add.fire());

        ScrollPane scroll = new ScrollPane(list);
        scroll.setFitToWidth(true);
        scroll.setPrefViewportHeight(260);
        return new VBox(12, scroll, UI.divider(), UI.row(10, newIcon, newName, add), message);
    }

    public static ComboBox<String> iconPicker(String selected){
        ComboBox<String> box = new ComboBox<>();
        box.getItems().addAll(CategoryStore.ICONS);
        box.setValue(CategoryStore.ICONS.contains(selected) ? selected : "storefront");
        box.setCellFactory(list -> new IconCell());
        box.setButtonCell(new IconCell());
        box.setAccessibleText("Category icon");
        box.setMinWidth(84);
        box.setPrefWidth(84);
        return box;
    }

    private static class IconCell extends javafx.scene.control.ListCell<String> {
        @Override
        protected void updateItem(String icon, boolean empty){
            super.updateItem(icon, empty);
            setText(null);
            setGraphic(empty || icon == null ? null : UI.icon(icon, 20));
        }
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
        // staff can't change what's on the POS, so they don't get the ON POS column at all
        String[] headers = readOnly ? new String[]{"PRODUCT & SKU", "CATEGORY", "PRICE", "STOCK", "STATUS"}
            : new String[]{"PRODUCT & SKU", "CATEGORY", "PRICE", "STOCK", "STATUS", "ON POS"};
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

            List<Node> cells = new ArrayList<>(List.of(name, UI.label(p.getCategory().getLabel(), "oat"), UI.label(Order.peso(p.getPrice()), "body-bold", "peach"), stock, status));
            if (!readOnly) {
                ToggleButton live = UI.toggleSwitch(p.isAvailable(), "Show " + p.getName() + " on POS");
                live.setOnAction(e -> {
                    p.setAvailable(live.isSelected());
                    inventory.save();
                });
                cells.add(live);
            }
            for (int c = 0; c < cells.size(); c++){
                GridPane.setMargin(cells.get(c), new Insets(10, 0, 10, 0));
                table.add(cells.get(c), c, row);
            }
            row++;
        }
        if (row == 1) {
            table.add(UI.label("No products match.", "muted"), 0, 1, headers.length, 1);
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
        categoryInput.getItems().addAll(inventory.getCategories().all());
        categoryInput.setValue(isNew ? (selectedCategory != null ? selectedCategory : categoryInput.getItems().isEmpty() ? null : categoryInput.getItems().get(0)) : product.getCategory());
        if (isNew && categoryInput.getValue() != null) {
            skuInput.setText(inventory.nextSku(categoryInput.getValue()));
            categoryInput.valueProperty().addListener((obs, old, now) -> {
                if (now != null && (skuInput.getText().isBlank() || (old != null && skuInput.getText().equals(inventory.nextSku(old))))) skuInput.setText(inventory.nextSku(now));
            });
        }
        categoryInput.setMaxWidth(Double.MAX_VALUE);
        TextField priceInput = new TextField(isNew ? "" : product.getPrice().toPlainString());
        priceInput.setPromptText("0.00");
        TextArea descriptionInput = new TextArea(isNew ? "" : product.getDescription());
        descriptionInput.setPromptText("Short description shown on the POS menu card");
        descriptionInput.setPrefRowCount(2);
        descriptionInput.setWrapText(true);
        TextField stockInput = new TextField(isNew ? "0" : String.valueOf(product.getStock()));
        TextField lowInput = new TextField(isNew ? "5" : String.valueOf(product.getLowStockThreshold()));
        VariationEditor sizesInput = new VariationEditor("Add custom size variations (replaces the category's sizes)", "Size", isNew ? "" : product.getSizes());
        VariationEditor flavorsInput = new VariationEditor("Add flavor variations", "Flavor", isNew ? "" : product.getFlavors());

        String[] image = {isNew ? "" : product.getImage()};
        ToggleButton liveInput = UI.toggleSwitch(isNew || product.isAvailable(), "Show on POS");

        Label error = UI.label("", "error-text");
        StackPane imagePreview = new StackPane();
        Button clearImage = UI.button("delete", "Remove Picture", "btn-ghost", () -> {});
        Runnable showImage = () -> {
            imagePreview.getChildren().setAll(thumbnail(image[0]));
            clearImage.setDisable(image[0].isEmpty());
        };
        clearImage.setOnAction(e -> {
            image[0] = "";
            showImage.run();
        });
        Main.POSCAFE.ImageDropZone imageInput = new Main.POSCAFE.ImageDropZone(app, "Choose a product picture", imagePreview, file -> {
            try {
                Path cropped = Main.POSCAFE.ImageCropper.crop(app, file, Main.POSCAFE.ImageCropper.CARD, "Crop Product Picture");
                if (cropped == null) return;
                image[0] = ProductImages.importImage(cropped);
                error.setText("");
                showImage.run();
            } catch (IllegalArgumentException | UncheckedIOException ex) {
                error.setText("⚠  " + ex.getMessage());
            }
        });
        showImage.run();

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
        form.add(UI.field("Picture", new VBox(8, imageInput, clearImage)), 0, 3, 2, 1);
        form.add(UI.field("Stock quantity *", stockInput), 0, 4);
        form.add(UI.field("Low-stock alert at", lowInput), 1, 4);
        form.add(sizesInput, 0, 5, 2, 1);
        form.add(flavorsInput, 0, 6, 2, 1);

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
                if (message == null && categoryInput.getValue() == null) message = "Add a category first (Categories button).";
                String sizes = Option.format(Option.parse("Size", sizesInput.getText()));
                String flavors = Option.format(Option.parse("Flavor", flavorsInput.getText()));
                if (message == null && isNew) {
                    Product added = new Product(skuInput.getText().trim().toUpperCase(), name, description, categoryInput.getValue(), price, stock, low, liveInput.isSelected());
                    added.setImage(image[0]);
                    added.setSizes(sizes);
                    added.setFlavors(flavors);
                    message = inventory.add(added);
                } else if (message == null) {
                    product.setName(name);
                    product.setDescription(description);
                    product.setImage(image[0]);
                    product.setSizes(sizes);
                    product.setFlavors(flavors);
                    product.setCategory(categoryInput.getValue());
                    product.setPrice(price);
                    product.setStock(stock);
                    product.setLowStockThreshold(low);
                    product.setAvailable(liveInput.isSelected());
                    inventory.save();
                }
            } catch (NumberFormatException ex) {
                message = "Stock and low-stock alert must be whole numbers.";
            } catch (IllegalArgumentException ex) {
                message = ex.getMessage();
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

    /** Checkbox that reveals one row per variation: name, extra cost, and +/- buttons. getText() uses the Option.parse format. */
    public static class VariationEditor extends VBox {
        private final CheckBox enabled;
        private final VBox rows = new VBox(8);
        private final String group;

        public VariationEditor(String title, String group, String initial){
            super(8);
            this.group = group;
            enabled = new CheckBox(title);
            rows.visibleProperty().bind(enabled.selectedProperty());
            rows.managedProperty().bind(enabled.selectedProperty());
            rows.setPadding(new Insets(0, 0, 0, 28));
            enabled.selectedProperty().addListener((obs, was, now) -> {
                if (now && rows.getChildren().isEmpty()) addRow(null, "", "");
            });
            for (Option o : Option.parse(group, initial)){
                addRow(null, o.getName(), o.getPrice().signum() == 0 ? "" : o.getPrice().stripTrailingZeros().toPlainString());
            }
            enabled.setSelected(!rows.getChildren().isEmpty());
            getChildren().addAll(enabled, rows);
        }

        private void addRow(HBox after, String name, String price){
            TextField nameInput = new TextField(name);
            nameInput.setPromptText(group + " name, e.g. " + (group.equals("Size") ? "Large" : "Vanilla"));
            // commas and + are the separators in the stored text, so keep them out of names
            nameInput.setTextFormatter(new TextFormatter<String>(c -> c.getControlNewText().matches("[^,+]*") ? c : null));
            HBox.setHgrow(nameInput, Priority.ALWAYS);
            TextField priceInput = new TextField(price);
            priceInput.setPromptText("+₱ 0");
            priceInput.setAccessibleText("Extra cost");
            priceInput.setTextFormatter(new TextFormatter<String>(c -> c.getControlNewText().matches("\\d{0,6}(\\.\\d{0,2})?") ? c : null));
            priceInput.setPrefWidth(90);
            priceInput.setMinWidth(90);
            HBox row = UI.row(8, nameInput, priceInput);
            Button add = UI.button("", "btn-icon", () -> addRow(row, "", ""));
            add.setGraphic(UI.icon("add", 16));
            add.setAccessibleText("Add another " + group.toLowerCase());
            Button remove = UI.button("", "btn-icon", () -> {
                rows.getChildren().remove(row);
                if (rows.getChildren().isEmpty()) enabled.setSelected(false);
            });
            remove.setGraphic(UI.icon("remove", 16));
            remove.setAccessibleText("Remove this " + group.toLowerCase());
            row.getChildren().addAll(add, remove);
            rows.getChildren().add(after == null ? rows.getChildren().size() : rows.getChildren().indexOf(after) + 1, row);
            if (after != null) javafx.application.Platform.runLater(nameInput::requestFocus);
        }

        public String getText(){
            if (!enabled.isSelected()) return "";
            List<String> parts = new ArrayList<>();
            for (Node n : rows.getChildren()){
                List<Node> cells = ((HBox) n).getChildren();
                String name = ((TextField) cells.get(0)).getText().trim();
                String price = ((TextField) cells.get(1)).getText().trim();
                if (name.isEmpty() && price.isEmpty()) continue;
                parts.add(price.isEmpty() ? name : name + " +" + price);
            }
            return String.join(", ", parts);
        }

        public void clear(){
            rows.getChildren().clear();
            enabled.setSelected(false);
        }
    }

    /** 160x100 preview of a product picture, or a note when there is none. */
    private static Node thumbnail(String file){
        String url = ProductImages.url(file);
        if (url == null) {
            return UI.row(8, UI.icon("block", 20), UI.label(file.isEmpty() ? "No picture (uses category default)" : file + " (missing)", "muted", "small"));
        }
        javafx.scene.image.ImageView thumb = new javafx.scene.image.ImageView(new javafx.scene.image.Image(url, 320, 200, true, true, true));
        thumb.setFitWidth(160);
        thumb.setFitHeight(100);
        thumb.setPreserveRatio(true);
        javafx.scene.shape.Rectangle clip = new javafx.scene.shape.Rectangle(160, 100);
        clip.setArcWidth(16);
        clip.setArcHeight(16);
        thumb.setClip(clip);
        return thumb;
    }

    public static class Product {
        private final String sku;
        private String name;
        private String description;
        private String image = "";
        private String sizes = "";
        private String flavors = "";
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

        public String getSizes(){
            return sizes;
        }

        /** Comma list like "Small, Large +30"; throws IllegalArgumentException if malformed. */
        public void setSizes(String sizes){
            this.sizes = Option.format(Option.parse("Size", sizes));
        }

        public String getFlavors(){
            return flavors;
        }

        public void setFlavors(String flavors){
            this.flavors = Option.format(Option.parse("Flavor", flavors));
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
        private static final List<String> TYPES = List.of("png", "jpg", "jpeg", "gif");
        private static Path dataDir;
        private static Map<String, String> labels;

        public static void setDataDir(Path dir){
            dataDir = dir;
        }

        public static boolean isUpload(String file){
            return file != null && file.startsWith("product-") && !file.contains("/") && !file.contains("\\");
        }

        public static String importImage(Path source){
            String name = source.getFileName().toString();
            String ext = name.contains(".") ? name.substring(name.lastIndexOf('.') + 1).toLowerCase() : "";
            if (!TYPES.contains(ext)) throw new IllegalArgumentException("Use a PNG, JPG or GIF image.");
            String target = "product-" + System.currentTimeMillis() + "." + ext;
            try {
                java.nio.file.Files.createDirectories(dataDir);
                java.nio.file.Files.copy(source, dataDir.resolve(target));
            } catch (IOException e) {
                throw new UncheckedIOException("Cannot copy picture", e);
            }
            return target;
        }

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
            if (isUpload(file)) {
                Path path = dataDir == null ? null : dataDir.resolve(file);
                return path != null && java.nio.file.Files.exists(path) ? path.toUri().toString() : null;
            }
            URL url = ProductImages.class.getResource("/products/" + file);
            return url == null ? null : url.toExternalForm();
        }

        private static String categoryDefault(Category category){
            return switch (category.getId()) {
                case "MEALS" -> "sandwich.jpg";
                case "DESSERTS" -> "cheesecake.jpg";
                default -> null;
            };
        }
    }

    public static class InventoryStore extends CsvStore<Product> {
        private final CategoryStore categories;

        public InventoryStore(Path dataDir){
            this(dataDir, new CategoryStore(dataDir));
        }

        public InventoryStore(Path dataDir, CategoryStore categories){
            super(dataDir.resolve("products.csv"));
            this.categories = categories;
            if (exists()) {
                load();
            } else {
                addSample();
            }
        }

        public void addSample(){
            for (Product p : sampleProducts()){
                if (find(p.getSku()) == null) items.add(p);
            }
            save();
        }

        public List<Product> sampleProducts(){
            List<Product> sample = new ArrayList<>();
            sampleInto(sample);
            return sample;
        }

        private void sampleInto(List<Product> items){
            items.add(new Product("COF-001", "Americano", "Double espresso shot over hot water.", categories.get("COFFEE"), new BigDecimal("120.00"), 50, 10, true));
            items.add(new Product("COF-002", "Latte", "Espresso with steamed milk and light foam.", categories.get("COFFEE"), new BigDecimal("150.00"), 50, 10, true));
            items.add(new Product("COF-003", "Cappuccino", "Espresso, steamed milk and thick milk foam.", categories.get("COFFEE"), new BigDecimal("150.00"), 50, 10, true));
            items.add(new Product("COF-004", "Espresso", "Single-origin double ristretto.", categories.get("COFFEE"), new BigDecimal("100.00"), 50, 10, true));
            items.add(new Product("NCF-001", "Green Tea", "Brewed Japanese green tea.", categories.get("NON_COFFEE"), new BigDecimal("110.00"), 40, 8, true));
            items.add(new Product("NCF-002", "Milk Tea", "Black tea with milk and brown sugar.", categories.get("NON_COFFEE"), new BigDecimal("130.00"), 40, 8, true));
            items.add(new Product("NCF-003", "Lemon Tea", "Iced black tea with fresh lemon.", categories.get("NON_COFFEE"), new BigDecimal("110.00"), 40, 8, true));
            items.add(new Product("PAS-001", "Croissant", "Flaky butter croissant, served warm.", categories.get("PASTRIES"), new BigDecimal("95.00"), 20, 5, true));
            items.add(new Product("PAS-002", "Muffin", "Blueberry muffin with crumble top.", categories.get("PASTRIES"), new BigDecimal("85.00"), 20, 5, true));
            items.add(new Product("PAS-003", "Cookie", "Chewy chocolate chip cookie.", categories.get("PASTRIES"), new BigDecimal("60.00"), 30, 5, true));
            items.add(new Product("DES-001", "Cheesecake", "Burnt Basque cheesecake slice.", categories.get("DESSERTS"), new BigDecimal("185.00"), 12, 3, true));
            String[] images = {"americano.jpg", "latte.jpg", "cappuccino.jpg", "espresso.jpg", "green-tea.jpg", "milk-tea.jpg",
                "lemon-tea.jpg", "croissant.jpg", "muffin.jpg", "cookie.jpg", "cheesecake.jpg"};
            for (int i = 0; i < images.length; i++){
                items.get(i).setImage(images[i]);
            }
        }

        @Override
        protected Product fromRow(String[] row){

            String description = row.length > 7 ? row[7] : "";
            Product p = new Product(row[0], row[1], description, categories.get(row[2]), new BigDecimal(row[3]),
                Integer.parseInt(row[4]), Integer.parseInt(row[5]), Boolean.parseBoolean(row[6]));
            if (row.length > 8) p.setImage(row[8]);
            if (row.length > 9) p.setSizes(row[9]);
            if (row.length > 10) p.setFlavors(row[10]);
            return p;
        }

        @Override
        protected String[] toRow(Product p){
            return new String[]{p.getSku(), p.getName(), p.getCategory().getId(), p.getPrice().toPlainString(),
                String.valueOf(p.getStock()), String.valueOf(p.getLowStockThreshold()), String.valueOf(p.isAvailable()), p.getDescription(), p.getImage(), p.getSizes(), p.getFlavors()};
        }

        public void exportTo(Path target){
            List<String[]> rows = new ArrayList<>();
            rows.add(new String[]{"SKU", "Name", "Category", "Price", "Stock", "Low Stock At", "Available", "Description", "Image", "Sizes", "Flavors"});
            rows.addAll(toRows(items));
            new DataFile(target).writeRows(rows);
        }

        public CategoryStore getCategories(){
            return categories;
        }

        public String nextSku(Category category){
            String prefix = category.getId().replaceAll("[^A-Z0-9]", "");
            prefix = (prefix + "XXX").substring(0, 3);
            int n = 1;
            while (find(String.format("%s-%03d", prefix, n)) != null) n++;
            return String.format("%s-%03d", prefix, n);
        }

        public void clear(){
            items.clear();
            save();
        }

        public record ImportResult(int added, int updated, List<String> errors) {}

        public ImportResult importFrom(Path source){
            int added = 0, updated = 0;
            List<String> errors = new ArrayList<>();
            List<String[]> rows = new DataFile(source).readRows();
            for (int i = 0; i < rows.size(); i++){
                String[] row = rows.get(i);
                if (i == 0 && row[0].trim().equalsIgnoreCase("SKU")) continue;
                String where = "Row " + (i + 1) + ": ";
                try {
                    if (row.length < 7) throw new IllegalArgumentException("needs at least SKU, Name, Category, Price, Stock, Low Stock At, Available.");
                    String sku = row[0].trim().toUpperCase();
                    if (sku.isEmpty()) throw new IllegalArgumentException("SKU is empty.");
                    Category category = categories.find(row[2].trim());
                    if (category == null) category = categories.findByLabel(row[2]);
                    if (category == null) {
                        String error = categories.add(row[2], "storefront");
                        if (error != null) throw new IllegalArgumentException(error);
                        category = categories.findByLabel(row[2]);
                    }
                    BigDecimal price = new BigDecimal(row[3].trim());
                    int stock = Integer.parseInt(row[4].trim());
                    int low = Integer.parseInt(row[5].trim());
                    String error = validate(row[1].trim(), price, stock);
                    if (error == null && low < 0) error = "Low stock level cannot be negative.";
                    if (error != null) throw new IllegalArgumentException(error);
                    String description = row.length > 7 ? row[7].trim() : "";
                    String sizes = row.length > 9 ? Option.format(Option.parse("Size", row[9])) : null;
                    String flavors = row.length > 10 ? Option.format(Option.parse("Flavor", row[10])) : null;
                    Product p = find(sku);
                    if (p == null) {
                        p = new Product(sku, row[1].trim(), description, category, price, stock, low, Boolean.parseBoolean(row[6].trim()));
                        items.add(p);
                        added++;
                    } else {
                        p.setName(row[1].trim());
                        p.setDescription(description);
                        p.setCategory(category);
                        p.setPrice(price);
                        p.setStock(stock);
                        p.setLowStockThreshold(low);
                        p.setAvailable(Boolean.parseBoolean(row[6].trim()));
                        updated++;
                    }
                    if (row.length > 8) p.setImage(row[8].trim());
                    if (sizes != null) p.setSizes(sizes);
                    if (flavors != null) p.setFlavors(flavors);
                } catch (NumberFormatException ex) {
                    errors.add(where + "price, stock and low-stock level must be numbers.");
                } catch (IllegalArgumentException ex) {
                    errors.add(where + ex.getMessage());
                }
            }
            save();
            return new ImportResult(added, updated, errors);
        }

        public List<Product> byCategory(Category category){
            List<Product> result = new ArrayList<>();
            for (Product p : items){
                if (category == null || p.getCategory().equals(category)) result.add(p);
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

    public static class Option {
        public enum Kind { ONE, MANY }

        private final String group;
        private final Kind kind;
        private final String name;
        private final BigDecimal price;
        private final Set<String> categoryIds;

        public Option(String group, Kind kind, String name, BigDecimal price, Set<String> categoryIds){
            this.group = group;
            this.kind = kind;
            this.name = name;
            this.price = price;
            this.categoryIds = new LinkedHashSet<>(categoryIds);
        }

        public String getGroup(){
            return group;
        }

        public Kind getKind(){
            return kind;
        }

        public String getName(){
            return name;
        }

        public BigDecimal getPrice(){
            return price;
        }

        public boolean appliesTo(Category category){
            return categoryIds.contains(category.getId());
        }

        public Set<String> getCategoryIds(){
            return new LinkedHashSet<>(categoryIds);
        }

        public static String label(List<Option> options){
            List<String> names = new ArrayList<>();
            for (Option o : options){
                names.add(o.getName());
            }
            return String.join(", ", names);
        }

        /** Parses "Small, Medium +20, Large +35" into single-choice options of one group. */
        public static List<Option> parse(String group, String text){
            List<Option> result = new ArrayList<>();
            if (text == null) return result;
            for (String part : text.split(",")){
                String item = part.trim();
                if (item.isEmpty()) continue;
                BigDecimal price = BigDecimal.ZERO;
                int plus = item.lastIndexOf('+');
                if (plus >= 0) {
                    try {
                        price = new BigDecimal(item.substring(plus + 1).trim());
                    } catch (NumberFormatException ex) {
                        throw new IllegalArgumentException(group + " \"" + item + "\": write extra cost like \"Large +30\".");
                    }
                    item = item.substring(0, plus).trim();
                }
                if (item.isEmpty()) throw new IllegalArgumentException(group + " names cannot be empty.");
                if (price.signum() < 0) throw new IllegalArgumentException(group + " \"" + item + "\" cannot cost less than 0.");
                for (Option o : result){
                    if (o.getName().equalsIgnoreCase(item)) throw new IllegalArgumentException(group + " \"" + item + "\" is listed twice.");
                }
                result.add(new Option(group, Kind.ONE, item, price, Set.of()));
            }
            return result;
        }

        public static String format(List<Option> options){
            List<String> parts = new ArrayList<>();
            for (Option o : options){
                parts.add(o.getName() + (o.getPrice().signum() == 0 ? "" : " +" + o.getPrice().stripTrailingZeros().toPlainString()));
            }
            return String.join(", ", parts);
        }

        public static BigDecimal total(List<Option> options){
            BigDecimal total = BigDecimal.ZERO;
            for (Option o : options){
                total = total.add(o.getPrice());
            }
            return total;
        }
    }

    public static class OptionStore extends CsvStore<Option> {
        public OptionStore(Path dataDir){
            super(dataDir.resolve("options.csv"));
            if (exists()) {
                load();
            } else {
                seed();
                save();
            }
        }

        private void seed(){
            Set<String> drinks = Set.of("COFFEE", "NON_COFFEE");
            Set<String> coffee = Set.of("COFFEE");
            Set<String> tea = Set.of("NON_COFFEE");
            items.add(new Option("Size", Option.Kind.ONE, "Regular", new BigDecimal("0.00"), drinks));
            items.add(new Option("Size", Option.Kind.ONE, "Large", new BigDecimal("30.00"), drinks));
            items.add(new Option("Temperature", Option.Kind.ONE, "Hot", new BigDecimal("0.00"), coffee));
            items.add(new Option("Temperature", Option.Kind.ONE, "Iced", new BigDecimal("10.00"), coffee));
            items.add(new Option("Sugar", Option.Kind.ONE, "100% sugar", new BigDecimal("0.00"), tea));
            items.add(new Option("Sugar", Option.Kind.ONE, "50% sugar", new BigDecimal("0.00"), tea));
            items.add(new Option("Sugar", Option.Kind.ONE, "No sugar", new BigDecimal("0.00"), tea));
            items.add(new Option("Add-ons", Option.Kind.MANY, "Extra shot", new BigDecimal("40.00"), coffee));
            items.add(new Option("Add-ons", Option.Kind.MANY, "Oat milk", new BigDecimal("35.00"), drinks));
            items.add(new Option("Add-ons", Option.Kind.MANY, "Whipped cream", new BigDecimal("20.00"), drinks));
            items.add(new Option("Add-ons", Option.Kind.MANY, "Pearls", new BigDecimal("25.00"), tea));
        }

        @Override
        protected Option fromRow(String[] row){
            Set<String> ids = new LinkedHashSet<>();
            for (String c : row[4].split(";")){
                if (!c.isBlank()) ids.add(c.trim());
            }
            return new Option(row[0], Option.Kind.valueOf(row[1]), row[2], new BigDecimal(row[3]), ids);
        }

        @Override
        protected String[] toRow(Option o){
            return new String[]{o.getGroup(), o.getKind().name(), o.getName(), o.getPrice().toPlainString(), String.join(";", o.getCategoryIds())};
        }

        public Map<String, List<Option>> groupsFor(Category category){
            Map<String, List<Option>> groups = new LinkedHashMap<>();
            for (Option o : items){
                if (o.appliesTo(category)) groups.computeIfAbsent(o.getGroup(), k -> new ArrayList<>()).add(o);
            }
            return groups;
        }

        /** Category options, with the product's own sizes replacing the category's and its flavors added. */
        public Map<String, List<Option>> groupsFor(Product product){
            Map<String, List<Option>> groups = groupsFor(product.getCategory());
            List<Option> sizes = Option.parse("Size", product.getSizes());
            List<Option> flavors = Option.parse("Flavor", product.getFlavors());
            if (!sizes.isEmpty()) groups.put("Size", sizes);
            if (!flavors.isEmpty()) groups.put("Flavor", flavors);
            return groups;
        }
    }

    public static class Category {
        private final String id;
        private String label;
        private String icon;

        public Category(String id, String label, String icon){
            this.id = id;
            this.label = label;
            this.icon = icon;
        }

        public String getId(){
            return id;
        }

        public String getLabel(){
            return label;
        }

        public void setLabel(String label){
            this.label = label;
        }

        public String getIcon(){
            return icon;
        }

        public void setIcon(String icon){
            this.icon = icon;
        }

        @Override
        public boolean equals(Object other){
            return other instanceof Category c && c.id.equals(id);
        }

        @Override
        public int hashCode(){
            return id.hashCode();
        }

        @Override
        public String toString(){
            return label;
        }
    }

    public static class CategoryStore extends CsvStore<Category> {
        public static final List<String> ICONS = List.of("coffee", "emoji_food_beverage", "bakery_dining", "lunch_dining", "cake",
            "restaurant", "takeout_dining", "storefront", "sell");

        public CategoryStore(Path dataDir){
            super(dataDir.resolve("categories.csv"));
            if (exists()) {
                load();
            } else {
                addSample();
            }
        }

        public static List<Category> sampleCategories(){
            return List.of(new Category("COFFEE", "Coffee", "coffee"), new Category("NON_COFFEE", "Non-Coffee", "emoji_food_beverage"),
                new Category("PASTRIES", "Pastries", "bakery_dining"), new Category("MEALS", "Meals", "lunch_dining"), new Category("DESSERTS", "Desserts", "cake"));
        }

        public void addSample(){
            for (Category c : sampleCategories()){
                if (find(c.getId()) == null) items.add(c);
            }
            save();
        }

        @Override
        protected Category fromRow(String[] row){
            return new Category(row[0], row[1], row.length > 2 && !row[2].isBlank() ? row[2] : "storefront");
        }

        @Override
        protected String[] toRow(Category c){
            return new String[]{c.getId(), c.getLabel(), c.getIcon()};
        }

        public Category find(String id){
            for (Category c : items){
                if (c.getId().equalsIgnoreCase(id)) return c;
            }
            return null;
        }

        public Category findByLabel(String label){
            for (Category c : items){
                if (c.getLabel().equalsIgnoreCase(label.trim())) return c;
            }
            return null;
        }

        public Category get(String id){
            Category c = find(id);
            return c != null ? c : new Category(id, "Uncategorized", "storefront");
        }

        public String add(String label, String icon){
            String name = label == null ? "" : label.trim();
            if (name.isEmpty()) return "Please enter a category name.";
            if (findByLabel(name) != null) return "Category \"" + name + "\" already exists.";
            String base = name.toUpperCase().replaceAll("[^A-Z0-9]+", "_").replaceAll("^_|_$", "");
            if (base.isEmpty()) base = "CATEGORY";
            String id = base;
            for (int n = 2; find(id) != null; n++){
                id = base + "_" + n;
            }
            items.add(new Category(id, name, icon == null ? "storefront" : icon));
            save();
            return null;
        }

        public String rename(Category category, String label){
            String name = label == null ? "" : label.trim();
            if (name.isEmpty()) return "Please enter a category name.";
            Category other = findByLabel(name);
            if (other != null && !other.equals(category)) return "Category \"" + name + "\" already exists.";
            category.setLabel(name);
            save();
            return null;
        }

        public String remove(Category category, InventoryStore inventory){
            int used = inventory.byCategory(category).size();
            if (used > 0) return "Move or remove the " + used + " product(s) in " + category.getLabel() + " first.";
            items.remove(category);
            save();
            return null;
        }

        public void clear(){
            items.clear();
            save();
        }
    }
}
