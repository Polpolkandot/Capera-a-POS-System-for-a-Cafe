package Login;
import Main.POSCAFE;
import javafx.scene.layout.VBox;

public class LoginScreen{
    private VBox root;
    private POSCAFE app;

    public LoginScreen(POSCAFE app){
        this.app = app;
        root = new VBox();
    }
    
    public VBox getView(){
        return root;
    }
}