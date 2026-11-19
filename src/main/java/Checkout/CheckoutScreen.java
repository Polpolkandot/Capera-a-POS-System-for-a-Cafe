package Checkout;

import History.HistoryScreen.Order;
import History.HistoryScreen.OrderLine;
import History.HistoryScreen.ReceiptPrinter;
import History.HistoryScreen.ShiftStore;
import History.HistoryScreen;
import Inventory.InventoryScreen.Option;
import Inventory.InventoryScreen.Product;
import Main.POSCAFE.Modal;
import Main.POSCAFE.Priced;
import Main.POSCAFE.UI;
import Main.POSCAFE;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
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
    private Label countBadge, total;
    private VBox totalRows;
    private CheckBox scPwdBox;
    private Button checkoutButton;
    private Button clearButton;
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

        total = new Label();
        total.getStyleClass().addAll("headline", "peach");

        scPwdBox = new CheckBox("SC / PWD discount (VAT-exempt, −20%)");
        scPwdBox.getStyleClass().add("small");
        scPwdBox.setFocusTraversable(false);
        scPwdBox.setOnAction(e -> refresh());

        checkoutButton = UI.button("payments", "Proceed to Checkout", "btn-primary", this::showPayment);
        checkoutButton.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(checkoutButton, Priority.ALWAYS);
        clearButton = UI.button("delete", "Clear", "btn-danger", this::clearOrder);
        clearButton.setAccessibleText("Clear all items from the current order");

        totalRows = new VBox(8);
        VBox totals = new VBox(8,
            scPwdBox,
            totalRows,
            UI.divider(),
            UI.row(8, UI.label("Total", "title"), UI.spacer(), total),
            UI.row(10, clearButton, checkoutButton));

        sidePanel = new VBox(14, new VBox(2, titleRow, orderNo), typeRow, UI.divider(), orderScroll, totals);
        sidePanel.getStyleClass().add("section");
        sidePanel.setPadding(new Insets(22));
        sidePanel.setPrefWidth(380);
        sidePanel.setMinWidth(340);
        BorderPane.setMargin(sidePanel, new Insets(20, 24, 12, 0));

        layout.setRight(sidePanel);
        refresh();
    }

    public static boolean openShift(POSCAFE app){
        VBox body = new VBox(18);
        Modal modal = new Modal(app, body, 440);
        TextField amount = new TextField(ShiftStore.DEFAULT_FLOAT.toPlainString());
        amount.setStyle("-fx-font-size: 20px; -fx-font-weight: 700;");
        Label error = UI.label("", "error-text");

        Button logout = UI.button("logout", "Log out", "btn-ghost", () -> modal.close(false));
        Button start = UI.button("check_circle", "Start Shift", "btn-primary", () -> {
            BigDecimal value = HistoryScreen.parseAmount(amount.getText());
            if (value == null || value.signum() < 0) {
                error.setText("⚠  Enter the cash in the drawer, e.g. 5000.");
                return;
            }
            app.getShifts().open(app.getCurrentUser().getUsername(), value);
            modal.close(true);
        });
        start.setDefaultButton(true);
        body.getChildren().addAll(
            Modal.header("schedule", "Start Shift", "Count the cash in the drawer before the first sale.", false),
            UI.field("Opening cash (₱)", amount), error, Modal.buttons(logout, start));
        javafx.application.Platform.runLater(amount::selectAll);
        return modal.showAndWait();
    }

    public void SetContent(Node content){
        menuContent = content;
        layout.setCenter(content);
    }

    public void addProduct(Product product){
        Map<String, List<Option>> groups = app.getOptions().groupsFor(product);
        if (groups.isEmpty()) {
            cart.add(product);
        } else {
            ItemChoice choice = itemDialog(product, groups, null);
            if (choice == null) return;
            cart.add(product, choice.options(), choice.note());
        }
        refresh();
    }

    private void editLine(CartLine line){
        Product product = line.getProduct();
        ItemChoice choice = itemDialog(product, app.getOptions().groupsFor(product), line);
        if (choice == null) return;
        String problem = cart.update(line, choice.options(), choice.note(), choice.quantity());
        if (problem != null) Modal.error(app, "Can't update item", problem);
        refresh();
    }

    record ItemChoice(List<Option> options, String note, int quantity) {}

    private ItemChoice itemDialog(Product product, Map<String, List<Option>> groups, CartLine editing){
        VBox body = new VBox(16);
        Modal modal = new Modal(app, body, 540);
        List<ToggleButton> toggles = new ArrayList<>();
        int[] quantity = {editing == null ? 1 : editing.getQuantity()};
        int available = product.getStock() - cart.quantityOf(product.getSku()) + (editing == null ? 0 : editing.getQuantity());

        Button closeX = UI.button("", "btn-icon", () -> modal.close(false));
        closeX.setGraphic(UI.icon("close", 16));
        closeX.setAccessibleText("Close");
        Label description = UI.label(product.getDescription().isBlank() ? product.getCategory().getLabel() : product.getDescription(), "muted");
        description.setWrapText(true);
        VBox titles = new VBox(4, UI.label(product.getName(), "headline"), description,
            UI.row(8, UI.label(Order.peso(product.getPrice()), "badge", "badge-peach"), UI.label(product.getSku(), "badge"),
                UI.label(product.getStock() + " in stock", "badge", product.isLowStock() ? "badge-amber" : "badge-sage")));
        HBox.setHgrow(titles, Priority.ALWAYS);
        HBox header = UI.row(12, titles, closeX);
        header.setAlignment(Pos.TOP_LEFT);
        body.getChildren().addAll(header, UI.divider());

        Button save = UI.button(editing == null ? "add" : "check_circle", "", "btn-primary", () -> modal.close(true));
        save.setDefaultButton(true);
        save.setMaxWidth(Double.MAX_VALUE);
        Runnable updatePrice = () -> {
            BigDecimal price = product.getPrice();
            for (ToggleButton t : toggles){
                if (t.isSelected()) price = price.add(((Option) t.getUserData()).getPrice());
            }
            BigDecimal total = price.multiply(BigDecimal.valueOf(quantity[0]));
            save.setText((editing == null ? "Add to Order" : "Save Changes") + "  \u2022  " + Order.peso(total));
        };

        for (Map.Entry<String, List<Option>> group : groups.entrySet()){
            boolean one = group.getValue().get(0).getKind() == Option.Kind.ONE;
            ToggleGroup toggleGroup = one ? new ToggleGroup() : null;
            FlowPane chips = new FlowPane(8, 8);
            for (Option option : group.getValue()){
                String price = option.getPrice().signum() > 0 ? "  +" + Order.peso(option.getPrice()) : "";
                ToggleButton chip = UI.chip(option.getName() + price);
                chip.setUserData(option);
                chip.setToggleGroup(toggleGroup);
                chip.setSelected(editing != null && editing.hasOption(option));
                chip.selectedProperty().addListener((obs, old, now) -> updatePrice.run());
                toggles.add(chip);
                chips.getChildren().add(chip);
            }
            if (one) {
                if (toggleGroup.getSelectedToggle() == null) ((ToggleButton) chips.getChildren().get(0)).setSelected(true);
                toggleGroup.selectedToggleProperty().addListener((obs, old, now) -> {
                    if (now == null && old != null) old.setSelected(true);
                });
            }
            String hint = one ? "Pick one" : "Optional \u2022 pick any";
            body.getChildren().add(new VBox(8, UI.row(8, UI.label(group.getKey(), "field-label"), UI.label(hint, "muted", "small")), chips));
        }

        TextField note = new TextField(editing == null ? "" : editing.getNote());
        note.setPromptText("e.g. less ice, no onions, for Maria");
        note.setTextFormatter(new javafx.scene.control.TextFormatter<String>(c -> c.getControlNewText().length() <= CartLine.NOTE_LIMIT ? c : null));
        body.getChildren().add(UI.field("Note (optional, printed on the receipt)", note));

        if (editing != null) {
            Label qty = UI.label(String.valueOf(quantity[0]), "title");
            qty.setMinWidth(36);
            qty.setAlignment(Pos.CENTER);
            Button minus = UI.button("", "btn-icon", () -> {});
            Button plus = UI.button("", "btn-icon", () -> {});
            minus.setGraphic(UI.icon("remove", 16));
            minus.setAccessibleText("One less");
            plus.setGraphic(UI.icon("add", 16));
            plus.setAccessibleText("One more");
            Runnable sync = () -> {
                qty.setText(String.valueOf(quantity[0]));
                minus.setDisable(quantity[0] <= 1);
                plus.setDisable(quantity[0] >= available);
                updatePrice.run();
            };
            minus.setOnAction(e -> { quantity[0]--; sync.run(); });
            plus.setOnAction(e -> { quantity[0]++; sync.run(); });
            sync.run();
            body.getChildren().add(UI.field("Quantity", UI.row(8, minus, qty, plus, UI.label("Up to " + available + " for this item", "muted", "small"))));
        }
        updatePrice.run();
        body.getChildren().add(save);
        javafx.application.Platform.runLater(save::requestFocus);

        if (!modal.showAndWait()) return null;
        List<Option> chosen = new ArrayList<>();
        for (ToggleButton t : toggles){
            if (t.isSelected()) chosen.add((Option) t.getUserData());
        }
        return new ItemChoice(chosen, note.getText(), quantity[0]);
    }

    static List<Node> totalLines(Order order){
        List<Node> rows = new ArrayList<>();
        rows.add(UI.pair("Subtotal", Order.peso(order.getSubtotal()), "oat"));
        if (order.isScPwd()) {
            rows.add(UI.pair("Less VAT (SC/PWD exempt)", "−" + Order.peso(order.getVatExemption()), "oat"));
            rows.add(UI.pair("Less SC/PWD 20%", "−" + Order.peso(order.getDiscount()), "amber"));
        } else {
            rows.add(UI.pair("VAT 12% (included)", Order.peso(order.getVat()), "muted", "small"));
        }
        return rows;
    }

    public void quickAdd(Product product){
        List<Option> defaults = new ArrayList<>();
        for (List<Option> group : app.getOptions().groupsFor(product).values()){
            if (group.get(0).getKind() == Option.Kind.ONE) defaults.add(group.get(0));
        }
        cart.add(product, defaults, "");
        refresh();
    }

    private void showPayment(){
        if (cart.isEmpty()) return;
        layout.setRight(null);
        layout.setCenter(new PaymentScreen(app, cart, orderType, scPwdBox.isSelected(), this::showOrderEntry).getView());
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

        Order preview = cart.preview(orderType, scPwdBox.isSelected(), BigDecimal.ZERO);
        totalRows.getChildren().setAll(totalLines(preview));
        total.setText(Order.peso(preview.getTotal()));
        checkoutButton.setDisable(cart.isEmpty());
        clearButton.setDisable(cart.isEmpty());
    }

    private void clearOrder(){
        if (cart.isEmpty()) return;
        int count = 0;
        for (CartLine line : cart.getLines()) count += line.getQuantity();
        if (!Modal.confirm(app, "delete", "Clear Order", "Remove everything from the current order",
            "All " + count + " item" + (count == 1 ? "" : "s") + " will be removed from this order. This cannot be undone.", "Clear Order", true)) return;
        cart.clear();
        refresh();
    }

    private VBox makeLineRow(CartLine line){
        Label name = UI.label(line.getProduct().getName(), "body-bold");
        Button edit = UI.button("", "btn-icon", () -> editLine(line));
        edit.setGraphic(UI.icon("edit", 16));
        edit.setAccessibleText("Edit " + line.getProduct().getName());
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
        Button plus = UI.button("", "btn-icon", () -> {
            cart.increase(line);
            refresh();
        });
        plus.setGraphic(UI.icon("add", 16));
        plus.setAccessibleText("One more");
        plus.setDisable(cart.quantityOf(line.getProduct().getSku()) >= line.getProduct().getStock());
        TextField qty = new TextField(String.valueOf(line.getQuantity()));
        qty.setTextFormatter(new javafx.scene.control.TextFormatter<String>(c -> c.getControlNewText().matches("\\d{0,4}") ? c : null));
        qty.setPrefWidth(60);
        qty.setMinWidth(60);
        qty.setAlignment(Pos.CENTER);
        qty.setAccessibleText("Quantity of " + line.getProduct().getName());
        boolean[] committed = {false};
        Runnable commit = () -> {
            String text = qty.getText().trim();
            // committed stops a second run when the error dialog or refresh takes focus away
            if (committed[0] || text.equals(String.valueOf(line.getQuantity()))) return;
            committed[0] = true;
            if (text.equals("0")) {
                cart.remove(line);
            } else if (!text.isEmpty()) {
                String problem = cart.update(line, line.getOptions(), line.getNote(), Integer.parseInt(text));
                if (problem != null) Modal.error(app, "Can't update item", problem);
            }
            refresh();
        };
        qty.setOnAction(e -> commit.run());
        qty.focusedProperty().addListener((obs, was, now) -> { if (!now) commit.run(); });

        VBox row = new VBox(8, UI.row(8, name, UI.spacer(), lineTotal, edit, remove));
        row.setOnMouseClicked(e -> { if (e.getClickCount() == 2) editLine(line); });
        if (!line.getOptionsLabel().isEmpty()) {
            Label options = UI.label(line.getOptionsLabel(), "muted", "small");
            options.setWrapText(true);
            row.getChildren().add(options);
        }
        row.getChildren().add(UI.row(8, minus, qty, plus, UI.spacer(), UI.label(Order.peso(line.getUnitPrice()) + " each", "muted", "small")));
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
        private final boolean scPwd;
        private final TextField cashInput;
        private final FlowPane quickCash;
        private final Label totalDue, changeDue, errorLabel;
        private final VBox summaryTotals;

        public PaymentScreen(POSCAFE app, Cart cart, Order.Type orderType, boolean scPwd, Runnable back){
            super(app, new VBox(20));
            this.cart = cart;
            this.orderType = orderType;
            this.scPwd = scPwd;

            Button backButton = UI.button("arrow_back", "Back to Order", "btn-ghost", back);
            HBox top = UI.row(12, backButton, UI.label("#" + app.getOrders().nextId(), "title"), UI.label(orderType.toString(), "badge", "badge-peach"));

            totalDue = UI.label("", "money-big", "peach");
            Label scPwdNote = UI.label(scPwd ? "SC / PWD discount applied (VAT-exempt, \u221220%)" : "No SC / PWD discount", "badge", scPwd ? "badge-amber" : "badge");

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
                UI.label("TOTAL DUE", "eyebrow"), totalDue, scPwdNote,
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
                    UI.label(line.getDisplayName(), "body-bold"), UI.spacer(),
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
            return cart.preview(orderType, scPwd, cash);
        }

        private void refresh(){
            Order order = preview(BigDecimal.ZERO);
            totalDue.setText(Order.peso(order.getTotal()));

            summaryTotals.getChildren().setAll(totalLines(order));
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
                order = app.getOrders().placeOrder(cart.toOrderLines(), app.getCurrentUser().getUsername(), cash, orderType, scPwd);
            } catch (IllegalArgumentException ex) {
                Modal.error(app, "Insufficient cash", ex.getMessage());
                return;
            }
            showPaymentComplete(order);
        }

        private void showPaymentComplete(Order order){
            VBox header = new VBox(8, UI.iconBadge("check_circle", 26, "modal-icon"), UI.label("Payment Complete", "headline"),
                UI.row(8, UI.label("Order #" + order.getId(), "badge"), UI.label(order.getType().toString(), "badge")));
            header.setAlignment(Pos.CENTER);
            ((HBox) header.getChildren().get(2)).setAlignment(Pos.CENTER);

            VBox totals = new VBox(8);
            totals.getChildren().addAll(totalLines(order));
            totals.getChildren().addAll(UI.divider(),
                UI.pair("Total Paid", Order.peso(order.getTotal()), "title"),
                UI.pair("Cash Tendered", Order.peso(order.getCashTendered()), "oat"));
            totals.getStyleClass().add("inset");
            totals.setPadding(new Insets(16));

            VBox change = new VBox(4, UI.label("CHANGE DUE", "eyebrow"), UI.label(Order.peso(order.getChange()), "money-big", "peach"));
            change.setAlignment(Pos.CENTER);
            change.getStyleClass().add("change-box");

            Label status = UI.label("", "muted", "small");
            status.setWrapText(true);
            Button print = UI.button("print", "Print Receipt", "btn-primary", () -> {});
            print.setOnAction(e -> {
                if (ReceiptPrinter.print(order, app)) status.setText("Receipt sent to the printer.");
            });
            Button newOrder = UI.button("add", "New Order", "btn-ghost", app::showMenuScreen);
            newOrder.setDefaultButton(true);

            VBox result = new VBox(16, header, totals, change, UI.spacer(), status, Modal.buttons(print, newOrder));

            HBox paperHolder = new HBox(ReceiptPrinter.buildReceipt(order, app.getSettings().getBusinessName()));
            paperHolder.setAlignment(Pos.TOP_CENTER);
            paperHolder.setPadding(new Insets(16));
            ScrollPane paper = new ScrollPane(paperHolder);
            paper.setFitToWidth(true);
            paper.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
            paper.getStyleClass().add("inset");
            VBox.setVgrow(paper, Priority.ALWAYS);
            VBox receipt = new VBox(16, UI.row(8, UI.label("Receipt Preview", "headline"), UI.spacer(), UI.label("#" + order.getId(), "badge")), paper);

            HBox body = new HBox(20);
            for (VBox panel : List.of(result, receipt)){
                panel.getStyleClass().add("section");
                panel.setPadding(new Insets(24));
                panel.setPrefWidth(460);
                panel.setMaxWidth(460);
                body.getChildren().add(panel);
            }
            body.setAlignment(Pos.TOP_CENTER);
            VBox.setVgrow(body, Priority.ALWAYS);
            root.getChildren().setAll(body);
            javafx.application.Platform.runLater(newOrder::requestFocus);
        }
    }

    public static class Cart {
        private final List<CartLine> lines = new ArrayList<>();

        public boolean add(Product product){
            return add(product, List.of());
        }

        public boolean add(Product product, List<Option> options){
            return add(product, options, "");
        }

        public boolean add(Product product, List<Option> options, String note){
            if (!product.isSellable() || quantityOf(product.getSku()) >= product.getStock()) return false;
            CartLine fresh = new CartLine(product, options, note);
            CartLine line = find(product, fresh.getOptionsLabel());
            if (line == null) {
                lines.add(fresh);
            } else {
                line.setQuantity(line.getQuantity() + 1);
            }
            return true;
        }

        public boolean increase(CartLine line){
            return add(line.getProduct(), line.getOptions(), line.getNote());
        }

        public String update(CartLine line, List<Option> options, String note, int quantity){
            if (!lines.contains(line)) return "That item is no longer in the order.";
            if (quantity < 1) return "Quantity must be at least 1.";
            Product product = line.getProduct();
            int others = quantityOf(product.getSku()) - line.getQuantity();
            if (others + quantity > product.getStock()) {
                return "Only " + Math.max(0, product.getStock() - others) + " more " + product.getName() + " in stock.";
            }
            CartLine updated = new CartLine(product, options, note);
            updated.setQuantity(quantity);
            CartLine twin = find(product, updated.getOptionsLabel());
            if (twin != null && twin != line) {
                twin.setQuantity(twin.getQuantity() + quantity);
                lines.remove(line);
            } else {
                lines.set(lines.indexOf(line), updated);
            }
            return null;
        }

        public int quantityOf(String sku){
            int count = 0;
            for (CartLine line : lines){
                if (line.getProduct().getSku().equals(sku)) count += line.getQuantity();
            }
            return count;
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

        private CartLine find(Product product, String optionsLabel){
            for (CartLine line : lines){
                if (line.getProduct().getSku().equals(product.getSku()) && line.getOptionsLabel().equals(optionsLabel)) return line;
            }
            return null;
        }
    }

    public static class CartLine implements Priced {
        public static final int NOTE_LIMIT = 60;

        private final Product product;
        private final List<Option> options;
        private final String note;
        private int quantity;

        public CartLine(Product product){
            this(product, List.of(), "");
        }

        public CartLine(Product product, List<Option> options){
            this(product, options, "");
        }

        public CartLine(Product product, List<Option> options, String note){
            this.product = product;
            this.options = List.copyOf(options);
            String clean = note == null ? "" : note.replaceAll("\\s+", " ").trim();
            this.note = clean.length() > NOTE_LIMIT ? clean.substring(0, NOTE_LIMIT) : clean;
            this.quantity = 1;
        }

        public String getNote(){
            return note;
        }

        public boolean hasOption(Option option){
            for (Option o : options){
                if (o.getGroup().equals(option.getGroup()) && o.getName().equals(option.getName())) return true;
            }
            return false;
        }

        public BigDecimal getUnitPrice(){
            return product.getPrice().add(Option.total(options));
        }

        @Override
        public BigDecimal getLineTotal(){
            return getUnitPrice().multiply(BigDecimal.valueOf(quantity));
        }

        public OrderLine toOrderLine(){
            return new OrderLine(product.getSku(), product.getName(), getUnitPrice(), quantity, getOptionsLabel());
        }

        public Product getProduct(){
            return product;
        }

        public List<Option> getOptions(){
            return options;
        }

        public String getOptionsLabel(){
            String label = Option.label(options);
            if (note.isEmpty()) return label;
            return label.isEmpty() ? "Note: " + note : label + ", Note: " + note;
        }

        public int getQuantity(){
            return quantity;
        }

        private void setQuantity(int quantity){
            this.quantity = quantity;
        }
    }
}
