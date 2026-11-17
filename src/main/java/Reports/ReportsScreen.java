package Reports;

import History.HistoryScreen.Order;
import History.HistoryScreen.OrderLine;
import History.HistoryScreen.OrderStore;
import Inventory.InventoryScreen.Category;
import Inventory.InventoryScreen.InventoryStore;
import Inventory.InventoryScreen.Product;
import Main.POSCAFE.Modal;
import Main.POSCAFE.UI;
import Main.POSCAFE;
import java.io.File;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

public class ReportsScreen extends Main.POSCAFE.Screen {
    @Override
    public String getTitle(){
        return "Reports";
    }

    private static final DateTimeFormatter HOUR = DateTimeFormatter.ofPattern("h a");
    private final DatePicker fromPicker = new DatePicker(LocalDate.now().minusDays(6));
    private final DatePicker toPicker = new DatePicker(LocalDate.now());
    private final ToggleGroup presets = new ToggleGroup();
    private final VBox body = new VBox(20);
    private boolean settingRange;

    public ReportsScreen(POSCAFE app){
        super(app);

        VBox titleBox = new VBox(4,
            UI.label("ANALYTICS", "eyebrow"),
            UI.label("Sales Reports", "display"),
            UI.label("Best sellers, busy hours and category sales for any date range", "muted"));
        Button exportButton = UI.button("download", "Export Orders CSV", "btn-ghost", this::exportCsv);
        HBox titleBar = UI.row(12, titleBox, UI.spacer(), exportButton);

        FlowPane chips = new FlowPane(8, 8);
        chips.getChildren().addAll(
            preset("Today", 0, false),
            preset("Last 7 Days", 6, true),
            preset("Last 30 Days", 29, false),
            presetThisMonth());
        HBox.setHgrow(chips, Priority.ALWAYS);

        fromPicker.setOnAction(e -> pickedByHand());
        toPicker.setOnAction(e -> pickedByHand());
        for (DatePicker p : new DatePicker[]{fromPicker, toPicker}){
            p.setEditable(false);
            p.setPrefWidth(170);
        }
        HBox filterRow = UI.row(12, chips, UI.label("From", "field-label"), fromPicker, UI.label("To", "field-label"), toPicker);

        VBox content = new VBox(24, titleBar, filterRow, body);
        content.setPadding(new Insets(24));
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        root.getChildren().add(scroll);
        refresh();
    }

    private ToggleButton preset(String text, int daysBack, boolean selected){
        ToggleButton chip = UI.chip(text);
        chip.setToggleGroup(presets);
        chip.setSelected(selected);
        chip.setOnAction(e -> setRange(chip, LocalDate.now().minusDays(daysBack), LocalDate.now()));
        return chip;
    }

    private ToggleButton presetThisMonth(){
        ToggleButton chip = UI.chip("This Month");
        chip.setToggleGroup(presets);
        chip.setOnAction(e -> setRange(chip, LocalDate.now().withDayOfMonth(1), LocalDate.now()));
        return chip;
    }

    private void setRange(ToggleButton chip, LocalDate from, LocalDate to){
        chip.setSelected(true); // clicking the active chip again would otherwise un-highlight it
        settingRange = true; // DatePicker fires onAction on setValue too
        fromPicker.setValue(from);
        toPicker.setValue(to);
        settingRange = false;
        refresh();
    }

    private void pickedByHand(){
        if (settingRange) return;
        if (presets.getSelectedToggle() != null) presets.getSelectedToggle().setSelected(false);
        refresh();
    }

    private List<Order> ordersInRange(){
        LocalDate from = fromPicker.getValue(), to = toPicker.getValue();
        if (from == null || to == null) return List.of();
        if (from.isAfter(to)) {
            LocalDate swap = from;
            from = to;
            to = swap;
        }
        return app.getOrders().between(from, to);
    }

    private void refresh(){
        SalesReport report = new SalesReport(ordersInRange(), app.getInventory());

        HBox stats = new HBox(16,
            statCard("sell", "NET SALES", Order.peso(report.grossSales()), "Completed orders, after discounts", "peach"),
            statCard("receipt_long", "ORDERS", String.valueOf(report.orderCount()), report.voidedCount() + " voided (not counted in sales)", ""),
            statCard("payments", "AVG TICKET", Order.peso(report.averageTicket()), "Net sales / orders", ""),
            statCard("badge", "DISCOUNTS", Order.peso(report.discounts()), "SC/PWD 20% given", "amber"));

        VBox sellers = panel("Best Sellers", "Top 10 by quantity sold");
        List<SalesReport.Seller> top = report.bestSellers(10);
        int maxQty = top.isEmpty() ? 1 : top.get(0).quantity();
        for (int i = 0; i < top.size(); i++){
            SalesReport.Seller s = top.get(i);
            sellers.getChildren().add(barRow((i + 1) + ". " + s.name(), s.quantity() + " sold • " + Order.peso(s.revenue()), (double) s.quantity() / maxQty));
        }
        if (top.isEmpty()) sellers.getChildren().add(UI.label("No sales in this range.", "muted"));
        HBox.setHgrow(sellers, Priority.ALWAYS);

        VBox categories = panel("Sales by Category", "Item totals before discounts");
        addBars(categories, report.byCategory());

        VBox hours = panel("Busiest Hours", "Net sales by hour of the day");
        Map<String, BigDecimal> byHour = new LinkedHashMap<>();
        for (Map.Entry<Integer, BigDecimal> e : report.byHour().entrySet()){
            byHour.put(LocalTime.of(e.getKey(), 0).format(HOUR), e.getValue());
        }
        addBars(hours, byHour);

        VBox side = new VBox(20, categories, hours);
        side.setMinWidth(360);
        side.setPrefWidth(420);
        side.setMaxWidth(420);
        body.getChildren().setAll(stats, new HBox(20, sellers, side));
    }

    private void addBars(VBox panel, Map<String, BigDecimal> values){
        BigDecimal max = BigDecimal.ONE;
        for (BigDecimal v : values.values()){
            max = max.max(v);
        }
        for (Map.Entry<String, BigDecimal> e : values.entrySet()){
            panel.getChildren().add(barRow(e.getKey(), Order.peso(e.getValue()), e.getValue().divide(max, 4, RoundingMode.HALF_UP).doubleValue()));
        }
        if (values.isEmpty()) panel.getChildren().add(UI.label("No sales in this range.", "muted"));
    }

    private VBox panel(String title, String subtitle){
        VBox box = new VBox(12, new VBox(2, UI.label(title, "headline"), UI.label(subtitle, "muted", "small")), UI.divider());
        box.getStyleClass().add("section");
        box.setPadding(new Insets(20));
        return box;
    }

    private HBox barRow(String label, String value, double ratio){
        Label name = UI.label(label, "oat");
        name.setMinWidth(150);
        name.setPrefWidth(150);

        Region fill = new Region();
        fill.setStyle("-fx-background-color: -tan; -fx-background-radius: 6;");
        StackPane track = new StackPane(fill);
        track.setStyle("-fx-background-color: -edge; -fx-background-radius: 6;");
        track.setAlignment(Pos.CENTER_LEFT);
        track.setMinSize(60, 10);
        track.setPrefHeight(10);
        track.setMaxHeight(10);
        fill.maxWidthProperty().bind(track.widthProperty().multiply(Math.max(0.02, ratio)));
        HBox.setHgrow(track, Priority.ALWAYS);

        Label amount = UI.label(value, "body-bold");
        amount.setMinWidth(Region.USE_PREF_SIZE);
        return UI.row(12, name, track, amount);
    }

    private VBox statCard(String icon, String title, String number, String note, String tone){
        Label n = UI.label(number, "number");
        Label iconBadge = UI.iconBadge(icon, 22, "stat-icon");
        if (!tone.isEmpty()) {
            n.getStyleClass().add(tone);
            iconBadge.getStyleClass().add(tone);
        }
        Label noteLabel = UI.label(note, "muted", "small");
        noteLabel.setWrapText(true);
        VBox card = new VBox(6, UI.row(8, UI.label(title, "eyebrow"), UI.spacer(), iconBadge), n, noteLabel);
        card.getStyleClass().add("section");
        card.setPadding(new Insets(20));
        card.setMaxWidth(Double.MAX_VALUE);
        card.setPrefWidth(200);
        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }

    private void exportCsv(){
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export Orders");
        chooser.setInitialFileName("capera-orders-" + fromPicker.getValue() + "-to-" + toPicker.getValue() + ".csv");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV files", "*.csv"));
        File target = chooser.showSaveDialog(app.getStage());
        if (target == null) return;
        try {
            OrderStore.exportTo(target.toPath(), ordersInRange());
        } catch (UncheckedIOException ex) {
            Modal.error(app, "Export failed", "Could not export orders CSV: " + ex.getCause().getMessage());
        }
    }

    /** Sales numbers for a list of orders. Voided orders are counted separately and left out of sales. */
    public static class SalesReport {
        public record Seller(String name, int quantity, BigDecimal revenue) {}

        private final List<Order> orders;
        private final InventoryStore inventory;

        public SalesReport(List<Order> orders, InventoryStore inventory){
            this.orders = orders;
            this.inventory = inventory;
        }

        private List<Order> completed(){
            List<Order> result = new ArrayList<>();
            for (Order o : orders){
                if (!o.isVoided()) result.add(o);
            }
            return result;
        }

        public BigDecimal grossSales(){
            return OrderStore.sales(orders);
        }

        public int orderCount(){
            return completed().size();
        }

        public BigDecimal averageTicket(){
            int count = orderCount();
            return count == 0 ? BigDecimal.ZERO.setScale(2) : grossSales().divide(BigDecimal.valueOf(count), 2, RoundingMode.HALF_UP);
        }

        public BigDecimal discounts(){
            return OrderStore.discounts(orders);
        }

        public int voidedCount(){
            return orders.size() - orderCount();
        }

        /** Grouped by product (all options together), most sold first; ties go to higher revenue. */
        public List<Seller> bestSellers(int limit){
            Map<String, Seller> bySku = new LinkedHashMap<>();
            for (Order o : completed()){
                for (OrderLine line : o.getLines()){
                    bySku.merge(line.getSku(), new Seller(line.getName(), line.getQuantity(), line.getLineTotal()),
                        (a, b) -> new Seller(a.name(), a.quantity() + b.quantity(), a.revenue().add(b.revenue())));
                }
            }
            List<Seller> result = new ArrayList<>(bySku.values());
            result.sort((a, b) -> a.quantity() != b.quantity() ? b.quantity() - a.quantity() : b.revenue().compareTo(a.revenue()));
            return result.subList(0, Math.min(limit, result.size()));
        }

        /** Line totals before discounts, in menu order. Products deleted from the catalog show as "Other". */
        public Map<String, BigDecimal> byCategory(){
            Map<String, BigDecimal> totals = new LinkedHashMap<>();
            for (Category c : inventory.getCategories().all()){
                totals.put(c.getLabel(), BigDecimal.ZERO);
            }
            for (Order o : completed()){
                for (OrderLine line : o.getLines()){
                    Product p = inventory.find(line.getSku());
                    totals.merge(p == null ? "Other" : p.getCategory().getLabel(), line.getLineTotal(), BigDecimal::add);
                }
            }
            totals.values().removeIf(v -> v.signum() == 0);
            return totals;
        }

        /** Net sales per hour of day (0-23), only hours that had sales. */
        public Map<Integer, BigDecimal> byHour(){
            Map<Integer, BigDecimal> totals = new TreeMap<>();
            for (Order o : completed()){
                totals.merge(o.getTimestamp().getHour(), o.getTotal(), BigDecimal::add);
            }
            return totals;
        }
    }
}
