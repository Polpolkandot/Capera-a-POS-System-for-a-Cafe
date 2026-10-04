    package Login;
    import Main.POSCAFE;
    import javafx.geometry.Insets;
    import javafx.geometry.Pos;
    import javafx.scene.control.Button;
    import javafx.scene.control.Label;
    import javafx.scene.control.PasswordField;
    import javafx.scene.control.TextField;
    import javafx.scene.layout.StackPane;
    import javafx.scene.layout.VBox;
    import javafx.scene.paint.Color;
    import javafx.scene.shape.Rectangle;
    import javafx.scene.image.Image;
    import javafx.scene.image.ImageView;

    public class LogInScreen extends Main.POSCAFE.Screen{

        public LogInScreen(POSCAFE app){
            super(app);

            Label title = new Label("Welcome to ");
            title.setStyle("-fx-font-family: Arial;" + "-fx-font-weight: 600;" + "-fx-font-size: 30px;" + "-fx-text-fill: YELLOW;");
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
            backgroundLayout.setFill(Color.web("#695c41", 0.75));

            StackPane layoutContainer = new StackPane();
            layoutContainer.getChildren().addAll(backgroundLayout, layoutBox);
            
            Image image = new Image("/bg.jpg");
            VBox page = (VBox) root;
            page.setSpacing(15);
            page.setAlignment(Pos.CENTER);
            page.getChildren().addAll(titleHeader, layoutContainer);
            page.setBackground(javafx.scene.layout.Background.fill(new javafx.scene.paint.ImagePattern(image)));
        }
    }