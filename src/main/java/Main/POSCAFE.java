package Main;
import Checkout.CheckoutScreen;
import History.HistoryScreen;
import Inventory.InventoryScreen;
import Login.LogInScreen;
import Menu.MenuScreen;
import More.MoreScreen;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import javafx.stage.Stage;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;

public class POSCAFE extends Application {
    private Stage stage;
    private Scene scene;
    private BorderPane shell;
    private HBox topBar;
    private HBox navBar;
    private Button posBtn, inventoryBtn, historyBtn, moreBtn;

    private String NAV_STYLE = "-fx-background-radius: 20; -fx-background-color: #2b2b2b; -fx-text-fill: white; -fx-font-size: 16px;"; // default colors ng buttons
    private String NAV_ACTIVE_STYLE = "-fx-background-radius: 20; -fx-background-color: #f5e6d3; -fx-text-fill: black; -fx-font-size: 16px;"; // kulay sa current button

    public static class Screen{
        protected Pane root;
        protected POSCAFE app;

        public Screen(POSCAFE app){
            this(app, new VBox());
        }

        public Screen(POSCAFE app, Pane root){
            this.app = app;
            this.root = root;
        }

        public Pane getView(){
            return root;
        }
    }

    @Override
    public void start(Stage stage) {
        this.stage = stage;
        stage.setTitle("CaPera v1.0 beta");
        topBar();
        navBar();
        shell = new BorderPane();
        scene = new Scene(shell, 1280, 720);
        stage.setScene(scene);
        showLogIn();
        stage.show();
    }
    public static void main(String[] args) {
        launch();
        
    }

    private void showScreen(Node view, Button active){
        shell.setCenter(view);
        if (active == null){
            shell.setBottom(null);
            shell.setTop(null);
            return;
        }
        shell.setBottom(navBar);
        shell.setTop(topBar);
        for (Button b : new Button[]{posBtn, inventoryBtn, historyBtn, moreBtn}){
            b.setStyle(b == active ? NAV_ACTIVE_STYLE : NAV_STYLE);
        }
    }

    public void showLogIn(){
        LogInScreen login = new LogInScreen(this);
        showScreen(login.getView(), null);
    }
    
    public void showMenuScreen(){
        MenuScreen menu = new MenuScreen(this);
        CheckoutScreen checkout = new CheckoutScreen(this);

        checkout.SetContent(menu.getView());

        showScreen(checkout.getView(), posBtn);
    }

    public void showInventoryScreen(){
        InventoryScreen inventory = new InventoryScreen(this);
        showScreen(inventory.getView(), inventoryBtn);
    }

    public void showHistoryScreen(){
        HistoryScreen history = new HistoryScreen(this);
        showScreen(history.getView(), historyBtn);
    }

    public void showMoreScreen(){
        MoreScreen more = new MoreScreen(this);
        showScreen(more.getView(), moreBtn);
    }
        private void topBar(){
        Label name = new Label("CaPera");
        name.setStyle("-fx-text-fill: #fff3e6; -fx-font-size: 16px; -fx-font-weight: bold;");

        Label tagline = new Label("Cafe Point-of-Sale System");
        tagline.setStyle("-fx-text-fill: #a8978a; -fx-font-size: 11px;");

        Image logo = new Image(getClass().getResourceAsStream("/logo.png"));
        ImageView logoView = new ImageView(logo);
        logoView.setFitWidth(140);
        logoView.setFitHeight(60); 
        Rectangle logoCorner = new Rectangle(140, 60);
        logoCorner.setArcHeight(20);
        logoCorner.setArcWidth(30);
        logoView.setClip(logoCorner);
        javafx.scene.layout.HBox LOGO = new javafx.scene.layout.HBox(5);
        LOGO.setAlignment(Pos.CENTER);
        LOGO.getChildren().addAll(logoView, name, tagline);

        Label terminal = new Label("TERMINAL: POS-TERM-01 \u2022 REGISTER 01 ONLINE \u2022 10:42 AM");
        terminal.setStyle("-fx-background-color: #2a1c14; -fx-background-radius: 20; -fx-padding: 6 16 6 16; -fx-text-fill: #d9c7b5; -fx-font-size: 11px;");

        Label account = new Label("Admin Account");
        account.setStyle("-fx-text-fill: #fff3e6; -fx-font-weight: bold;");

        Label counter = new Label("Counter 01");
        counter.setStyle("-fx-text-fill: #a8978a; -fx-font-size: 11px;");

        Label roleBadge = new Label("Admin");
        roleBadge.setStyle("-fx-background-color: #f5e6d3; -fx-background-radius: 20; -fx-padding: 4 12 4 12; -fx-text-fill: #3b2a1e; -fx-font-size: 11px;");

        Button logout = new Button("Log out");
        logout.setStyle("-fx-background-color: transparent; -fx-border-color: #f5e6d3; -fx-border-radius: 16; -fx-background-radius: 16; -fx-text-fill: #f5e6d3; -fx-padding: 6 16 6 16;");
        logout.setOnAction(e -> showLogIn());

        Region leftSpace = new Region();
        Region rightSpace = new Region();
        HBox.setHgrow(leftSpace, Priority.ALWAYS);
        HBox.setHgrow(rightSpace, Priority.ALWAYS);

        VBox brand = new VBox(1, LOGO);
        VBox accountBox = new VBox(1, account, counter);
        accountBox.setAlignment(Pos.CENTER_RIGHT);
        topBar = new HBox(12, brand, leftSpace, terminal, rightSpace, accountBox, roleBadge, logout);
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.setPadding(new Insets(12, 20, 12, 20));
        topBar.setStyle("-fx-background-color:  #24170f;");
    }

    private void navBar(){
        posBtn = createNavButton("POS", () -> showMenuScreen());
        inventoryBtn = createNavButton("Inventory", () -> showInventoryScreen());
        historyBtn = createNavButton("History", () -> showHistoryScreen());
        moreBtn = createNavButton("More", () -> showMoreScreen());

        navBar = new HBox(10, posBtn, inventoryBtn, historyBtn, moreBtn);
        navBar.setAlignment(Pos.CENTER);
        navBar.setStyle("-fx-padding: 10; -fx-background-color: #1c130d;");
    }

    private Button createNavButton(String text, Runnable action){
        Button btn = new Button(text);
        btn.setMaxWidth(100);
        btn.setPrefHeight(45);
        btn.setStyle(NAV_STYLE);
        btn.setOnAction(e -> action.run());
        HBox.setHgrow(btn, Priority.ALWAYS);
        return btn;
    }
}
