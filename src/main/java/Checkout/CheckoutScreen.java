package Checkout;
import Main.POSCAFE;
import javafx.scene.layout.VBox;

public class CheckoutScreen{
    private VBox root;
    private POSCAFE app;

    public CheckoutScreen(POSCAFE app){
        this.app = app;
        root = new VBox();
        
    }
    
    public VBox getView(){
        return root;
    }
}