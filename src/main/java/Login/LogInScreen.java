package Login;
import Main.POSCAFE;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.shape.StrokeType;
import javafx.scene.text.Text;

    public class LogInScreen extends Main.POSCAFE.Screen{

        public LogInScreen(POSCAFE app){
            super(app);

        Text title = new Text("Welcome To ");
        title.setFont(Font.font("Times New Roman", FontWeight.BOLD, 30));
        title.setFill(Color.YELLOW);
        title.setStroke(Color.BLACK);
        title.setStrokeWidth(2);
        title.setStrokeType(StrokeType.OUTSIDE);
        Image logoImage = new Image("/logo.png");
        ImageView logoView = new ImageView(logoImage); 
        logoView.setFitWidth(160);
        logoView.setFitHeight(80);
        Rectangle imageCorner = new Rectangle(160, 80);
        imageCorner.setArcHeight(20);
        imageCorner.setArcWidth(30);
        logoView.setClip(imageCorner);
        javafx.scene.layout.VBox titleHeader = new javafx.scene.layout.VBox(5);
        titleHeader.setAlignment(Pos.CENTER);
        titleHeader.getChildren().addAll(title, logoView);

        Label username = new Label("Username");
        username.setStyle("-fx-font-family: Arial;" + "-fx-font-size: 12px; -fx-text-fill: yellow;");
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
        password.setStyle("-fx-font-family: Arial;" + "-fx-font-size: 12px; -fx-text-fill: yellow;");
        PasswordField inputPass = new PasswordField();
        inputPass.setAlignment(Pos.CENTER_LEFT);
        inputPass.setMinWidth(160);
        inputPass.setMaxWidth(160);
        inputPass.setPromptText("Enter password");
        inputPass.setStyle("-fx-background-radius: 20px;" + "-fx-border-radius: 20px; -fx-padding: 5px 30px 5px 10px;");

        TextField passVissible = new TextField();
        passVissible.setAlignment(Pos.CENTER_LEFT);
        passVissible.setMinWidth(160);
        passVissible.setMaxWidth(160);
        passVissible.setPromptText("Enter password");
        passVissible.setStyle("-fx-background-radius: 20px;" + "-fx-border-radius: 20px; -fx-padding: 5px 30px 5px 10px;");
        passVissible.setVisible(false);
        passVissible.setManaged(false);
        passVissible.textProperty().bindBidirectional(inputPass.textProperty());
        
        Image eyeClosed = new Image("/eyeClose.png");
        Image eyeOpen = new Image("/eyeOpen.png");
        ImageView eyeView = new ImageView(eyeClosed);
        eyeView.setFitWidth(16);
        eyeView.setFitHeight(16);
        eyeView.setPreserveRatio(true);
        Button toggleBtn = new Button();
        toggleBtn.setGraphic(eyeView);
        toggleBtn.setStyle("-fx-background-color: transparent; -fx-text-fill: #555555; -fx-font-size: 13px; -fx-cursor: hand;");
        toggleBtn.setOnAction(e -> {
            boolean show = inputPass.isVisible();
            inputPass.setVisible(!show);
            inputPass.setManaged(!show);
            passVissible.setVisible(show);
            passVissible.setManaged(show);

            if (show) {
                eyeView.setImage(eyeOpen);
                passVissible.requestFocus();
            }
            else {
                eyeView.setImage(eyeClosed);
                inputPass.requestFocus();
            }
        });
        StackPane passwordStack = new StackPane();
        passwordStack.setMaxWidth(160);
        passwordStack.getChildren().addAll(inputPass, passVissible, toggleBtn);
        StackPane.setAlignment(toggleBtn, Pos.CENTER_RIGHT);
        StackPane.setMargin(toggleBtn, new Insets(0, 8, 0, 0));

        VBox passBox = new VBox(5);
        passBox.setAlignment(Pos.CENTER_LEFT);
        passBox.setMaxWidth(160);
        passBox.getChildren().addAll(password, passwordStack);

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
        backgroundLayout.setFill(Color.web("#695c41", 0.75));

            StackPane layoutContainer = new StackPane();
            layoutContainer.getChildren().addAll(backgroundLayout, layoutBox);
            
            Image image = new Image("/loginBackground.jpg");
            VBox page = (VBox) root;
            page.setSpacing(15);
            page.setAlignment(Pos.CENTER);
            page.getChildren().addAll(titleHeader, layoutContainer);
            page.setBackground(javafx.scene.layout.Background.fill(new javafx.scene.paint.ImagePattern(image)));
        }
    }