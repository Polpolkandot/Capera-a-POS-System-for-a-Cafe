package Login;
import Main.POSCAFE;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;

public class LogInScreen{
    private VBox root;
    private VBox root2;
    private POSCAFE app;

    public LogInScreen(POSCAFE app){
        this.app = app;

        Label title = new Label("Welcome to CaPera!");
        title.setStyle("-fx-font-family: Arial;" + "-fx-font-weight: 600;" + "-fx-font-size: 30px;");

        Label username = new Label("Username");
        username.setStyle("-fx-font-family: Arial;" + "-fx-font-size: 12px");
        TextField inputUser = new TextField();
        inputUser.setAlignment(Pos.CENTER_LEFT);
        inputUser.setMinWidth(160);
        inputUser.setMaxWidth(160);
        inputUser.setPromptText("Enter username (e.g. admin123)");
        inputUser.setStyle("-fx-background-radius: 20px;" + "-fx-border-radius: 20px;");

        VBox userBox = new VBox(5);
        userBox.setAlignment(Pos.CENTER_LEFT);
        userBox.setMaxWidth(160);
        userBox.getChildren().addAll(username, inputUser);

        Label password = new Label("Password");
        password.setStyle("-fx-font-family: Arial;" + "-fx-font-size: 12px");
        TextField inputPass = new TextField();
        inputPass.setAlignment(Pos.CENTER_LEFT);
        inputPass.setMinWidth(160);
        inputPass.setMaxWidth(160);
        inputPass.setPromptText("Enter password");
        inputPass.setStyle("-fx-background-radius: 20px;" + "-fx-border-radius: 20px;");

        VBox passBox = new VBox(5);
        passBox.setAlignment(Pos.CENTER_LEFT);
        passBox.setMaxWidth(160);
        passBox.getChildren().addAll(password, inputPass);

        Button loginButton = new Button("Login");
        loginButton.setStyle("-fx-font-family: Arial;" + "-fx-background-color: #84570a;" + "-fx-font-size: 15px;");
        loginButton.setOnAction(e -> {
            app.showMenuScreen();
        });

        VBox layoutBox = new VBox(20);
        layoutBox.setAlignment(Pos.CENTER);
        layoutBox.setPadding(new Insets(35, 40, 35, 40));
        layoutBox.getChildren().addAll(userBox, passBox, loginButton);

        Rectangle backgroundLayout = new Rectangle();
        backgroundLayout.setWidth(300);
        backgroundLayout.setHeight(300);
        backgroundLayout.setArcWidth(40);
        backgroundLayout.setArcHeight(40);
        backgroundLayout.setFill(Color.web("#ffae00"));

        StackPane layoutContainer = new StackPane();
        layoutContainer.getChildren().addAll(backgroundLayout, layoutBox);
        
        root = new VBox(20);
        root.setAlignment(Pos.CENTER);
        root.getChildren().addAll(title, layoutContainer);

    }
    
    public VBox getView(){
        return root;
    }
}