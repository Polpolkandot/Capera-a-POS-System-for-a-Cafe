package Checkout;

import Main.POSCAFE;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.*;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.geometry.Pos;
import javafx.scene.text.Text;
import javafx.scene.paint.Color;
import javafx.scene.shape.StrokeType;
import javafx.scene.control.Separator;
import javafx.scene.Node;

public class CheckoutScreen {
    private BorderPane root;
    private POSCAFE app;
    private VBox sidePanel;
    private static final double panelw = 500;

    public CheckoutScreen(POSCAFE app){
        this.app = app;
        root = new BorderPane();
        Text title = new Text("CURRENT ORDER:");
        title.setFont(Font.font("Times New Roman", FontWeight.BOLD, 30));
        title.setFill(Color.WHITE);
        title.setStroke(Color.BLACK);
        title.setStrokeWidth(1);
        title.setStrokeType(StrokeType.OUTSIDE);
        
        VBox orderItems = new VBox(8);
        ScrollPane orderScroll = new ScrollPane(orderItems);
        orderScroll.setFitToWidth(true);
        orderScroll.setStyle("-fx-background-color: transparent;");
        VBox.setVgrow(orderScroll, Priority.ALWAYS);

        Separator Divider = new Separator();

        Text total = new Text("Total: ₱0.00");
        total.setFont(Font.font("Times New Roman", FontWeight.BOLD, 25));
        total.setFill(Color.WHITE);
        total.setStroke(Color.BLACK);
        total.setStrokeWidth(1);
        total.setStrokeType(StrokeType.OUTSIDE);

        Button Checkout = new Button("CHECKOUT");
        Checkout.setMaxWidth(Double.MAX_VALUE);
        
        VBox Bottom = new VBox(8, total, Checkout);
        Bottom.setAlignment(Pos.BOTTOM_CENTER);

        sidePanel = new VBox(10, title, orderScroll, Divider, Bottom);
        sidePanel.setStyle("-fx-background-color: #b98d62; -fx-padding: 20;");
        sidePanel.prefWidthProperty().bind(root.widthProperty().multiply(0.3));
        sidePanel.setMinWidth(300);
        sidePanel.setMaxWidth(500);
        sidePanel.setAlignment(Pos.TOP_CENTER);
        

        root.setRight(sidePanel);
        
    }
    
    public void SetContent(Node Content){
        root.setCenter(Content);
    }

    public BorderPane getView(){
        return root;
    }
}
    

    

    


