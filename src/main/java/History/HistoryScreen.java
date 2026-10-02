package History;
import Main.POSCAFE;
import javafx.scene.layout.VBox;

public class HistoryScreen{
    private VBox root;
    private POSCAFE app;

    public HistoryScreen(POSCAFE app){
        this.app = app;
        root = new VBox();
    }
    
    public VBox getView(){
        return root;
    }
}