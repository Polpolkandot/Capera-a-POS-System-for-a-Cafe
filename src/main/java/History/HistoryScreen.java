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
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
        return "Order History";
    }

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("h:mm a");
    private OrderStore orders;
    private LocalDate today = LocalDate.now();
    private Order selected;

    private TextField searchField;
    private VBox orderList;
    private VBox detail;

    public HistoryScreen(POSCAFE app){
        super(app);
        orders = app.getOrders();

        VBox titleBox = new VBox(4,
            UI.label("STORE REGISTER LOG", "eyebrow"),
            UI.label("Order History", "display"),
            UI.label("Today's transactions and cash reconciliation", "muted"));

        searchField = new TextField();
        searchField.setPromptText("Search order ID or cashier...");
        searchField.setPrefWidth(240);
        searchField.setMinWidth(160);
        searchField.textProperty().addListener((obs, old, now) -> refreshList());

        Label dateLabel = UI.label("Today • " + today.format(DateTimeFormatter.ofPattern("MMM d, yyyy")), "badge");
        Button refreshButton = UI.button("refresh", "Refresh", "btn-ghost", app::showHistoryScreen);
        HBox titleBar = UI.row(10, titleBox, UI.spacer(), searchField, dateLabel, refreshButton);

        int totalOrders = orders.onDate(today, "").size();
        int completed = orders.completedCount(today);
        double fulfilled = totalOrders == 0 ? 0 : (double) completed / totalOrders;
        HBox statsRow = new HBox(16,
            makeStatCard("sell", "TODAY'S GROSS SALES", Order.peso(orders.grossSales(today)), UI.label("Completed orders, after discounts", "muted", "small"), "peach"),
            makeStatCard("receipt_long", "TOTAL ORDERS", completed + (completed == 1 ? " Order" : " Orders"), UI.row(8, makeProgressBar(fulfilled), UI.label(Math.round(fulfilled * 100) + "%", "muted", "small")), ""),
            makeStatCard("payments", "AVG TICKET VALUE", Order.peso(orders.averageTicket(today)), UI.label("Gross sales / completed orders", "muted", "small"), ""),
            makeStatCard("block", "VOIDED", orders.voidedCount(today) + "  (" + Order.peso(orders.voidedAmount(today)) + ")", UI.label("Voided orders are restocked", "muted", "small"), "danger"));

        orderList = new VBox(8);
        VBox listPanel = new VBox(14,
            UI.row(8, UI.label("Transactions Log", "headline"), UI.spacer(), UI.label(totalOrders + " today", "badge")),
            orderList);
        listPanel.getStyleClass().add("section");
        listPanel.setPadding(new Insets(20));
        HBox.setHgrow(listPanel, Priority.ALWAYS);

        detail = new VBox(14);
        detail.getStyleClass().add("section");
        detail.setPadding(new Insets(22));

        VBox rightColumn = new VBox(16, detail, buildDrawerAudit());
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
        VBox box = new VBox(10,
            UI.label("CASH DRAWER AUDIT", "eyebrow"),
            UI.pair("Opening float", Order.peso(OrderStore.OPENING_FLOAT), "oat"),
            UI.pair("Cash sales today", "+" + Order.peso(orders.grossSales(today)), "oat"),
            UI.pair("SC/PWD discounts given", Order.peso(orders.discountTotal(today)), "muted", "small"),
            UI.divider(),
            UI.pair("Expected in drawer", Order.peso(orders.expectedDrawer(today)), "title", "peach"),
            wrapped("Count the drawer at closing. It should match this amount. Voided orders are not counted.", "muted", "small"));
        box.getStyleClass().add("section");
        box.setPadding(new Insets(20));
        return box;
    }

    private void refreshList(){
        orderList.getChildren().clear();
        for (Order o : orders.onDate(today, searchField.getText())){
            orderList.getChildren().add(makeOrderRow(o));
        }
        if (orderList.getChildren().isEmpty()) {
            orderList.getChildren().add(UI.label("No orders yet today.", "muted"));
        }
    }

    private Button makeOrderRow(Order order){
        Label id = UI.label(order.getId(), "body-bold");
        id.setMinWidth(Region.USE_PREF_SIZE);
        VBox left = new VBox(2, id,
            UI.label(order.getTimestamp().format(TIME) + " • " + order.getCashier() + " • " + order.getItemCount() + " item(s)", "muted", "small"));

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
            detail.getChildren().add(UI.pair(line.getQuantity() + "× " + line.getName(), Order.peso(line.getLineTotal()), "oat"));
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
            card.getChildren().add(UI.pair(line.getQuantity() + "× " + line.getName(), Order.peso(line.getLineTotal()), "oat"));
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
        app.showHistoryScreen();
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

        public OrderLine(String sku, String name, BigDecimal unitPrice, int quantity){
            this.sku = sku;
            this.name = name;
            this.unitPrice = unitPrice;
            this.quantity = quantity;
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
            VBox body = new VBox(18);
            Modal modal = new Modal(app, body, 460);

            Button closeX = UI.button("", "btn-icon", () -> modal.close(false));
            closeX.setGraphic(UI.icon("close", 16));
            closeX.setAccessibleText("Close");
            VBox titles = new VBox(2, UI.row(8, UI.label("Receipt Preview", "headline"), UI.label("#" + order.getId(), "badge")),
                UI.label("Cash sale slip", "muted", "small"));
            HBox header = UI.row(12, titles, UI.spacer(), closeX);

            VBox paper = buildReceipt(order);
            HBox paperHolder = new HBox(paper);
            paperHolder.setAlignment(Pos.TOP_CENTER);
            paperHolder.setPadding(new Insets(16));
            ScrollPane scroll = new ScrollPane(paperHolder);
            scroll.setFitToWidth(true);
            scroll.setPrefViewportHeight(420);
            scroll.getStyleClass().add("inset");

            Button print = UI.button("print", "Print Receipt", "btn-primary", () -> {
                if (print(order, app)) modal.close(true);
            });
            print.setDefaultButton(true);
            Button close = UI.button("Close", "btn-ghost", () -> modal.close(false));
            body.getChildren().addAll(header, scroll, Modal.buttons(close, print));
            modal.showAndWait();
        }

        public static boolean print(Order order, POSCAFE app){
            PrinterJob job = PrinterJob.createPrinterJob();
            if (job == null) {
                Modal.error(app, "No printer found", "Install or connect a printer and try again.");
                return false;
            }
            if (!job.showPrintDialog(app.getStage())) {
                job.cancelJob();
                return false;
            }

            VBox receipt = buildReceipt(order);
            PageLayout page = job.getJobSettings().getPageLayout();
            receipt.applyCss();
            receipt.layout();

            double scale = Math.min(1, page.getPrintableWidth() / RECEIPT_WIDTH);
            if (scale < 1) receipt.getTransforms().add(new Scale(scale, scale));

            boolean printed = job.printPage(receipt) && job.endJob();
            if (!printed) Modal.error(app, "Printing failed", "Check the printer and try again.");
            return printed;
        }

        public static VBox buildReceipt(Order order){
            VBox receipt = new VBox(3);
            receipt.setPadding(new Insets(8));
            receipt.setPrefWidth(RECEIPT_WIDTH);
            receipt.setMaxWidth(RECEIPT_WIDTH);
            receipt.setStyle("-fx-background-color: white;");

            receipt.getChildren().addAll(
                centered("CaPera", "-fx-font-size: 16px; -fx-font-weight: bold;"),
                centered("Cafe Point-of-Sale System", "-fx-font-size: 10px;"),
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

    public static class OrderStore extends CsvStore<Order> {

        public static final BigDecimal OPENING_FLOAT = new BigDecimal("5000.00");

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
                    .add(new OrderLine(row[1], row[2], new BigDecimal(row[3]), Integer.parseInt(row[4])));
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
                    lineRows.add(new String[]{o.getId(), line.getSku(), line.getName(), line.getUnitPrice().toPlainString(), String.valueOf(line.getQuantity())});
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

        public List<Order> onDate(LocalDate date, String text){
            String query = text == null ? "" : text.trim().toLowerCase();
            List<Order> result = new ArrayList<>();
            for (Order o : items){
                if (!o.getTimestamp().toLocalDate().equals(date)) continue;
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

        public BigDecimal expectedDrawer(LocalDate date){
            return OPENING_FLOAT.add(grossSales(date));
        }

        public BigDecimal discountTotal(LocalDate date){
            BigDecimal total = BigDecimal.ZERO;
            for (Order o : onDate(date, "")){
                if (!o.isVoided()) total = total.add(o.getDiscount());
            }
            return total;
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
