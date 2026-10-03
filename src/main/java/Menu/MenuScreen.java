package Menu;

import Main.POSCAFE;
import javafx.scene.layout.VBox;

public class MenuScreen {
    private VBox root;
    private POSCAFE app;

    public MenuScreen(POSCAFE app){
        this.app = app;
        root = new VBox();
        root.setStyle( "-fx-background-color: #1c130d;");
    }
    
    public VBox getView(){
        return root;
    }
}
