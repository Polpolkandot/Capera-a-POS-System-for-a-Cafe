package Main;
import Checkout.CheckoutScreen;
import History.HistoryScreen;
import Inventory.InventoryScreen;
import Login.LogInScreen;
import Menu.MenuScreen;
import More.MoreScreen;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class POSCAFE extends Application {
    private Stage stage;
    private Scene scene;

    @Override
    public void start(Stage stage) {
        this.stage = stage;
        stage.setTitle("CaPera v1.0 beta");
        LogInScreen login = new LogInScreen(this);
        scene = new Scene(login.getView(), 1280, 720);
        stage.setScene(scene);
        stage.show();
    }
    public static void main(String[] args) {
        launch();
        
    }

    public void showLogIn(){
        LogInScreen login = new LogInScreen(this);
        scene.setRoot(login.getView());
    }
    
    public void showMenuScreen(){
        MenuScreen menu = new MenuScreen(this);
        scene.setRoot(menu.getView());
    }

    public void showCheckoutScreen(){
        CheckoutScreen checkout = new CheckoutScreen(this);
        scene.setRoot(checkout.getView());
    }

    public void showInventoryScreen(){
        InventoryScreen inventory = new InventoryScreen(this);
        scene.setRoot(inventory.getView());
    }

    public void showHistoryScreen(){
        HistoryScreen history = new HistoryScreen(this);
        scene.setRoot(history.getView());
    }

    public void showMoreScreen(){
        MoreScreen more = new MoreScreen(this);
        scene.setRoot(more.getView());
    }
}