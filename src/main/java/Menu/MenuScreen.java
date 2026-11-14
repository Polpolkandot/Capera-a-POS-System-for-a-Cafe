package Menu;

import Checkout.CheckoutScreen;
import History.HistoryScreen.Order;
import Inventory.InventoryScreen.Category;
import Inventory.InventoryScreen.Product;
import Inventory.InventoryScreen.ProductImages;
import Main.POSCAFE.UI;
import Main.POSCAFE;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

public class MenuScreen extends Main.POSCAFE.Screen{
    @Override
    public String getTitle(){
        return "Menu";
    }

    private static final double MIN_CARD = 190, GAP = 16, SIDE = 24;
    private FlowPane grid;
    private CheckoutScreen checkout;
    private Category selectedCategory = null;
    private TextField searchField;

    private final DoubleProperty cardWidth = new SimpleDoubleProperty(MIN_CARD);

    public MenuScreen(POSCAFE app, CheckoutScreen checkout){
        super(app, new BorderPane());
        this.checkout = checkout;
        BorderPane layout = (BorderPane) root;

        searchField = new TextField();
        searchField.setPromptText("Search menu or SKU...");
        searchField.setPrefWidth(240);
        searchField.setMinWidth(180);
        searchField.textProperty().addListener((obs, old, now) -> refresh());

        ToggleGroup group = new ToggleGroup();
        FlowPane tabs = new FlowPane(8, 8);
        HBox.setHgrow(tabs, Priority.ALWAYS);
        tabs.getChildren().add(makeTab("storefront", "All Items", null, group));
        for (Category category : Category.values()){
            tabs.getChildren().add(makeTab(category.getIcon(), category.getLabel(), category, group));
        }
        ((ToggleButton) tabs.getChildren().get(0)).setSelected(true);

        group.selectedToggleProperty().addListener((obs, old, now) -> {
            if (now == null && old != null) old.setSelected(true);
        });

        HBox topBar = UI.row(12, tabs, searchField);
        topBar.setPadding(new Insets(20, SIDE, 12, SIDE));

        grid = new FlowPane(GAP, GAP);
        grid.setPadding(new Insets(4, SIDE, SIDE, SIDE));
        ScrollPane scroll = new ScrollPane(grid);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.viewportBoundsProperty().addListener((obs, old, now) -> {
            double usable = now.getWidth() - 2 * SIDE;
            int columns = Math.max(1, (int) ((usable + GAP) / (MIN_CARD + GAP)));
            cardWidth.set(Math.floor((usable - GAP * (columns - 1)) / columns));
        });

        layout.setTop(topBar);
        layout.setCenter(scroll);
        refresh();
    }

    private ToggleButton makeTab(String icon, String text, Category category, ToggleGroup group){
        ToggleButton tab = UI.chip(text);
        tab.setGraphic(UI.icon(icon, 16));
        tab.setGraphicTextGap(6);
        tab.setToggleGroup(group);
        tab.setOnAction(e -> {
            selectedCategory = category;
            refresh();
        });
        return tab;
    }

    private void refresh(){
        grid.getChildren().clear();
        for (Product p : app.getInventory().search(selectedCategory, searchField.getText())){
            if (p.isAvailable()) grid.getChildren().add(makeCard(p));
        }
        if (grid.getChildren().isEmpty()) {
            grid.getChildren().add(UI.label("No items here yet.", "muted"));
        }
    }

    private StackPane makeArt(Product product){
        StackPane art = new StackPane();
        art.getStyleClass().add("product-art");
        art.setPrefHeight(118);
        art.setMinHeight(118);
        String url = ProductImages.url(product);
        if (url != null) {
            art.setStyle("-fx-background-image: url('" + url + "'); -fx-background-size: cover; -fx-background-position: center;");
        } else {
            art.getChildren().add(UI.icon(product.getCategory().getIcon(), 48));
        }
        Label status = product.isSoldOut() ? UI.label("Sold out", "badge", "badge-danger")
            : product.isLowStock() ? UI.label(product.getStock() + " left", "badge", "badge-amber")
            : null;
        if (status != null) {
            StackPane.setAlignment(status, Pos.TOP_LEFT);
            StackPane.setMargin(status, new Insets(8));
            art.getChildren().add(status);
        }
        return art;
    }

    private Button makeCard(Product product){
        Label name = UI.label(product.getName(), "title");
        Label description = UI.label(product.getDescription(), "muted", "small");
        description.setWrapText(true);

        description.setMinHeight(34);
        description.setPrefHeight(34);
        description.setMaxHeight(34);
        description.setAlignment(Pos.TOP_LEFT);

        Label add = UI.iconBadge("add", 16, "badge", "badge-peach");
        add.setText("Add");
        HBox bottom = UI.row(8, UI.label(Order.peso(product.getPrice()), "title", "peach"), UI.spacer(), add);

        VBox content = new VBox(8, makeArt(product), name, description, bottom);
        content.prefWidthProperty().bind(cardWidth.subtract(24));

        Button card = new Button();
        card.setGraphic(content);
        card.getStyleClass().add("product-card");
        card.prefWidthProperty().bind(cardWidth);
        card.setAccessibleText("Add " + product.getName());
        if (!product.isSellable()) {
            card.getStyleClass().add("unavailable");
            card.setDisable(true);
        }
        card.setOnAction(e -> checkout.addProduct(product));
        return card;
    }
}
