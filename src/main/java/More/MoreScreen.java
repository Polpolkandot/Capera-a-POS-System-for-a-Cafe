package More;
import Main.POSCAFE;
import javafx.scene.layout.VBox;
import javafx.scene.layout.HBox;
import javafx.scene.control.Label;
import javafx.scene.layout.Region;
import javafx.scene.layout.Priority;
import javafx.geometry.Insets;
import javafx.geometry.Pos;

public class MoreScreen extends Main.POSCAFE.Screen{

    public MoreScreen(POSCAFE app){
        super(app);
        root.setStyle("-fx-background-color: #1c130d;");
        root.setPadding(new Insets(20, 24, 20, 24));
        root.getChildren().add(header());
    }

    private HBox header(){
        Label title = new Label("More");
        title.setStyle("-fx-text-fill: #FFFFFF; -fx-font-weight: bold; -fx-font-size: 36px;");
        
        Label subtitle = new Label("System Information and CaPera settings");
        subtitle.setStyle("-fx-text-fill: #a8978a; -fx-font-weight: bold; -fx-font-size: 12px;");

        VBox left = new VBox(2, title, subtitle);

        Label uptime = new Label("Uptime: 67");
        uptime.setStyle("-fx-background-color: #3d2b1f; -fx-background-radius: 20; -fx-padding: 4 12 4 12; -fx-text-fill: #d9c7b5; -fx-font-size: 12px;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox header = new HBox(left, spacer, uptime);
        header.setAlignment(Pos.CENTER_LEFT);
        return header;
    }
}