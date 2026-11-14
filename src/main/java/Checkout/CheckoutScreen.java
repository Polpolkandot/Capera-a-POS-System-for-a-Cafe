package Checkout;

import History.HistoryScreen.Order;
import History.HistoryScreen.OrderLine;
import History.HistoryScreen.ReceiptPrinter;
import Inventory.InventoryScreen.Product;
import Main.POSCAFE.Modal;
import Main.POSCAFE.Priced;
import Main.POSCAFE.UI;
import Main.POSCAFE;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.RowConstraints;
import javafx.scene.layout.VBox;

public class CheckoutScreen extends Main.POSCAFE.Screen{
    @Override
    public String getTitle(){
        return "Point of Sale";
    }

    private BorderPane layout;
    private Node menuContent;
    private VBox sidePanel;
    private VBox orderItems;
    private ScrollPane orderScroll;
    private Label countBadge, subtotal, vat, total;
    private Button checkoutButton;
    private Cart cart = new Cart();
    private Order.Type orderType = Order.Type.TAKEOUT;

    public CheckoutScreen(POSCAFE app){
        super(app, new BorderPane());
        layout = (BorderPane) root;

        countBadge = UI.label("", "badge");
        HBox titleRow = UI.row(10, UI.label("Current Order", "headline"), UI.spacer(), countBadge);
        Label orderNo = UI.label("#" + app.getOrders().nextId(), "muted", "small");

        ToggleGroup typeGroup = new ToggleGroup();
        HBox typeRow = new HBox(8);
        for (Order.Type type : Order.Type.values()){
            ToggleButton t = UI.chip(type.toString());
            t.setGraphic(UI.icon(type == Order.Type.DINE_IN ? "restaurant" : "takeout_dining", 16));
            t.setToggleGroup(typeGroup);
            t.setSelected(type == orderType);
            t.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(t, Priority.ALWAYS);
            t.setOnAction(e -> orderType = type);
            typeRow.getChildren().add(t);
        }
        typeGroup.selectedToggleProperty().addListener((obs, old, now) -> {
            if (now == null && old != null) old.setSelected(true);
        });

        orderItems = new VBox(10);
        orderScroll = new ScrollPane(orderItems);
        orderScroll.setFitToWidth(true);
        VBox.setVgrow(orderScroll, Priority.ALWAYS);

        subtotal = new Label();
        vat = new Label();
        total = new Label();
        subtotal.getStyleClass().add("oat");
        vat.getStyleClass().addAll("muted", "small");
        total.getStyleClass().addAll("headline", "peach");

        checkoutButton = UI.button("payments", "Proceed to Checkout", "btn-primary", this::showPayment);
        checkoutButton.setMaxWidth(Double.MAX_VALUE);

        VBox totals = new VBox(8,
            UI.row(8, UI.label("Subtotal", "oat"), UI.spacer(), subtotal),
            UI.row(8, UI.label("VAT 12% (included)", "muted", "small"), UI.spacer(), vat),
            UI.divider(),
            UI.row(8, UI.label("Total", "title"), UI.spacer(), total),
            checkoutButton);

        sidePanel = new VBox(14, new VBox(2, titleRow, orderNo), typeRow, UI.divider(), orderScroll, totals);
        sidePanel.getStyleClass().add("section");
        sidePanel.setPadding(new Insets(22));
        sidePanel.setPrefWidth(380);
        sidePanel.setMinWidth(340);
        BorderPane.setMargin(sidePanel, new Insets(20, 24, 12, 0));

        layout.setRight(sidePanel);
        refresh();
    }

    public void SetContent(Node content){
        menuContent = content;
        layout.setCenter(content);
    }

    public void addProduct(Product product){
        cart.add(product);
        refresh();
    }

    private void showPayment(){
        if (cart.isEmpty()) return;
        layout.setRight(null);
        layout.setCenter(new PaymentScreen(app, cart, orderType, this::showOrderEntry).getView());
    }

    private void showOrderEntry(){
        layout.setCenter(menuContent);
        layout.setRight(sidePanel);
        refresh();
    }

    private void refresh(){
        orderItems.getChildren().clear();
        for (CartLine line : cart.getLines()){
            orderItems.getChildren().add(makeLineRow(line));
        }
        if (cart.isEmpty()) {

            VBox empty = new VBox(10, UI.iconBadge("receipt_long", 40, "empty-art"),
                UI.label("No items yet", "title"), UI.label("Tap a menu item to start an order.", "muted", "small"));
            empty.setAlignment(Pos.CENTER);
            empty.minHeightProperty().bind(orderScroll.heightProperty().subtract(4));
            orderItems.getChildren().add(empty);
        }
        int count = 0;
        for (CartLine line : cart.getLines()) count += line.getQuantity();
        countBadge.setText(count + " item" + (count == 1 ? "" : "s"));

        Order preview = cart.preview(orderType, false, BigDecimal.ZERO);
        subtotal.setText(Order.peso(preview.getSubtotal()));
        vat.setText(Order.peso(preview.getVat()));
        total.setText(Order.peso(preview.getTotal()));
        checkoutButton.setDisable(cart.isEmpty());
    }

    private VBox makeLineRow(CartLine line){
        Label name = UI.label(line.getProduct().getName(), "body-bold");
        Label lineTotal = UI.label(Order.peso(line.getLineTotal()), "body-bold");
        Button remove = UI.button("", "btn-icon", () -> {
            cart.remove(line);
            refresh();
        });
        remove.setGraphic(UI.icon("close", 16));
        remove.setAccessibleText("Remove " + line.getProduct().getName());

        Button minus = UI.button("", "btn-icon", () -> {
            cart.decrease(line);
            refresh();
        });
        minus.setGraphic(UI.icon("remove", 16));
        minus.setAccessibleText("One less");
        Button plus = UI.button("", "btn-icon", () -> addProduct(line.getProduct()));
        plus.setGraphic(UI.icon("add", 16));
        plus.setAccessibleText("One more");
        plus.setDisable(line.getQuantity() >= line.getProduct().getStock());
        Label qty = UI.label(String.valueOf(line.getQuantity()), "body-bold");
        qty.setMinWidth(24);
        qty.setAlignment(Pos.CENTER);

        VBox row = new VBox(8,
            UI.row(8, name, UI.spacer(), lineTotal, remove),
            UI.row(8, minus, qty, plus, UI.spacer(), UI.label(Order.peso(line.getProduct().getPrice()) + " each", "muted", "small")));
        row.getStyleClass().add("list-row");
        return row;
    }

    public static class PaymentScreen extends Main.POSCAFE.Screen{
        @Override
        public String getTitle(){
            return "Checkout";
        }

        private final Cart cart;
        private final Order.Type orderType;
        private final CheckBox scPwd;
        private final TextField cashInput;
        private final FlowPane quickCash;
        private final Label totalDue, changeDue, errorLabel;
        private final VBox summaryTotals;

        public PaymentScreen(POSCAFE app, Cart cart, Order.Type orderType, Runnable back){
            super(app, new VBox(20));
            this.cart = cart;
            this.orderType = orderType;

            Button backButton = UI.button("arrow_back", "Back to Order", "btn-ghost", back);
            HBox top = UI.row(12, backButton, UI.label("#" + app.getOrders().nextId(), "title"), UI.label(orderType.toString(), "badge", "badge-peach"));

            totalDue = UI.label("", "money-big", "peach");
            scPwd = new CheckBox("SC / PWD discount (VAT-exempt, \u221220%)");
            scPwd.getStyleClass().add("small");
            scPwd.setFocusTraversable(false);
            scPwd.setOnAction(e -> refresh());

            cashInput = new TextField();
            cashInput.setPromptText("0.00");
            cashInput.setStyle("-fx-font-size: 24px; -fx-font-weight: 700;");
            cashInput.textProperty().addListener((obs, old, now) -> refreshChange());

            quickCash = new FlowPane(8, 8);
            changeDue = UI.label("", "money-big");
            errorLabel = UI.label("", "error-text");

            VBox changeBox = new VBox(4, UI.label("CHANGE DUE", "eyebrow"), changeDue);
            changeBox.getStyleClass().add("change-box");
            changeBox.setAlignment(Pos.CENTER);
            changeBox.setMaxHeight(Double.MAX_VALUE);
            changeBox.setMinWidth(200);
            HBox.setHgrow(changeBox, Priority.ALWAYS);

            GridPane keypad = buildKeypad();
            HBox.setHgrow(keypad, Priority.ALWAYS);
            HBox entry = new HBox(16, keypad, changeBox);
            VBox.setVgrow(entry, Priority.ALWAYS);

            VBox tender = new VBox(14,
                UI.label("TOTAL DUE", "eyebrow"), totalDue, scPwd,
                UI.divider(),
                UI.field("Cash tendered (₱)", cashInput),
                quickCash, errorLabel, entry);
            tender.getStyleClass().add("section");
            tender.setPadding(new Insets(24));
            HBox.setHgrow(tender, Priority.ALWAYS);

            VBox lines = new VBox(10);
            for (OrderLine line : cart.toOrderLines()){
                lines.getChildren().add(UI.row(8,
                    UI.label(line.getQuantity() + "×", "muted"),
                    UI.label(line.getName(), "body-bold"), UI.spacer(),
                    UI.label(Order.peso(line.getLineTotal()), "body-bold")));
            }
            ScrollPane linesScroll = new ScrollPane(lines);
            linesScroll.setFitToWidth(true);
            VBox.setVgrow(linesScroll, Priority.ALWAYS);

            summaryTotals = new VBox(8);
            Button complete = UI.button("check_circle", "Complete Payment  [Enter]", "btn-primary", this::completePayment);
            complete.setMaxWidth(Double.MAX_VALUE);
            complete.setDefaultButton(true);

            VBox summary = new VBox(14,
                UI.row(8, UI.label("Order Summary", "headline"), UI.spacer(), UI.label(orderType.toString(), "badge")),
                UI.label("Cashier: " + app.getCurrentUser().getUsername(), "muted", "small"),
                UI.divider(), linesScroll, UI.divider(), summaryTotals, complete);
            summary.getStyleClass().add("section");
            summary.setPadding(new Insets(24));
            summary.setPrefWidth(400);
            summary.setMinWidth(360);

            HBox body = new HBox(20, tender, summary);
            VBox.setVgrow(body, Priority.ALWAYS);
            root.setPadding(new Insets(20, 24, 12, 24));
            root.getChildren().addAll(top, body);

            refresh();
            javafx.application.Platform.runLater(cashInput::requestFocus);
        }

        private GridPane buildKeypad(){
            GridPane keypad = new GridPane();
            keypad.setHgap(10);
            keypad.setVgap(10);
            for (int i = 0; i < 4; i++){
                ColumnConstraints col = new ColumnConstraints();
                col.setPercentWidth(25);
                keypad.getColumnConstraints().add(col);
                RowConstraints row = new RowConstraints();
                row.setPercentHeight(25);
                keypad.getRowConstraints().add(row);
            }
            String[][] digits = {{"7", "8", "9"}, {"4", "5", "6"}, {"1", "2", "3"}};
            for (int r = 0; r < 3; r++){
                for (int c = 0; c < 3; c++){
                    String d = digits[r][c];
                    keypad.add(key(d, "key", () -> type(d)), c, r);
                }
            }
            Button back = key("", "key-alt", () -> {
                String t = cashInput.getText();
                if (!t.isEmpty()) cashInput.setText(t.substring(0, t.length() - 1));
            });
            back.setGraphic(UI.icon("backspace", 22));
            back.setAccessibleText("Backspace");
            keypad.add(back, 3, 0);
            keypad.add(key("C", "key-alt", cashInput::clear), 3, 1);
            keypad.add(key("00", "key", () -> type("00")), 3, 2);
            keypad.add(key("0", "key", () -> type("0")), 0, 3, 2, 1);
            keypad.add(key(".", "key", () -> type(".")), 2, 3);
            keypad.add(key("Exact", "key-alt", () -> cashInput.setText(preview(BigDecimal.ZERO).getTotal().toPlainString())), 3, 3);
            keypad.setMinHeight(240);
            return keypad;
        }

        private Button key(String text, String style, Runnable action){
            Button b = UI.button(text, style, action);
            b.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
            b.setMinWidth(0);

            b.setFocusTraversable(false);
            return b;
        }

        private void type(String chars){
            String t = cashInput.getText();
            if (chars.equals(".") && t.contains(".")) return;
            int dot = t.indexOf('.');
            if (dot >= 0 && !chars.equals(".") && t.length() - dot - 1 + chars.length() > 2) return;
            cashInput.setText((t.isEmpty() && chars.equals(".") ? "0" : "") + t + chars);
            cashInput.positionCaret(cashInput.getLength());
        }

        private Order preview(BigDecimal cash){
            return cart.preview(orderType, scPwd.isSelected(), cash);
        }

        private void refresh(){
            Order order = preview(BigDecimal.ZERO);
            totalDue.setText(Order.peso(order.getTotal()));

            summaryTotals.getChildren().setAll(UI.pair("Subtotal", Order.peso(order.getSubtotal()), "oat"));
            if (order.isScPwd()) {
                summaryTotals.getChildren().addAll(
                    UI.pair("Less VAT (SC/PWD exempt)", "−" + Order.peso(order.getVatExemption()), "oat"),
                    UI.pair("Less SC/PWD 20%", "−" + Order.peso(order.getDiscount()), "amber"));
            } else {
                summaryTotals.getChildren().add(UI.pair("VAT 12% (included)", Order.peso(order.getVat()), "muted", "small"));
            }
            summaryTotals.getChildren().addAll(UI.divider(), UI.pair("Total Due", Order.peso(order.getTotal()), "headline", "peach"));

            BigDecimal total = order.getTotal();
            TreeSet<BigDecimal> amounts = new TreeSet<>();
            amounts.add(total);
            for (int step : new int[]{100, 500, 1000}){
                BigDecimal s = BigDecimal.valueOf(step);
                amounts.add(total.divide(s, 0, RoundingMode.CEILING).multiply(s).setScale(2));
            }
            quickCash.getChildren().clear();
            for (BigDecimal amount : amounts){
                String text = amount.compareTo(total) == 0 ? "Exact " + Order.peso(amount) : Order.peso(amount);
                quickCash.getChildren().add(UI.button(text, "chip", () -> cashInput.setText(amount.toPlainString())));
            }
            refreshChange();
        }

        private void refreshChange(){
            errorLabel.setText("");
            cashInput.getStyleClass().remove("invalid");
            BigDecimal cash = parseCash();
            if (cash == null) {
                changeDue.setText("—");
                return;
            }
            BigDecimal change = preview(cash).getChange();
            changeDue.setText(change.signum() < 0 ? "Short " + Order.peso(change.negate()) : Order.peso(change));
            changeDue.getStyleClass().remove("danger");
            if (change.signum() < 0) changeDue.getStyleClass().add("danger");
        }

        private BigDecimal parseCash(){
            String text = cashInput.getText().trim().replace(",", "").replace("₱", "");
            if (text.isEmpty()) return null;
            try {
                return new BigDecimal(text);
            } catch (NumberFormatException ex) {
                return null;
            }
        }

        private void completePayment(){
            BigDecimal cash = parseCash();
            if (cash == null) {
                cashInput.getStyleClass().add("invalid");
                Modal.error(app, "Invalid amount", "Please enter a valid amount, e.g. 500 or 250.50.");
                return;
            }
            Order order;
            try {
                order = app.getOrders().placeOrder(cart.toOrderLines(), app.getCurrentUser().getUsername(), cash, orderType, scPwd.isSelected());
            } catch (IllegalArgumentException ex) {
                Modal.error(app, "Insufficient cash", ex.getMessage());
                return;
            }
            if (showPaymentComplete(order)) ReceiptPrinter.preview(app, order);

            app.showMenuScreen();
        }

        private boolean showPaymentComplete(Order order){
            VBox body = new VBox(18);
            Modal modal = new Modal(app, body, 460);

            HBox badges = UI.row(8, UI.label("Order #" + order.getId(), "badge"), UI.label(order.getType().toString(), "badge"));
            badges.setAlignment(Pos.CENTER);
            VBox header = Modal.header("check_circle", "Payment Complete", null, false);
            header.getChildren().add(badges);

            VBox totals = new VBox(8, UI.pair("Subtotal", Order.peso(order.getSubtotal()), "oat"));
            if (order.isScPwd()) {
                totals.getChildren().addAll(
                    UI.pair("Less VAT (SC/PWD exempt)", "−" + Order.peso(order.getVatExemption()), "oat"),
                    UI.pair("Less SC/PWD 20%", "−" + Order.peso(order.getDiscount()), "amber"));
            } else {
                totals.getChildren().add(UI.pair("VAT 12% (included)", Order.peso(order.getVat()), "muted", "small"));
            }
            totals.getChildren().addAll(UI.divider(),
                UI.pair("Total Paid", Order.peso(order.getTotal()), "title"),
                UI.pair("Cash Tendered", Order.peso(order.getCashTendered()), "oat"));
            totals.getStyleClass().add("inset");
            totals.setPadding(new Insets(16));

            VBox change = new VBox(4, UI.label("CHANGE DUE", "eyebrow"), UI.label(Order.peso(order.getChange()), "money-big", "peach"));
            change.setAlignment(Pos.CENTER);
            change.getStyleClass().add("change-box");

            Button print = UI.button("print", "Print Receipt", "btn-primary", () -> modal.close(true));
            print.setDefaultButton(true);
            Button newOrder = UI.button("add", "New Order", "btn-ghost", () -> modal.close(false));
            body.getChildren().addAll(header, totals, change, Modal.buttons(print, newOrder));
            return modal.showAndWait();
        }
    }

    public static class Cart {
        private final List<CartLine> lines = new ArrayList<>();

        public boolean add(Product product){
            CartLine line = find(product);
            int current = line == null ? 0 : line.getQuantity();
            if (!product.isSellable() || current >= product.getStock()) return false;
            if (line == null) {
                lines.add(new CartLine(product));
            } else {
                line.setQuantity(current + 1);
            }
            return true;
        }

        public void decrease(CartLine line){
            if (line.getQuantity() <= 1) {
                lines.remove(line);
            } else {
                line.setQuantity(line.getQuantity() - 1);
            }
        }

        public void remove(CartLine line){
            lines.remove(line);
        }

        public void clear(){
            lines.clear();
        }

        public boolean isEmpty(){
            return lines.isEmpty();
        }

        public List<CartLine> getLines(){
            return new ArrayList<>(lines);
        }

        public BigDecimal getTotal(){
            return Priced.sum(lines);
        }

        public List<OrderLine> toOrderLines(){
            List<OrderLine> result = new ArrayList<>();
            for (CartLine line : lines){
                result.add(line.toOrderLine());
            }
            return result;
        }

        public Order preview(Order.Type type, boolean scPwd, BigDecimal cash){
            return new Order("", null, "", toOrderLines(), cash, Order.Status.COMPLETED, type, scPwd);
        }

        private CartLine find(Product product){
            for (CartLine line : lines){
                if (line.getProduct().getSku().equals(product.getSku())) return line;
            }
            return null;
        }
    }

    public static class CartLine implements Priced {
        private final Product product;
        private int quantity;

        public CartLine(Product product){
            this.product = product;
            this.quantity = 1;
        }

        @Override
        public BigDecimal getLineTotal(){
            return product.getPrice().multiply(BigDecimal.valueOf(quantity));
        }

        public OrderLine toOrderLine(){
            return new OrderLine(product.getSku(), product.getName(), product.getPrice(), quantity);
        }

        public Product getProduct(){
            return product;
        }

        public int getQuantity(){
            return quantity;
        }

        private void setQuantity(int quantity){
            this.quantity = quantity;
        }
    }
}
