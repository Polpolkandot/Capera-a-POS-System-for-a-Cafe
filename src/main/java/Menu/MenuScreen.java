package Menu;
import Main.POSCAFE;
import javafx.scene.layout.VBox;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;

public class MenuScreen{
    private BorderPane root;
    private POSCAFE app;
    private VBox Menu;
    private FlowPane grid;

    public MenuScreen(POSCAFE app){
        this.app = app;
        root = new BorderPane();
        root.setStyle("-fx-background-color: #1c130d;");

        ToggleGroup group = new ToggleGroup();

        ToggleButton CoffeeTab = new ToggleButton("COFFEE");
        ToggleButton TeaTab = new ToggleButton("TEA");
        ToggleButton PastriesTab = new ToggleButton("PASTRIES");

        CoffeeTab.setToggleGroup(group);
        TeaTab.setToggleGroup(group);
        PastriesTab.setToggleGroup(group);

        styleTab(CoffeeTab);
        styleTab(TeaTab);
        styleTab(PastriesTab);

        CoffeeTab.setOnAction(e -> showCoffee());
        TeaTab.setOnAction(e -> showTea());
        PastriesTab.setOnAction(e -> showPastries());


        group.selectedToggleProperty().addListener((obs, old, now) -> {
            if (now == null && old != null) old.setSelected(true);
        });

        HBox topBar = new HBox(10, CoffeeTab, TeaTab, PastriesTab);
        topBar.setPadding(new Insets(12));
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.setStyle("-fx-background-color: #7a4b1f;");

        grid = new FlowPane(15, 15);
        grid.setPadding(new Insets(15));

        ScrollPane scroll = new ScrollPane(grid);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background: transparent; -fx-background-color: transparent;");

        root.setTop(topBar);
        root.setCenter(scroll);

        CoffeeTab.setSelected(true);
        showCoffee();
    }

    private void showCoffee() {
        grid.getChildren().clear();
        addItem("Americano");
        addItem("Latte");
        addItem("Cappuccino");
        addItem("Espresso");
    }

    private void showTea() {
        grid.getChildren().clear();
        addItem("Green Tea");
        addItem("Milk Tea");
        addItem("Lemon Tea");
    }

    private void showPastries() {
        grid.getChildren().clear();
        addItem("Croissant");
        addItem("Muffin");
        addItem("Cookie");
    }

    private void addItem(String name) {
        Button b = new Button(name);
        b.setPrefSize(140, 110);
        grid.getChildren().add(b);
    }

    private void styleTab(ToggleButton tab) {
        tab.setPrefHeight(40);
        tab.setMinWidth(100);
        tab.setStyle(tabStyle(false));
        tab.selectedProperty().addListener((obs, was, isNow) -> tab.setStyle(tabStyle(isNow)));
    }

    private String tabStyle(boolean selected) {
        return selected
            ? "-fx-background-color: #a26b35; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 20;"
            : "-fx-background-color: #d9b48a; -fx-text-fill: black; -fx-background-radius: 20;";
    }
    
    public BorderPane getView(){
        return root;
    }
}
