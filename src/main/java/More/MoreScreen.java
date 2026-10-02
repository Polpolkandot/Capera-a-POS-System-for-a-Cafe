package More;
import Main.POSCAFE;
import javafx.scene.layout.VBox;

public class MoreScreen{
    private VBox root;
    private POSCAFE app;

    public MoreScreen(POSCAFE app){
        this.app = app;
        root = new VBox();
    }
    
    public VBox getView(){
        return root;
    }
}