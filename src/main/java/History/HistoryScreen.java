package History;
import Main.POSCAFE;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;

public class HistoryScreen{
    private VBox root;

    public HistoryScreen(POSCAFE app){

        Label logTag = new Label("● STORE REGISTER LOG");
        logTag.setStyle("-fx-font-family: Arial;" + "-fx-font-weight: bold;" + "-fx-font-size: 11px;" + "-fx-text-fill: #f7d9c4;");
        Label pageTitle = new Label("Order History");
        pageTitle.setStyle("-fx-font-family: Arial;" + "-fx-font-weight: bold;" + "-fx-font-size: 30px;" + "-fx-text-fill: white;");
        Label pageSub = new Label("Completed CaPera transactions & live sales reconciliation");
        pageSub.setStyle("-fx-font-family: Arial;" + "-fx-font-size: 13px;" + "-fx-text-fill: #d9c3b3;");
        VBox titleBox = new VBox(4);
        titleBox.getChildren().addAll(logTag, pageTitle, pageSub);

        TextField searchField = new TextField();
        searchField.setPromptText("Search order ID, guest, ref...");
        searchField.setMinWidth(260);
        searchField.setStyle("-fx-background-color: #3b2a21;" + "-fx-text-fill: white;" + "-fx-prompt-text-fill: #d9c3b3;" + "-fx-background-radius: 20px;" + "-fx-padding: 8 15 8 15;");

        Button dateButton = makeFilterButton("Today (Sep 18, 2026) ▾");
        Button methodButton = makeFilterButton("All Methods ▾");
        Button typeButton = makeFilterButton("All Types ▾");

        Button refreshButton = new Button("⟳");
        refreshButton.setMinSize(40, 40);
        refreshButton.setStyle("-fx-font-family: Arial;" + "-fx-font-size: 16px;" + "-fx-background-radius: 20px;" + "-fx-background-color: #3b2a21;" + "-fx-text-fill: white;");

        Region titleSpacer = new Region();
        HBox.setHgrow(titleSpacer, Priority.ALWAYS);
        HBox titleBar = new HBox(10);
        titleBar.setAlignment(Pos.CENTER_LEFT);
        titleBar.getChildren().addAll(titleBox, titleSpacer, searchField, dateButton, methodButton, typeButton, refreshButton);

        HBox fulfilledRow = new HBox(8);
        fulfilledRow.setAlignment(Pos.CENTER_LEFT);
        fulfilledRow.getChildren().addAll(makeProgressBar(0), makeNote("0% fulfilled"));

        HBox statsRow = new HBox(15);
        statsRow.getChildren().addAll(
            makeStatCard("TODAY'S GROSS SALES", "₱0.00", "", makeNote("▲ +0% vs yesterday"), "white"),
            makeStatCard("TOTAL ORDERS", "0 Orders", "", fulfilledRow, "white"),
            makeStatCard("AVG TICKET VALUE", "₱0.00", "", makeNote("Healthy premium basket ratio"), "white"),
            makeStatCard("VOIDED / CANCELLED", "0", " (₱0.00)", makeNote("0% error tolerance threshold"), "#ff9d9d")
        );

        Label selectedLabel = new Label("SELECTED ORDER DETAIL");
        selectedLabel.setStyle("-fx-font-family: Arial;" + "-fx-font-weight: bold;" + "-fx-font-size: 10px;" + "-fx-text-fill: #7a6355;");
        Label orderId = new Label("");
        orderId.setStyle("-fx-font-family: Arial;" + "-fx-font-weight: bold;" + "-fx-font-size: 30px;" + "-fx-text-fill: #3b2a21;");
        Label orderInfo = new Label("");
        orderInfo.setStyle("-fx-font-family: Arial;" + "-fx-font-size: 11px;" + "-fx-text-fill: #7a6355;");
        VBox orderBox = new VBox(2);
        orderBox.getChildren().addAll(selectedLabel, orderId, orderInfo);

        Label cashier = new Label("CASHIER:");
        cashier.setStyle("-fx-font-family: Arial;" + "-fx-font-size: 11px;" + "-fx-text-fill: #7a6355;");
        Label stamp = new Label("");
        stamp.setStyle("-fx-font-family: Arial;" + "-fx-font-size: 11px;" + "-fx-text-fill: #7a6355;");
        Region cashierSpacer = new Region();
        HBox.setHgrow(cashierSpacer, Priority.ALWAYS);
        HBox cashierRow = new HBox();
        cashierRow.getChildren().addAll(cashier, cashierSpacer, stamp);

        VBox totals = new VBox(4);
        totals.getChildren().addAll(
            makeTotalRow("Subtotal", "₱0.00", false),
            makeTotalRow("Tax (VAT 12% Inc.)", "₱0.00", false),
            makeTotalRow("Cash Tendered", "₱0.00", false),
            makeTotalRow("Change Returned", "₱0.00", false),
            makeTotalRow("Total Paid", "₱0.00", true)
        );

        Button printButton = new Button("Print Thermal Receipt");
        printButton.setMaxWidth(Double.MAX_VALUE);
        printButton.setStyle("-fx-font-family: Arial;" + "-fx-font-weight: bold;" + "-fx-font-size: 13px;" + "-fx-text-fill: white;" + "-fx-background-color: #3b2a21;" + "-fx-background-radius: 25px;" + "-fx-padding: 12 20 12 20;");

        Button emailButton = new Button("Email Receipt");
        emailButton.setMaxWidth(Double.MAX_VALUE);
        emailButton.setStyle("-fx-font-family: Arial;" + "-fx-font-size: 12px;" + "-fx-text-fill: #3b2a21;" + "-fx-background-color: #c9ada0;" + "-fx-background-radius: 20px;" + "-fx-padding: 8 20 8 20;");
        HBox.setHgrow(emailButton, Priority.ALWAYS);
        Button shareButton = new Button("⋯");
        shareButton.setStyle("-fx-font-family: Arial;" + "-fx-font-size: 12px;" + "-fx-text-fill: #3b2a21;" + "-fx-background-color: #c9ada0;" + "-fx-background-radius: 20px;" + "-fx-padding: 8 14 8 14;");
        HBox emailRow = new HBox(8);
        emailRow.getChildren().addAll(emailButton, shareButton);

        VBox detailCard = new VBox(12);
        detailCard.setPadding(new Insets(22));
        detailCard.setStyle("-fx-background-color: #e8cbb8;" + "-fx-background-radius: 30px;");
        detailCard.getChildren().addAll(orderBox, makeDivider(), cashierRow, makeDivider(), totals, makeDivider(), printButton, emailRow);

        Rectangle syncIcon = new Rectangle(45, 45);
        syncIcon.setArcWidth(45);
        syncIcon.setArcHeight(45);
        syncIcon.setFill(Color.web("#3b2a21"));
        Label syncTitle = new Label("Shift Settlement Sync");
        syncTitle.setStyle("-fx-font-family: Arial;" + "-fx-font-weight: bold;" + "-fx-font-size: 13px;" + "-fx-text-fill: white;");
        Label syncText = new Label("Cloud audit ledger synchronized at 04:45 PM. Zero discrepancies detected.");
        syncText.setWrapText(true);
        syncText.setMaxWidth(260);
        syncText.setStyle("-fx-font-family: Arial;" + "-fx-font-size: 11px;" + "-fx-text-fill: #d9c3b3;");
        VBox syncBox = new VBox(3);
        syncBox.getChildren().addAll(syncTitle, syncText);
        HBox syncCard = new HBox(15);
        syncCard.setAlignment(Pos.CENTER_LEFT);
        syncCard.setPadding(new Insets(18));
        syncCard.setStyle("-fx-background-color: #2c1f18;" + "-fx-background-radius: 30px;");
        syncCard.getChildren().addAll(syncIcon, syncBox);

        VBox rightColumn = new VBox(15);
        rightColumn.setMinWidth(380);
        rightColumn.setPrefWidth(380);
        rightColumn.setMaxWidth(380);
        rightColumn.getChildren().addAll(detailCard, syncCard);

        HBox bodyRow = new HBox(20);
        bodyRow.setAlignment(Pos.TOP_RIGHT);
        bodyRow.getChildren().add(rightColumn);

        VBox content = new VBox(25);
        content.setPadding(new Insets(25));
        content.setStyle("-fx-background-color: #1c130d;");
        content.getChildren().addAll(titleBar, statsRow, bodyRow);

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background: #1c130d;" + "-fx-background-color: #1c130d;");
        VBox.setVgrow(scroll, Priority.ALWAYS);

        root = new VBox();
        root.setStyle("-fx-background-color: #1c130d;");
        root.getChildren().add(scroll);
    }

    private Button makeFilterButton(String text){
        Button b = new Button(text);
        b.setStyle("-fx-font-family: Arial;" + "-fx-font-size: 12px;" + "-fx-background-radius: 20px;" + "-fx-background-color: #2c1f18;" + "-fx-text-fill: #f7d9c4;" + "-fx-padding: 9 16 9 16;");
        return b;
    }

    private VBox makeStatCard(String title, String number, String small, Node bottom, String numberColor){
        Label t = new Label(title);
        t.setStyle("-fx-font-family: Arial;" + "-fx-font-weight: bold;" + "-fx-font-size: 10px;" + "-fx-text-fill: #f7d9c4;");
        Label n = new Label(number);
        n.setStyle("-fx-font-family: Arial;" + "-fx-font-weight: bold;" + "-fx-font-size: 28px;" + "-fx-text-fill: " + numberColor + ";");
        Label s = new Label(small);
        s.setStyle("-fx-font-family: Arial;" + "-fx-font-size: 13px;" + "-fx-text-fill: #f7d9c4;");
        HBox numberRow = new HBox(4);
        numberRow.setAlignment(Pos.BOTTOM_LEFT);
        numberRow.getChildren().addAll(n, s);

        VBox card = new VBox(6);
        card.setPadding(new Insets(20));
        card.setStyle("-fx-background-color: #2c1f18;" + "-fx-background-radius: 25px;");
        card.getChildren().addAll(t, numberRow, bottom);
        HBox.setHgrow(card, Priority.ALWAYS);
        card.setMaxWidth(Double.MAX_VALUE);
        card.setPrefWidth(200);
        return card;
    }

    private Label makeNote(String text){
        Label l = new Label(text);
        l.setStyle("-fx-font-family: Arial;" + "-fx-font-size: 11px;" + "-fx-text-fill: #d9c3b3;");
        return l;
    }

    private StackPane makeProgressBar(double progress){
        Region track = new Region();
        track.setPrefSize(110, 5);
        track.setMaxSize(110, 5);
        track.setStyle("-fx-background-color: #5a4030;" + "-fx-background-radius: 5px;");
        Region fill = new Region();
        fill.setPrefSize(110 * progress, 5);
        fill.setMaxSize(110 * progress, 5);
        fill.setStyle("-fx-background-color: white;" + "-fx-background-radius: 5px;");
        StackPane bar = new StackPane(track, fill);
        bar.setAlignment(Pos.CENTER_LEFT);
        return bar;
    }

    private HBox makeTotalRow(String label, String value, boolean bold){
        String size = bold ? "17px" : "11px";
        String weight = bold ? "-fx-font-weight: bold;" : "";
        String style = "-fx-font-family: Arial;" + "-fx-font-size: " + size + ";" + "-fx-text-fill: #3b2a21;" + weight;
        Label l = new Label(label);
        l.setStyle(style);
        Label v = new Label(value);
        v.setStyle(style);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox row = new HBox();
        row.getChildren().addAll(l, spacer, v);
        return row;
    }

    private Region makeDivider(){
        Region line = new Region();
        line.setMinHeight(1);
        line.setPrefHeight(1);
        line.setMaxHeight(1);
        line.setStyle("-fx-background-color: #cfae9a;");
        return line;
    }

    public VBox getView(){
        return root;
    }
}