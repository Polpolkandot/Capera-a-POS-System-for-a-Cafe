package Login;
import Main.POSCAFE;
import javafx.scene.layout.VBox;

public class LogInScreen{
    private VBox root;
    private POSCAFE app;

    public LogInScreen(POSCAFE app){
        this.app = app;
        root = new VBox();
    }
    
    public VBox getView(){
        return root;
    }
}