package Inventory;
import Main.POSCAFE;
import javafx.scene.layout.VBox;

public class InventoryScreen{
    private VBox root;
    private POSCAFE app;

    public InventoryScreen(POSCAFE app){
        this.app = app;
        root = new VBox();
        root.setStyle( "-fx-background-color: #24170f");
    }
    
    public VBox getView(){
        return root;
    }
}