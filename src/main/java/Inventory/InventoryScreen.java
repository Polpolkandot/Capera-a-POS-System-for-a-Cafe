package Inventory;
import Main.POSCAFE;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;

public class InventoryScreen extends Main.POSCAFE.Screen{
    public InventoryScreen(POSCAFE app){
        super(app);
        root.setStyle( "-fx-background-color: #1c130d");

        Label pageTitle = new Label("Inventory");
        pageTitle.setStyle("-fx-font-family: Arial;" + "-fx-font-weight: bold;" + "-fx-font-size: 30px;" + "-fx-text-fill: white;");
        Label catalogTag = new Label("CATALOG V2.4");
        catalogTag.setStyle("-fx-font-family: Arial;" + "-fx-font-size: 11px;" + "-fx-text-fill: #f7d9c4;" + "-fx-background-color: #3b2a21;" + "-fx-background-radius: 20px;" + "-fx-padding: 4 12 4 12;");
        HBox titleRow = new HBox(10);
        titleRow.setAlignment(Pos.CENTER_LEFT);
        titleRow.getChildren().addAll(pageTitle, catalogTag);

        Label pageSub = new Label("Menu management — edit prices and availability");
        pageSub.setStyle("-fx-font-family: Arial;" + "-fx-font-size: 14px;" + "-fx-text-fill: #d9c3b3;");
        VBox titleBox = new VBox(4);
        titleBox.getChildren().addAll(titleRow, pageSub);

        Button exportButton = new Button("Export CSV");
        exportButton.setStyle("-fx-font-family: Arial;" + "-fx-background-color: transparent;" + "-fx-text-fill: white;" + "-fx-font-size: 13px;");

        Button addButton = new Button("+ Add New Product");
        addButton.setStyle("-fx-font-family: Arial;" + "-fx-background-color: #f7d9c4;" + "-fx-text-fill: #3b2a21;" + "-fx-font-size: 15px;" + "-fx-background-radius: 25px;" + "-fx-padding: 10 28 10 28;");

        Region titleSpacer = new Region();
        HBox.setHgrow(titleSpacer, Priority.ALWAYS);
        HBox titleBar = new HBox(15);
        titleBar.setAlignment(Pos.CENTER);
        titleBar.getChildren().addAll(titleBox, titleSpacer, exportButton, addButton);

        HBox statsRow = new HBox(15);
        statsRow.getChildren().addAll(
            makeStatCard("TOTAL ITEMS", "0", "", "#3b2a21", "white"),
            makeStatCard("LIVE ON POS", "0", " 0", "#1f3b2a", "white"),
            makeStatCard("SOLD OUT", "0", "", "#9b0000", "#ff9d9d"),
            makeStatCard("LOW STOCK", "0", "0", "#6b4a2b", "white")
        );

        Button allTab = makeTab("All Items (0)", true);
        Button coffeeTab = makeTab("Coffee (0)", false);
        Button nonCoffeeTab = makeTab("Non-Coffee (0)", false);
        Button pastriesTab = makeTab("Pastries (0)", false);
        Button mealsTab = makeTab("Meals (0)", false);

        TextField searchField = new TextField();
        searchField.setPromptText("Search coffee, pastries, SKU...");
        searchField.setMinWidth(280);
        searchField.setStyle("-fx-background-color: #3b2a21;" + "-fx-text-fill: white;" + "-fx-prompt-text-fill: #d9c3b3;" + "-fx-background-radius: 20px;" + "-fx-padding: 8 15 8 15;");

        Region filterSpacer = new Region();
        HBox.setHgrow(filterSpacer, Priority.ALWAYS);
        HBox filterBar = new HBox(10);
        filterBar.setAlignment(Pos.CENTER_LEFT);
        filterBar.setPadding(new Insets(12, 15, 12, 15));
        filterBar.setStyle("-fx-background-color: #2c1f18;" + "-fx-background-radius: 25px;");
        filterBar.getChildren().addAll(allTab, coffeeTab, nonCoffeeTab, pastriesTab, mealsTab, filterSpacer, searchField);

        VBox content = new VBox(25);
        content.setPadding(new Insets(25));
        content.setStyle("-fx-background-color: #1c130d;");
        content.getChildren().addAll(titleBar, statsRow, filterBar);

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background: #1c130d;" + "-fx-background-color: #1c130d;");
        VBox.setVgrow(scroll, Priority.ALWAYS);

        root = new VBox();
        root.setStyle("-fx-background-color: #1c130d;");
        root.getChildren().add(scroll);
    }

    private HBox makeStatCard(String title, String number, String small, String iconColor, String numberColor){
        Label t = new Label(title);
        t.setStyle("-fx-font-family: Arial;" + "-fx-font-size: 12px;" + "-fx-text-fill: #f7d9c4;");
        Label n = new Label(number);
        n.setStyle("-fx-font-family: Arial;" + "-fx-font-weight: bold;" + "-fx-font-size: 40px;" + "-fx-text-fill: " + numberColor + ";");
        Label s = new Label(small);
        s.setStyle("-fx-font-family: Arial;" + "-fx-font-size: 11px;" + "-fx-text-fill: #f7d9c4;");
        HBox numberRow = new HBox(4);
        numberRow.setAlignment(Pos.BOTTOM_LEFT);
        numberRow.getChildren().addAll(n, s);

        VBox textBox = new VBox(4);
        textBox.getChildren().addAll(t, numberRow);

        Rectangle icon = new Rectangle(55, 55);
        icon.setArcWidth(55);
        icon.setArcHeight(55);
        icon.setFill(Color.web(iconColor));

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox card = new HBox(10);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setPadding(new Insets(22));
        card.setStyle("-fx-background-color: #2c1f18;" + "-fx-background-radius: 25px;");
        card.getChildren().addAll(textBox, spacer, icon);
        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }

    private Button makeTab(String text, boolean selected){
        Button b = new Button(text);
        String bg = selected ? "#3b2a21" : "#34251d";
        String fg = selected ? "#a08f82" : "white";
        b.setStyle("-fx-font-family: Arial;" + "-fx-font-size: 13px;" + "-fx-background-radius: 20px;" + "-fx-background-color: " + bg + ";" + "-fx-text-fill: " + fg + ";" + "-fx-padding: 6 18 6 18;");
        return b;
    }
}