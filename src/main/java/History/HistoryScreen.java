package History;

import Inventory.InventoryScreen.InventoryStore;
import Main.POSCAFE.CsvStore;
import Main.POSCAFE.DataFile;
import Main.POSCAFE.Priced;
import Main.POSCAFE.Modal;
import Main.POSCAFE.UI;
import Main.POSCAFE;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.print.PageLayout;
import javafx.print.PrinterJob;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.transform.Scale;

public class HistoryScreen extends Main.POSCAFE.Screen{
    @Override
    public String getTitle(){
        return admin ? "Order History" : "Sales";
    }

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("h:mm a");
    private OrderStore orders;
    private final LocalDate today;
    private final boolean admin;
    private Order selected;
    private boolean showAll;

    private TextField searchField;
    private VBox orderList;
    private VBox detail;

    public HistoryScreen(POSCAFE app){
        this(app, LocalDate.now());
    }

    public HistoryScreen(POSCAFE app, LocalDate day){
        super(app);
        orders = app.getOrders();
        admin = app.getCurrentUser().isAdmin();
        today = admin && day != null ? day : LocalDate.now();
        boolean isToday = today.equals(LocalDate.now());

        VBox titleBox = admin
            ? new VBox(4, UI.label("STORE REGISTER LOG", "eyebrow"), UI.label("Order History", "display"),
                UI.label("Any day's orders: reprint or void", "muted"))
            : new VBox(4, UI.label("YOUR REGISTER", "eyebrow"), UI.label("Sales", "display"),
                UI.label("Today's sales and the cash in the drawer", "muted"));

        searchField = new TextField();
        searchField.setPromptText("Search order ID or cashier...");
        searchField.setPrefWidth(240);
        searchField.setMinWidth(160);
        searchField.textProperty().addListener((obs, old, now) -> refreshList());

        javafx.scene.Node dateControl;
        if (admin) {
            javafx.scene.control.DatePicker picker = new javafx.scene.control.DatePicker(today);
            picker.setEditable(false);
            picker.setPrefWidth(170);
            picker.setDayCellFactory(p -> new javafx.scene.control.DateCell() {
                @Override
                public void updateItem(LocalDate date, boolean empty){
                    super.updateItem(date, empty);
                    setDisable(empty || date.isAfter(LocalDate.now()));
                }
            });
            picker.setOnAction(e -> app.showHistoryScreen(picker.getValue()));
            dateControl = picker;
        } else {
            dateControl = UI.label("Today \u2022 " + today.format(DateTimeFormatter.ofPattern("MMM d, yyyy")), "badge");
        }
        Button refreshButton = UI.button("refresh", "Refresh", "btn-ghost", () -> app.showHistoryScreen(today));
        HBox titleBar = UI.row(10, titleBox, UI.spacer(), searchField, dateControl, refreshButton);

        int totalOrders = orders.onDate(today, "").size();
        int completed = orders.completedCount(today);
        double fulfilled = totalOrders == 0 ? 0 : (double) completed / totalOrders;
        HBox statsRow = new HBox(16,
            makeStatCard("sell", isToday ? "SALES TODAY" : "SALES", Order.peso(orders.grossSales(today)), UI.label("Completed orders, after discounts", "muted", "small"), "peach"),
            makeStatCard("receipt_long", "ORDERS", completed + (completed == 1 ? " Order" : " Orders"), UI.row(8, makeProgressBar(fulfilled), UI.label(Math.round(fulfilled * 100) + "%", "muted", "small")), ""),
            makeStatCard("payments", "AVG TICKET", Order.peso(orders.averageTicket(today)), UI.label("Sales / completed orders", "muted", "small"), ""),
            makeStatCard("block", "VOIDED", orders.voidedCount(today) + "  (" + Order.peso(orders.voidedAmount(today)) + ")", UI.label("Voided orders are restocked", "muted", "small"), "danger"));

        orderList = new VBox(8);
        String dayBadge = totalOrders + (isToday ? " today" : " on " + today.format(DateTimeFormatter.ofPattern("MMM d")));
        Label countBadge = UI.label(dayBadge, "badge");
        HBox logHeader = UI.row(8, UI.label("Transactions Log", "headline"), UI.spacer(), countBadge);
        if (admin) {
            Button viewAll = UI.button("receipt_long", "View All", "btn-ghost", () -> {});
            viewAll.setOnAction(e -> {
                showAll = !showAll;
                viewAll.setText(showAll ? (isToday ? "Show Today" : "Show " + today.format(DateTimeFormatter.ofPattern("MMM d"))) : "View All");
                countBadge.setText(showAll ? orders.onDate(null, "").size() + " total" : dayBadge);
                refreshList();
            });
            logHeader.getChildren().add(viewAll);
        }
        VBox listPanel = new VBox(14, logHeader, orderList);
        listPanel.getStyleClass().add("section");
        listPanel.setPadding(new Insets(20));
        HBox.setHgrow(listPanel, Priority.ALWAYS);

        detail = new VBox(14);
        detail.getStyleClass().add("section");
        detail.setPadding(new Insets(22));

        VBox rightColumn = new VBox(16, detail, buildDrawerAudit());
        if (admin && !isToday) rightColumn.getChildren().remove(1);
        rightColumn.setMinWidth(340);
        rightColumn.setPrefWidth(380);
        rightColumn.setMaxWidth(380);

        HBox bodyRow = new HBox(20, listPanel, rightColumn);

        VBox content = new VBox(24, titleBar, statsRow, bodyRow);
        content.setPadding(new Insets(24));

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        root.getChildren().add(scroll);

        List<Order> todays = orders.onDate(today, "");
        showOrder(todays.isEmpty() ? null : todays.get(0));
    }

    private VBox buildDrawerAudit(){
        ShiftStore shifts = app.getShifts();
        Shift shift = shifts.current();
        VBox box = new VBox(10, UI.label("CASH DRAWER • CURRENT SHIFT", "eyebrow"));
        box.getStyleClass().add("section");
        box.setPadding(new Insets(20));

        if (shift == null) {
            box.getChildren().add(wrapped("No shift is open. A new shift starts when someone opens the POS.", "muted"));
            Shift last = shifts.latest();
            if (last != null) {
                box.getChildren().addAll(UI.divider(),
                    UI.label("Last shift: " + last.getId() + " • closed " + last.getClosedAt().format(Order.DISPLAY_TIME) + " by " + last.getClosedBy(), "muted", "small"),
                    varianceRow(last.getVariance()));
                Button reprint = UI.button("print", "Reprint Shift Report", "btn-ghost", () -> ReceiptPrinter.previewShift(app, last, shifts.orders(last)));
                reprint.setMaxWidth(Double.MAX_VALUE);
                box.getChildren().add(reprint);
            }
            return box;
        }

        List<Order> shiftOrders = shifts.orders(shift);
        box.getChildren().addAll(
            UI.label(shift.getId() + " • opened " + shift.getOpenedAt().format(TIME) + " by " + shift.getOpenedBy(), "muted", "small"),
            UI.pair("Opening float", Order.peso(shift.getOpeningFloat()), "oat"),
            UI.pair("Cash sales this shift", "+" + Order.peso(OrderStore.sales(shiftOrders)), "oat"),
            UI.pair("SC/PWD discounts given", Order.peso(OrderStore.discounts(shiftOrders)), "muted", "small"),
            UI.divider(),
            UI.pair("Expected in drawer", Order.peso(shifts.expectedCash(shift)), "title", "peach"),
            wrapped("Voided orders are not counted. Close the shift at the end of the day and count the cash.", "muted", "small"));
        if (admin) {
            box.getChildren().add(wrapped("Staff close the shift and count the drawer from their Sales screen.", "muted", "small"));
            return box;
        }
        Button close = UI.button("schedule", "Close Shift", "btn-primary", this::closeShift);
        close.setMaxWidth(Double.MAX_VALUE);
        box.getChildren().add(close);
        return box;
    }

    private static HBox varianceRow(BigDecimal variance){
        String text = variance.signum() == 0 ? "Balanced" : (variance.signum() > 0 ? "Over " : "Short ") + Order.peso(variance.abs());
        return UI.pair("Drawer count", text, "body-bold", variance.signum() == 0 ? "sage" : variance.signum() > 0 ? "amber" : "danger");
    }

    private void closeShift(){
        ShiftStore shifts = app.getShifts();
        Shift shift = shifts.current();
        if (shift == null) return;
        List<Order> shiftOrders = shifts.orders(shift);
        BigDecimal expected = shifts.expectedCash(shift);
        int voided = 0;
        for (Order o : shiftOrders){
            if (o.isVoided()) voided++;
        }

        VBox body = new VBox(18);
        Modal modal = new Modal(app, body, 480);

        VBox summary = new VBox(8,
            UI.pair("Orders", (shiftOrders.size() - voided) + " completed • " + voided + " voided", "oat"),
            UI.pair("Opening float", Order.peso(shift.getOpeningFloat()), "oat"),
            UI.pair("Cash sales", "+" + Order.peso(OrderStore.sales(shiftOrders)), "oat"),
            UI.divider(),
            UI.pair("Expected in drawer", Order.peso(expected), "title", "peach"));
        summary.getStyleClass().add("inset");
        summary.setPadding(new Insets(16));

        TextField counted = new TextField();
        counted.setPromptText("0.00");
        counted.setStyle("-fx-font-size: 20px; -fx-font-weight: 700;");
        VBox varianceHolder = new VBox();
        Label error = UI.label("", "error-text");
        Runnable update = () -> {
            BigDecimal value = parseAmount(counted.getText());
            varianceHolder.getChildren().setAll(value == null ? UI.pair("Drawer count", "—", "muted") : varianceRow(value.subtract(expected)));
        };
        counted.textProperty().addListener((obs, old, now) -> update.run());
        update.run();

        Button cancel = UI.button("Cancel", "btn-ghost", () -> modal.close(false));
        Button confirm = UI.button("check_circle", "Close Shift", "btn-primary", () -> {
            BigDecimal value = parseAmount(counted.getText());
            if (value == null || value.signum() < 0) {
                error.setText("⚠  Enter the cash you counted, e.g. 6250 or 6250.50.");
                return;
            }
            modal.close(true);
        });
        confirm.setDefaultButton(true);

        body.getChildren().addAll(
            Modal.header("schedule", "Close Shift", "Count every peso in the drawer, then enter the total.", false),
            summary, UI.field("Counted cash (₱)", counted), varianceHolder, error, Modal.buttons(cancel, confirm));
        javafx.application.Platform.runLater(counted::requestFocus);
        if (!modal.showAndWait()) return;

        Shift closed = shifts.close(app.getCurrentUser().getUsername(), parseAmount(counted.getText()));
        ReceiptPrinter.previewShift(app, closed, shifts.orders(closed));
        app.showHistoryScreen();
    }

    public static BigDecimal parseAmount(String text){
        String clean = text == null ? "" : text.trim().replace(",", "").replace("₱", "");
        if (clean.isEmpty()) return null;
        try {
            return new BigDecimal(clean);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private void refreshList(){
        orderList.getChildren().clear();
        // shortcut: View All renders every order at once; page it if the log grows into the thousands
        for (Order o : orders.onDate(showAll ? null : today, searchField.getText())){
            orderList.getChildren().add(makeOrderRow(o));
        }
        if (orderList.getChildren().isEmpty()) {
            boolean searching = !searchField.getText().isBlank();
            String when = showAll ? "yet" : today.equals(LocalDate.now()) ? "today" : "on this day";
            orderList.getChildren().add(UI.label(searching ? "No orders " + when + " match \"" + searchField.getText().trim() + "\"." : "No orders " + when + ".", "muted"));
            if (admin) orderList.getChildren().add(UI.button("bar_chart", "See sales trends in Reports", "btn-ghost", app::showReportsScreen));
        }
    }

    private Button makeOrderRow(Order order){
        Label id = UI.label(order.getId(), "body-bold");
        id.setMinWidth(Region.USE_PREF_SIZE);
        VBox left = new VBox(2, id,
            UI.label(order.getTimestamp().format(showAll ? Order.DISPLAY_TIME : TIME) + " • " + order.getCashier() + " • " + order.getItemCount() + " item(s)", "muted", "small"));

        Label type = UI.label(order.getType().toString(), "badge");
        HBox tags = UI.row(6, type);
        if (order.isVoided()) tags.getChildren().add(UI.label("Voided", "badge", "badge-danger"));
        if (order.isScPwd()) tags.getChildren().add(UI.label("SC/PWD", "badge", "badge-amber"));

        Label total = UI.label(Order.peso(order.getTotal()), "title");
        total.setMinWidth(Region.USE_PREF_SIZE);
        if (order.isVoided()) total.getStyleClass().add("muted");

        HBox content = UI.row(14, left, UI.spacer(), tags, total);

        Button row = new Button();
        row.setGraphic(content);
        row.setMaxWidth(Double.MAX_VALUE);
        content.prefWidthProperty().bind(row.widthProperty().subtract(36));
        row.getStyleClass().add("list-row");
        if (selected != null && selected.getId().equals(order.getId())) row.getStyleClass().add("active");
        row.setOnAction(e -> showOrder(order));
        return row;
    }

    private void showOrder(Order order){
        selected = order;
        detail.getChildren().clear();
        refreshList();
        if (order == null) {
            detail.getChildren().addAll(UI.label("SELECTED ORDER", "eyebrow"), UI.label("No order selected", "muted"));
            return;
        }

        Label status = order.isVoided() ? UI.label("VOIDED", "badge", "badge-danger") : UI.label("PAID CASH", "badge", "badge-sage");
        detail.getChildren().addAll(
            UI.label("SELECTED ORDER", "eyebrow"),
            UI.row(8, UI.label("#" + order.getId(), "headline"), UI.spacer(), status),
            UI.label(order.getType() + " • Cashier: " + order.getCashier() + " • " + order.getTimestamp().format(Order.DISPLAY_TIME), "muted", "small"),
            UI.divider());
        for (OrderLine line : order.getLines()){
            detail.getChildren().add(UI.pair(line.getQuantity() + "× " + line.getDisplayName(), Order.peso(line.getLineTotal()), "oat"));
        }
        detail.getChildren().addAll(UI.divider(), UI.pair("Subtotal", Order.peso(order.getSubtotal()), "oat"));
        if (order.isScPwd()) {
            detail.getChildren().addAll(
                UI.pair("Less VAT (SC/PWD exempt)", "−" + Order.peso(order.getVatExemption()), "oat"),
                UI.pair("Less SC/PWD 20%", "−" + Order.peso(order.getDiscount()), "amber"));
        } else {
            detail.getChildren().add(UI.pair("VAT 12% (included)", Order.peso(order.getVat()), "muted", "small"));
        }
        detail.getChildren().addAll(
            UI.pair("Cash Tendered", Order.peso(order.getCashTendered()), "oat"),
            UI.pair("Change Returned", Order.peso(order.getChange()), "oat"),
            UI.divider(),
            UI.pair("Total Paid", Order.peso(order.getTotal()), "headline", "peach"));

        Button printButton = UI.button("print", "Print Receipt", "btn-primary", () -> ReceiptPrinter.preview(app, order));
        printButton.setMaxWidth(Double.MAX_VALUE);
        detail.getChildren().add(printButton);

        if (app.getCurrentUser().isAdmin() && !order.isVoided()) {
            Button voidButton = UI.button("block", "Void Order", "btn-danger", this::voidSelected);
            voidButton.setMaxWidth(Double.MAX_VALUE);
            detail.getChildren().add(voidButton);
        }
    }

    private void voidSelected(){
        if (selected == null || selected.isVoided()) return;
        Order order = selected;
        VBox body = new VBox(18);
        Modal modal = new Modal(app, body, 480);

        VBox card = new VBox(10,
            UI.row(8, UI.label("#" + order.getId(), "title"), UI.spacer(), UI.label(order.getType().toString(), "badge")),
            UI.label("Cashier: " + order.getCashier() + " • " + order.getTimestamp().format(Order.DISPLAY_TIME), "muted", "small"),
            UI.divider());
        for (OrderLine line : order.getLines()){
            card.getChildren().add(UI.pair(line.getQuantity() + "× " + line.getDisplayName(), Order.peso(line.getLineTotal()), "oat"));
        }
        card.getChildren().addAll(UI.divider(), UI.pair("Total", Order.peso(order.getTotal()), "headline"));
        card.getStyleClass().add("inset");
        card.setPadding(new Insets(16));

        VBox warning = new VBox(wrapped("⚠  Items will be returned to stock. This cannot be undone.", "danger"));
        warning.getStyleClass().add("warning-box");

        Button cancel = UI.button("Cancel", "btn-ghost", () -> modal.close(false));
        Button confirm = UI.button("block", "Void Order", "btn-danger-solid", () -> modal.close(true));
        body.getChildren().addAll(
            Modal.header("warning", "Void Order", "Confirm cancellation for order #" + order.getId(), true),
            card, warning, Modal.buttons(cancel, confirm));

        if (!modal.showAndWait()) return;
        orders.voidOrder(order);
        app.showHistoryScreen(today);
    }

    private VBox makeStatCard(String icon, String title, String number, javafx.scene.Node bottom, String tone){
        Label n = UI.label(number, "number");
        Label iconBadge = UI.iconBadge(icon, 22, "stat-icon");
        if (!tone.isEmpty()) {
            n.getStyleClass().add(tone);
            iconBadge.getStyleClass().add(tone);
        }
        if (bottom instanceof Label l) l.setWrapText(true);
        VBox card = new VBox(6, UI.row(8, UI.label(title, "eyebrow"), UI.spacer(), iconBadge), n, bottom);
        card.getStyleClass().add("section");
        card.setPadding(new Insets(20));
        card.setMaxWidth(Double.MAX_VALUE);
        card.setPrefWidth(200);
        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }

    private Label wrapped(String text, String... styles){
        Label l = UI.label(text, styles);
        l.setWrapText(true);
        return l;
    }

    private StackPane makeProgressBar(double progress){
        Region track = new Region();
        track.setPrefSize(110, 6);
        track.setMaxSize(110, 6);
        track.setStyle("-fx-background-color: -edge; -fx-background-radius: 6;");
        Region fill = new Region();
        fill.setPrefSize(110 * progress, 6);
        fill.setMaxSize(110 * progress, 6);
        fill.setStyle("-fx-background-color: -sage; -fx-background-radius: 6;");
        StackPane bar = new StackPane(track, fill);
        bar.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        return bar;
    }

    public static class OrderLine implements Priced {
        private final String sku;
        private final String name;
        private final BigDecimal unitPrice;
        private final int quantity;
        private final String options;

        public OrderLine(String sku, String name, BigDecimal unitPrice, int quantity){
            this(sku, name, unitPrice, quantity, "");
        }

        public OrderLine(String sku, String name, BigDecimal unitPrice, int quantity, String options){
            this.sku = sku;
            this.name = name;
            this.unitPrice = unitPrice;
            this.quantity = quantity;
            this.options = options == null ? "" : options;
        }

        public String getOptions(){
            return options;
        }

        public String getDisplayName(){
            return options.isEmpty() ? name : name + " (" + options + ")";
        }

        @Override
        public BigDecimal getLineTotal(){
            return unitPrice.multiply(BigDecimal.valueOf(quantity));
        }

        public String getSku(){
            return sku;
        }

        public String getName(){
            return name;
        }

        public BigDecimal getUnitPrice(){
            return unitPrice;
        }

        public int getQuantity(){
            return quantity;
        }
    }

    public static class ReceiptPrinter {
        private static final double RECEIPT_WIDTH = 280;
        private static final String FONT = "-fx-font-family: 'Monospaced'; -fx-text-fill: black;";

        public static void preview(POSCAFE app, Order order){
            preview(app, "Receipt Preview", "#" + order.getId(), "Cash sale slip", () -> buildReceipt(order, app.getSettings().getBusinessName()));
        }

        public static void previewShift(POSCAFE app, Shift shift, List<Order> orders){
            preview(app, "Shift Report", shift.getId(), "End-of-shift cash count", () -> buildShiftReport(shift, orders, app.getSettings().getBusinessName()));
        }

        private static void preview(POSCAFE app, String title, String badge, String subtitle, Supplier<VBox> builder){
            VBox body = new VBox(18);
            Modal modal = new Modal(app, body, 460);

            Button closeX = UI.button("", "btn-icon", () -> modal.close(false));
            closeX.setGraphic(UI.icon("close", 16));
            closeX.setAccessibleText("Close");
            VBox titles = new VBox(2, UI.row(8, UI.label(title, "headline"), UI.label(badge, "badge")),
                UI.label(subtitle, "muted", "small"));
            HBox header = UI.row(12, titles, UI.spacer(), closeX);

            VBox paper = builder.get();
            HBox paperHolder = new HBox(paper);
            paperHolder.setAlignment(Pos.TOP_CENTER);
            paperHolder.setPadding(new Insets(16));
            ScrollPane scroll = new ScrollPane(paperHolder);
            scroll.setFitToWidth(true);
            scroll.setPrefViewportHeight(420);
            scroll.getStyleClass().add("inset");

            Button print = UI.button("print", "Print", "btn-primary", () -> {
                if (print(builder.get(), app, true)) modal.close(true);
            });
            print.setDefaultButton(true);
            Button close = UI.button("Close", "btn-ghost", () -> modal.close(false));
            body.getChildren().addAll(header, scroll, Modal.buttons(close, print));
            modal.showAndWait();
        }

        public static boolean print(Order order, POSCAFE app){
            return print(buildReceipt(order, app.getSettings().getBusinessName()), app, false);
        }

        private static boolean print(VBox receipt, POSCAFE app, boolean askPrinter){
            PrinterJob job = PrinterJob.createPrinterJob();
            if (job == null) {
                Modal.error(app, "No printer found", "Install or connect a printer and try again.");
                return false;
            }
            if (askPrinter && !job.showPrintDialog(app.getStage())) {
                job.cancelJob();
                return false;
            }

            PageLayout page = job.getJobSettings().getPageLayout();
            receipt.applyCss();
            receipt.layout();

            double scale = Math.min(1, page.getPrintableWidth() / RECEIPT_WIDTH);
            if (scale < 1) receipt.getTransforms().add(new Scale(scale, scale));

            boolean printed = job.printPage(receipt) && job.endJob();
            if (!printed) Modal.error(app, "Printing failed", "Check the printer and try again.");
            return printed;
        }

        public static VBox buildShiftReport(Shift shift, List<Order> orders, String businessName){
            int voided = 0;
            for (Order o : orders){
                if (o.isVoided()) voided++;
            }
            BigDecimal variance = shift.getVariance();
            String varianceText = variance.signum() == 0 ? "BALANCED" : (variance.signum() > 0 ? "OVER " : "SHORT ") + Order.peso(variance.abs());
            VBox receipt = paper();
            receipt.getChildren().addAll(
                centered(businessName, "-fx-font-size: 16px; -fx-font-weight: bold;"),
                centered("SHIFT REPORT", "-fx-font-size: 12px; -fx-font-weight: bold;"),
                divider(),
                row("Shift", shift.getId(), false),
                row("Opened", shift.getOpenedAt().format(Order.DISPLAY_TIME), false),
                row("Opened by", shift.getOpenedBy(), false),
                row("Closed", shift.getClosedAt().format(Order.DISPLAY_TIME), false),
                row("Closed by", shift.getClosedBy(), false),
                divider(),
                row("Completed orders", String.valueOf(orders.size() - voided), false),
                row("Voided orders", String.valueOf(voided), false),
                row("SC/PWD discounts", Order.peso(OrderStore.discounts(orders)), false),
                row("Net sales", Order.peso(OrderStore.sales(orders)), false),
                divider(),
                row("Opening float", Order.peso(shift.getOpeningFloat()), false),
                row("Expected cash", Order.peso(shift.getExpectedCash()), false),
                row("Counted cash", Order.peso(shift.getCountedCash()), false),
                row("Variance", varianceText, true),
                divider(),
                text("Signature: _____________________", ""));
            return receipt;
        }

        private static VBox paper(){
            VBox receipt = new VBox(3);
            receipt.setPadding(new Insets(8));
            receipt.setPrefWidth(RECEIPT_WIDTH);
            receipt.setMaxWidth(RECEIPT_WIDTH);
            receipt.setStyle("-fx-background-color: white;");
            return receipt;
        }

        public static VBox buildReceipt(Order order, String businessName){
            VBox receipt = paper();

            receipt.getChildren().addAll(
                centered(businessName, "-fx-font-size: 16px; -fx-font-weight: bold;"),
                centered("Customer Receipt", "-fx-font-size: 10px;"),
                divider(),
                row("Order", order.getId(), false),
                row("Type", order.getType().toString(), false),
                row("Date", order.getTimestamp().format(Order.DISPLAY_TIME), false),
                row("Cashier", order.getCashier(), false),
                divider()
            );
            if (order.isVoided()) receipt.getChildren().add(centered("*** VOIDED ***", "-fx-font-size: 12px; -fx-font-weight: bold;"));

            for (OrderLine line : order.getLines()){
                receipt.getChildren().add(text(line.getName(), ""));
                if (!line.getOptions().isEmpty()) receipt.getChildren().add(text("  + " + line.getOptions(), "-fx-font-size: 10px;"));
                receipt.getChildren().add(row("  " + line.getQuantity() + " x " + Order.peso(line.getUnitPrice()), Order.peso(line.getLineTotal()), false));
            }

            receipt.getChildren().addAll(
                divider(),
                row("Subtotal", Order.peso(order.getSubtotal()), false)
            );
            if (order.isScPwd()) {
                receipt.getChildren().addAll(
                    row("Less VAT (SC/PWD)", "-" + Order.peso(order.getVatExemption()), false),
                    row("Less SC/PWD 20%", "-" + Order.peso(order.getDiscount()), false),
                    row("VAT-exempt sale", Order.peso(order.getTotal()), false),
                    text("SC/PWD ID: ____________________", ""),
                    text("Name:      ____________________", "")
                );
            } else {
                receipt.getChildren().add(row("VAT 12% (Inc.)", Order.peso(order.getVat()), false));
            }
            receipt.getChildren().addAll(
                row("TOTAL", Order.peso(order.getTotal()), true),
                row("Cash", Order.peso(order.getCashTendered()), false),
                row("Change", Order.peso(order.getChange()), false),
                divider(),
                centered("Thank you! Come again.", "-fx-font-size: 10px;")
            );
            return receipt;
        }

        private static Label text(String value, String extraStyle){
            Label l = new Label(value);
            l.setStyle(FONT + "-fx-font-size: 11px;" + extraStyle);
            return l;
        }

        private static HBox centered(String value, String extraStyle){
            Region left = new Region();
            Region right = new Region();
            HBox.setHgrow(left, Priority.ALWAYS);
            HBox.setHgrow(right, Priority.ALWAYS);
            return new HBox(left, text(value, extraStyle), right);
        }

        private static HBox row(String label, String value, boolean bold){
            String weight = bold ? "-fx-font-weight: bold; -fx-font-size: 13px;" : "";
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            return new HBox(text(label, weight), spacer, text(value, weight));
        }

        private static Label divider(){
            return text("-".repeat(38), "");
        }
    }

    public static class Order {
        public enum Status { COMPLETED, VOIDED }

        public enum Type {
            DINE_IN("Dine-In"), TAKEOUT("Takeout");
            private final String label;
            Type(String label){ this.label = label; }
            @Override public String toString(){ return label; }
        }

        private static final BigDecimal VAT_RATE = new BigDecimal("12");
        private static final BigDecimal VAT_BASE = new BigDecimal("112");
        private static final BigDecimal SC_PWD_RATE = new BigDecimal("0.20");
        public static final DateTimeFormatter DISPLAY_TIME = DateTimeFormatter.ofPattern("MMM d, yyyy h:mm a");

        private final String id;
        private final LocalDateTime timestamp;
        private final String cashier;
        private final List<OrderLine> lines;
        private final BigDecimal cashTendered;
        private final Type type;
        private final boolean scPwd;
        private Status status;

        public Order(String id, LocalDateTime timestamp, String cashier, List<OrderLine> lines, BigDecimal cashTendered, Status status){
            this(id, timestamp, cashier, lines, cashTendered, status, Type.TAKEOUT, false);
        }

        public Order(String id, LocalDateTime timestamp, String cashier, List<OrderLine> lines, BigDecimal cashTendered, Status status, Type type, boolean scPwd){
            this.id = id;
            this.timestamp = timestamp;
            this.cashier = cashier;
            this.lines = new ArrayList<>(lines);
            this.cashTendered = cashTendered;
            this.status = status;
            this.type = type;
            this.scPwd = scPwd;
        }

        public BigDecimal getSubtotal(){
            return Priced.sum(lines).setScale(2, RoundingMode.HALF_UP);
        }

        public BigDecimal getVatExemption(){
            if (!scPwd) return BigDecimal.ZERO.setScale(2);
            return getSubtotal().multiply(VAT_RATE).divide(VAT_BASE, 2, RoundingMode.HALF_UP);
        }

        public BigDecimal getDiscount(){
            if (!scPwd) return BigDecimal.ZERO.setScale(2);
            return getSubtotal().subtract(getVatExemption()).multiply(SC_PWD_RATE).setScale(2, RoundingMode.HALF_UP);
        }

        public BigDecimal getTotal(){
            return getSubtotal().subtract(getVatExemption()).subtract(getDiscount());
        }

        public BigDecimal getVat(){
            if (scPwd) return BigDecimal.ZERO.setScale(2);
            return getTotal().multiply(VAT_RATE).divide(VAT_BASE, 2, RoundingMode.HALF_UP);
        }

        public Type getType(){
            return type;
        }

        public boolean isScPwd(){
            return scPwd;
        }

        public BigDecimal getChange(){
            return cashTendered.subtract(getTotal()).setScale(2, RoundingMode.HALF_UP);
        }

        public int getItemCount(){
            int count = 0;
            for (OrderLine line : lines){
                count += line.getQuantity();
            }
            return count;
        }

        public boolean isVoided(){
            return status == Status.VOIDED;
        }

        public String getId(){
            return id;
        }

        public LocalDateTime getTimestamp(){
            return timestamp;
        }

        public String getCashier(){
            return cashier;
        }

        public List<OrderLine> getLines(){
            return new ArrayList<>(lines);
        }

        public BigDecimal getCashTendered(){
            return cashTendered;
        }

        public Status getStatus(){
            return status;
        }

        private void setStatus(Status status){
            this.status = status;
        }

        public static String peso(BigDecimal amount){
            return String.format("₱%,.2f", amount);
        }
    }

    public static class Shift {
        private final String id;
        private final String openedBy;
        private final LocalDateTime openedAt;
        private final BigDecimal openingFloat;
        private String closedBy = "";
        private LocalDateTime closedAt;
        private BigDecimal countedCash;
        private BigDecimal expectedCash;

        public Shift(String id, String openedBy, LocalDateTime openedAt, BigDecimal openingFloat){
            this.id = id;
            this.openedBy = openedBy;
            this.openedAt = openedAt;
            this.openingFloat = openingFloat;
        }

        public boolean isOpen(){
            return closedAt == null;
        }

        public BigDecimal getVariance(){
            return countedCash.subtract(expectedCash);
        }

        public String getId(){ return id; }
        public String getOpenedBy(){ return openedBy; }
        public LocalDateTime getOpenedAt(){ return openedAt; }
        public BigDecimal getOpeningFloat(){ return openingFloat; }
        public String getClosedBy(){ return closedBy; }
        public LocalDateTime getClosedAt(){ return closedAt; }
        public BigDecimal getCountedCash(){ return countedCash; }
        public BigDecimal getExpectedCash(){ return expectedCash; }

        private void close(String closedBy, LocalDateTime closedAt, BigDecimal countedCash, BigDecimal expectedCash){
            this.closedBy = closedBy;
            this.closedAt = closedAt;
            this.countedCash = countedCash;
            this.expectedCash = expectedCash;
        }
    }

    public static class ShiftStore extends CsvStore<Shift> {
        public static final BigDecimal DEFAULT_FLOAT = new BigDecimal("5000.00");

        private final OrderStore orders;

        public ShiftStore(Path dataDir, OrderStore orders){
            super(dataDir.resolve("shifts.csv"));
            this.orders = orders;
            load();
        }

        @Override
        protected Shift fromRow(String[] row){
            Shift s = new Shift(row[0], row[1], LocalDateTime.parse(row[2]), new BigDecimal(row[3]));
            if (row.length > 7 && !row[5].isEmpty()) {
                s.close(row[4], LocalDateTime.parse(row[5]), new BigDecimal(row[6]), new BigDecimal(row[7]));
            }
            return s;
        }

        @Override
        protected String[] toRow(Shift s){
            return new String[]{s.getId(), s.getOpenedBy(), s.getOpenedAt().toString(), s.getOpeningFloat().toPlainString(),
                s.getClosedBy(), s.isOpen() ? "" : s.getClosedAt().toString(),
                s.isOpen() ? "" : s.getCountedCash().toPlainString(), s.isOpen() ? "" : s.getExpectedCash().toPlainString()};
        }

        public Shift current(){
            Shift last = latest();
            return last != null && last.isOpen() ? last : null;
        }

        public Shift latest(){
            return items.isEmpty() ? null : items.get(items.size() - 1);
        }

        public Shift open(String user, BigDecimal openingFloat){
            if (current() != null) throw new IllegalStateException("A shift is already open.");
            if (openingFloat.signum() < 0) throw new IllegalArgumentException("Opening cash cannot be negative.");
            Shift shift = new Shift(String.format("SHIFT-%04d", items.size() + 1), user, LocalDateTime.now().withNano(0), openingFloat.setScale(2, RoundingMode.HALF_UP));
            items.add(shift);
            save();
            return shift;
        }

        public List<Order> orders(Shift shift){
            return orders.between(shift.getOpenedAt(), shift.isOpen() ? LocalDateTime.now() : shift.getClosedAt());
        }

        public BigDecimal expectedCash(Shift shift){
            if (!shift.isOpen()) return shift.getExpectedCash();
            return shift.getOpeningFloat().add(OrderStore.sales(orders(shift)));
        }

        public Shift close(String user, BigDecimal countedCash){
            Shift shift = current();
            if (shift == null) throw new IllegalStateException("No shift is open.");
            if (countedCash.signum() < 0) throw new IllegalArgumentException("Counted cash cannot be negative.");
            BigDecimal expected = expectedCash(shift);
            shift.close(user, LocalDateTime.now().withNano(0), countedCash.setScale(2, RoundingMode.HALF_UP), expected);
            save();
            return shift;
        }
    }

    public static class OrderStore extends CsvStore<Order> {

        private final DataFile linesFile;
        private final InventoryStore inventory;
        private Map<String, List<OrderLine>> linesById = new LinkedHashMap<>();

        public OrderStore(Path dataDir, InventoryStore inventory){
            super(dataDir.resolve("orders.csv"));
            this.inventory = inventory;
            linesFile = new DataFile(dataDir.resolve("order_lines.csv"));
            load();
        }

        @Override
        protected void load(){
            linesById = new LinkedHashMap<>();
            for (String[] row : linesFile.readRows()){
                linesById.computeIfAbsent(row[0], k -> new ArrayList<>())
                    .add(new OrderLine(row[1], row[2], new BigDecimal(row[3]), Integer.parseInt(row[4]), row.length > 5 ? row[5] : ""));
            }
            super.load();
        }

        @Override
        protected Order fromRow(String[] row){

            Order.Type type = row.length > 5 ? Order.Type.valueOf(row[5]) : Order.Type.TAKEOUT;
            boolean scPwd = row.length > 6 && Boolean.parseBoolean(row[6]);
            return new Order(row[0], LocalDateTime.parse(row[1]), row[2], linesById.getOrDefault(row[0], new ArrayList<>()),
                new BigDecimal(row[3]), Order.Status.valueOf(row[4]), type, scPwd);
        }

        @Override
        protected String[] toRow(Order o){
            return new String[]{o.getId(), o.getTimestamp().toString(), o.getCashier(), o.getCashTendered().toPlainString(), o.getStatus().name(),
                o.getType().name(), String.valueOf(o.isScPwd())};
        }

        @Override
        public void save(){
            List<String[]> lineRows = new ArrayList<>();
            for (Order o : items){
                for (OrderLine line : o.getLines()){
                    lineRows.add(new String[]{o.getId(), line.getSku(), line.getName(), line.getUnitPrice().toPlainString(), String.valueOf(line.getQuantity()), line.getOptions()});
                }
            }
            linesFile.writeRows(lineRows);
            super.save();
        }

        public String nextId(){
            int max = 0;
            for (Order o : items){
                max = Math.max(max, Integer.parseInt(o.getId().substring(4)));
            }
            return String.format("ORD-%06d", max + 1);
        }

        public Order placeOrder(List<OrderLine> lines, String cashier, BigDecimal cashTendered, Order.Type type, boolean scPwd){
            if (lines.isEmpty()) throw new IllegalArgumentException("The order is empty.");
            Order order = new Order(nextId(), LocalDateTime.now().withNano(0), cashier, lines, cashTendered, Order.Status.COMPLETED, type, scPwd);
            if (cashTendered.compareTo(order.getTotal()) < 0) {
                throw new IllegalArgumentException("Cash tendered is less than the total of " + Order.peso(order.getTotal()) + ".");
            }
            items.add(order);
            save();
            for (OrderLine line : lines){
                inventory.deduct(line.getSku(), line.getQuantity());
            }
            return order;
        }

        public void voidOrder(Order order){
            if (order.isVoided()) return;
            order.setStatus(Order.Status.VOIDED);
            save();
            for (OrderLine line : order.getLines()){
                inventory.restock(line.getSku(), line.getQuantity());
            }
        }

        /** Newest first; a null date means every day. */
        public List<Order> onDate(LocalDate date, String text){
            String query = text == null ? "" : text.trim().toLowerCase();
            List<Order> result = new ArrayList<>();
            for (Order o : items){
                if (date != null && !o.getTimestamp().toLocalDate().equals(date)) continue;
                if (query.isEmpty() || o.getId().toLowerCase().contains(query) || o.getCashier().toLowerCase().contains(query)) {
                    result.add(0, o);
                }
            }
            return result;
        }

        public BigDecimal grossSales(LocalDate date){
            BigDecimal total = BigDecimal.ZERO;
            for (Order o : onDate(date, "")){
                if (!o.isVoided()) total = total.add(o.getTotal());
            }
            return total;
        }

        public List<Order> between(LocalDateTime from, LocalDateTime to){
            List<Order> result = new ArrayList<>();
            for (Order o : items){
                if (!o.getTimestamp().isBefore(from) && !o.getTimestamp().isAfter(to)) result.add(o);
            }
            return result;
        }

        public List<Order> between(LocalDate from, LocalDate to){
            return between(from.atStartOfDay(), to.atTime(LocalTime.MAX));
        }

        public static BigDecimal sales(List<Order> orders){
            BigDecimal total = BigDecimal.ZERO.setScale(2);
            for (Order o : orders){
                if (!o.isVoided()) total = total.add(o.getTotal());
            }
            return total;
        }

        public static BigDecimal discounts(List<Order> orders){
            BigDecimal total = BigDecimal.ZERO.setScale(2);
            for (Order o : orders){
                if (!o.isVoided()) total = total.add(o.getDiscount());
            }
            return total;
        }

        public static void exportTo(Path target, List<Order> orders){
            List<String[]> rows = new ArrayList<>();
            rows.add(new String[]{"Order ID", "Date", "Time", "Cashier", "Type", "Status", "SC/PWD", "SKU", "Item", "Options",
                "Unit Price", "Qty", "Line Total", "Order Total"});
            for (Order o : orders){
                for (OrderLine line : o.getLines()){
                    rows.add(new String[]{o.getId(), o.getTimestamp().toLocalDate().toString(), o.getTimestamp().toLocalTime().toString(),
                        o.getCashier(), o.getType().toString(), o.getStatus().name(), String.valueOf(o.isScPwd()), line.getSku(), line.getName(),
                        line.getOptions(), line.getUnitPrice().toPlainString(), String.valueOf(line.getQuantity()),
                        line.getLineTotal().toPlainString(), o.getTotal().toPlainString()});
                }
            }
            new DataFile(target).writeRows(rows);
        }

        public int completedCount(LocalDate date){
            int count = 0;
            for (Order o : onDate(date, "")){
                if (!o.isVoided()) count++;
            }
            return count;
        }

        public BigDecimal averageTicket(LocalDate date){
            int count = completedCount(date);
            if (count == 0) return BigDecimal.ZERO;
            return grossSales(date).divide(BigDecimal.valueOf(count), 2, RoundingMode.HALF_UP);
        }

        public int voidedCount(LocalDate date){
            return onDate(date, "").size() - completedCount(date);
        }

        public BigDecimal voidedAmount(LocalDate date){
            BigDecimal total = BigDecimal.ZERO;
            for (Order o : onDate(date, "")){
                if (o.isVoided()) total = total.add(o.getTotal());
            }
            return total;
        }
    }
}
