package History;
import History.HistoryScreen.Order;
import History.HistoryScreen.OrderLine;
import History.HistoryScreen.OrderStore;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import Inventory.InventoryScreen.InventoryStore;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class OrderStoreTest {
    @TempDir
    Path dir;

    @Test
    void computesVatAndChange(){
        Order order = new Order("ORD-000001", null, "admin",
            List.of(new OrderLine("COF-002", "Latte", new BigDecimal("150.00"), 2), new OrderLine("PAS-003", "Cookie", new BigDecimal("60.00"), 1)),
            new BigDecimal("500"), Order.Status.COMPLETED);
        assertEquals(new BigDecimal("360.00"), order.getTotal());
        assertEquals(new BigDecimal("38.57"), order.getVat());
        assertEquals(new BigDecimal("140.00"), order.getChange());
    }

    @Test
    void placeOrderDeductsStockAndVoidRestocks(){
        InventoryStore inventory = new InventoryStore(dir);
        OrderStore orders = new OrderStore(dir, inventory);
        int before = inventory.find("COF-002").getStock();

        Order order = orders.placeOrder(List.of(new OrderLine("COF-002", "Latte", new BigDecimal("150.00"), 3)), "admin", new BigDecimal("450"), Order.Type.DINE_IN, false);
        assertEquals("ORD-000001", order.getId());
        assertEquals(before - 3, inventory.find("COF-002").getStock());
        assertEquals("ORD-000002", orders.nextId());

        orders.voidOrder(order);
        assertEquals(before, inventory.find("COF-002").getStock());
        assertEquals(1, orders.voidedCount(LocalDate.now()));

        OrderStore reloaded = new OrderStore(dir, new InventoryStore(dir));
        assertEquals(Order.Status.VOIDED, reloaded.all().get(0).getStatus());
        assertEquals(new BigDecimal("450.00"), reloaded.all().get(0).getTotal());
        assertEquals(Order.Type.DINE_IN, reloaded.all().get(0).getType());
        assertEquals(OrderStore.OPENING_FLOAT, orders.expectedDrawer(LocalDate.now()));
    }

    @Test
    void scPwdIsVatExemptThenTwentyPercentOff(){

        Order order = new Order("ORD-000001", null, "admin",
            List.of(new OrderLine("COF-002", "Latte", new BigDecimal("280.00"), 2)),
            new BigDecimal("500"), Order.Status.COMPLETED, Order.Type.TAKEOUT, true);
        assertEquals(new BigDecimal("560.00"), order.getSubtotal());
        assertEquals(new BigDecimal("60.00"), order.getVatExemption());
        assertEquals(new BigDecimal("100.00"), order.getDiscount());
        assertEquals(new BigDecimal("400.00"), order.getTotal());
        assertEquals(new BigDecimal("0.00"), order.getVat());
        assertEquals(new BigDecimal("100.00"), order.getChange());
    }

    @Test
    void drawerIncludesOpeningFloatAndCashSales(){
        OrderStore orders = new OrderStore(dir, new InventoryStore(dir));
        orders.placeOrder(List.of(new OrderLine("COF-002", "Latte", new BigDecimal("150.00"), 2)), "admin", new BigDecimal("500"), Order.Type.TAKEOUT, false);
        Order voided = orders.placeOrder(List.of(new OrderLine("PAS-003", "Cookie", new BigDecimal("60.00"), 1)), "admin", new BigDecimal("60"), Order.Type.TAKEOUT, false);
        orders.voidOrder(voided);
        assertEquals(new BigDecimal("5300.00"), orders.expectedDrawer(LocalDate.now()));
    }

    @Test
    void loadsOldCsvRowsWithoutTypeOrDescription() throws Exception {
        java.nio.file.Files.writeString(dir.resolve("products.csv"), "COF-002,Latte,COFFEE,150.00,50,10,true\n");
        java.nio.file.Files.writeString(dir.resolve("orders.csv"), "ORD-000001,2026-11-14T13:10:33,admin,700.00,COMPLETED\n");
        java.nio.file.Files.writeString(dir.resolve("order_lines.csv"), "ORD-000001,COF-002,Latte,150.00,2\n");
        InventoryStore inventory = new InventoryStore(dir);
        Order order = new OrderStore(dir, inventory).all().get(0);
        assertEquals("", inventory.find("COF-002").getDescription());
        assertEquals(Order.Type.TAKEOUT, order.getType());
        assertEquals(new BigDecimal("300.00"), order.getTotal());
    }

    @Test
    void rejectsShortPayment(){
        OrderStore orders = new OrderStore(dir, new InventoryStore(dir));
        assertThrows(IllegalArgumentException.class, () ->
            orders.placeOrder(List.of(new OrderLine("COF-002", "Latte", new BigDecimal("150.00"), 1)), "admin", new BigDecimal("100"), Order.Type.TAKEOUT, false));
    }
}
