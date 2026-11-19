import Inventory.InventoryScreen.ProductImages;
import Login.LogInScreen.Role;
import Main.POSCAFE;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.SnapshotParameters;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.scene.transform.Scale;
import javafx.stage.Stage;
import javafx.stage.Window;
import javax.imageio.ImageIO;

/**
 * Drives the real app on demo data and saves every screen the demo video needs as a 1920x1080 PNG.
 * Run from target/demo-capture (so the app opens that folder's data/). Throwaway tooling, not part of the app.
 */
public class Capture {
    static final double SCALE = 3.0; // 1280x720 window -> 3840x2160 PNG, sharp enough for 2x close-ups in a 1080p film
    static Path out;
    static POSCAFE app;
    static Stage stage;
    static Scene view;

    public static void main(String[] args) throws Exception {
        out = Path.of(args[0]);
        Path photos = Path.of(args[1]);
        Files.createDirectories(out);
        CountDownLatch ready = new CountDownLatch(1);
        Platform.startup(() -> {
            stage = new Stage();
            app = new POSCAFE();
            app.start(stage);
            stage.setWidth(1280);
            stage.setHeight(720);
            ready.countDown();
        });
        ready.await();
        pause(800);
        fx(() -> { // tiling window managers ignore the window size, so render the app into an off-screen 1280x720 scene
            Parent root = stage.getScene().getRoot();
            stage.getScene().setRoot(new javafx.scene.layout.Pane());
            view = new Scene(root, 1280, 720);
            Main.Styles.install(view);
            app.getAccounts().add("owner", "owner1234", Role.ADMIN);
            app.getAccounts().add("maria", "1234", Role.STAFF);
            app.getAccounts().add("jun", "1234", Role.STAFF);
            app.getAccounts().remove("admin", null);
        });
        try {
            run(photos);
        } catch (Throwable t) {
            t.printStackTrace();
            Runtime.getRuntime().halt(1); // Platform.exit with a dialog still open crashes the GTK backend
        }
        Runtime.getRuntime().halt(0);
    }

    static void run(Path photos) throws Exception {
        // 01 sign-in
        fx(app::showLogIn);
        shot("01-login");

        // 02 first-run setup (on the demo copy): business, theme, accounts
        Object setup = fx(() -> new Setup.SetupScreen(app));
        fx(() -> call(app, "showScreen", setup, null));
        shot("02-setup-business");
        fx(() -> call(setup, "show", 1));
        shot("02-setup-theme");
        fx(() -> {
            call(setup, "show", 2);
            ((TextField) field(setup, "adminUser")).setText("owner");
            ((PasswordField) field(setup, "adminPass")).setText("owner1234");
            ((PasswordField) field(setup, "adminConfirm")).setText("owner1234");
            ((TextField) field(setup, "staffUser")).setText("maria");
            ((PasswordField) field(setup, "staffPass")).setText("1234");
        });
        shot("02-setup-accounts");

        // 03 staff POS: menu, options for a Spanish Latte, the order
        fx(() -> app.login("maria", "1234"));
        shot("03-pos-menu");
        themes("10-theme-pos");
        fireAsync(b -> "Add Spanish Latte".equals(b.getAccessibleText()));
        Window options = waitModal();
        fx(() -> {
            toggle(options, "Large");
            toggle(options, "Iced");
            toggle(options, "Oat milk");
            TextField note = find(options.getScene().getRoot(), TextField.class, t -> t.getPromptText() != null && t.getPromptText().startsWith("e.g. less ice"));
            note.setText("For Ana, less ice");
        });
        shot("03-pos-options");
        fx(() -> button(options.getScene().getRoot(), b -> b.getText() != null && b.getText().startsWith("Add to Order")).fire());
        waitClosed(options);
        fireAsync(b -> "Add Croissant".equals(b.getAccessibleText())); // pastries have no options
        pause(300);
        shot("03-pos-order");

        // 04 payment, change, receipt
        fx(() -> button(view.getRoot(), b -> "Proceed to Checkout".equals(b.getText())).fire());
        fx(() -> find(view.getRoot(), TextField.class, t -> "0.00".equals(t.getPromptText())).setText("500"));
        shot("04-payment");
        fireAsync(b -> b.getText() != null && b.getText().startsWith("Complete Payment"));
        Window done = waitModal();
        shot("04-payment-done");
        fx(() -> button(done.getScene().getRoot(), b -> "Print Receipt".equals(b.getText())).fire());
        waitClosed(done);
        Window receipt = waitModal();
        shot("04-receipt");
        fx(() -> button(receipt.getScene().getRoot(), b -> "Close".equals(b.getText())).fire());
        waitClosed(receipt);

        // 05 admin inventory: add a product with an uploaded photo
        fx(() -> { app.showLogIn(); app.login("owner", "owner1234"); app.showInventoryScreen(); });
        shot("05-inventory");
        tall("05-inventory-tall", 1500);
        fireAsync(b -> "Add New Product".equals(b.getText()));
        Window product = waitModal();
        Path ube = firstExisting(photos, "ube-latte");
        fx(() -> {
            Parent root = product.getScene().getRoot();
            find(root, TextField.class, t -> "e.g. Spanish Latte".equals(t.getPromptText())).setText("Ube Latte");
            find(root, TextField.class, t -> "0.00".equals(t.getPromptText())).setText("175");
            find(root, javafx.scene.control.TextArea.class, t -> true).setText("Purple yam, espresso and milk.");
            List<TextField> numbers = all(root, TextField.class, t -> t.getPromptText() == null || t.getPromptText().isEmpty());
            numbers.get(0).setText("40"); // stock
            if (ube != null) {
                String stored = ProductImages.importImage(ube);
                @SuppressWarnings("unchecked") ComboBox<String> image = find(root, ComboBox.class, c -> c.getItems().contains(""));
                image.getItems().add(1, stored);
                image.setValue(stored);
            }
        });
        shot("05-product-add");
        fx(() -> button(product.getScene().getRoot(), b -> "Save Product".equals(b.getText())).fire());
        waitClosed(product);
        shot("05-inventory-added");

        // 06 forgot password ticket, then admin reset
        fx(() -> {
            app.showLogIn();
            find(view.getRoot(), TextField.class, t -> "e.g. admin".equals(t.getPromptText())).setText("maria");
        });
        fireAsync(b -> "Forgot password?".equals(b.getText()));
        Window forgot = waitModal();
        fx(() -> find(forgot.getScene().getRoot(), TextField.class, t -> t.getPromptText() != null && t.getPromptText().startsWith("Optional")).setText("Morning shift"));
        shot("06-forgot");
        fx(() -> button(forgot.getScene().getRoot(), b -> "Send Request".equals(b.getText())).fire());
        waitClosed(forgot);
        Window sent = waitModal();
        shot("06-forgot-sent");
        fx(() -> button(sent.getScene().getRoot(), b -> "OK".equals(b.getText())).fire());
        waitClosed(sent);
        fx(() -> { app.login("owner", "owner1234"); app.showAccountsScreen(); });
        shot("06-accounts-ticket");
        fireAsync(b -> "Reset PIN".equals(b.getText()) && b.getStyleClass().contains("btn-primary"));
        Window reset = waitModal();
        fx(() -> find(reset.getScene().getRoot(), PasswordField.class, p -> true).setText("5678"));
        shot("06-reset");
        fx(() -> button(reset.getScene().getRoot(), b -> "Save".equals(b.getText())).fire());
        waitClosed(reset);
        shot("06-accounts-done");
        tall("06-accounts-tall", 1100);

        // 07 staff More: hover pencil, picture dialog, picture set, theme switch
        fx(() -> { app.showLogIn(); app.login("maria", "5678"); app.showMoreScreen(); });
        shot("07-more");
        tall("07-more-tall", 1250);
        fx(() -> { // the pencil only shows on hover; force it on for the still
            Label pencil = find(view.getRoot(), Label.class, l -> l.getStyle().contains("rgba(0, 0, 0, 0.55)"));
            pencil.visibleProperty().unbind();
            pencil.setVisible(true);
        });
        shot("07-more-hover");
        fireAsync(b -> "Change profile picture".equals(b.getAccessibleText()));
        Window picture = waitModal();
        shot("07-picture-dialog");
        Path face = firstExisting(photos, "barista");
        if (face != null) {
            fx(() -> app.getSettings().setAvatar("maria", face));
            fx(() -> button(picture.getScene().getRoot(), b -> "Done".equals(b.getText())).fire());
            waitClosed(picture);
            fireAsync(b -> "Change profile picture".equals(b.getAccessibleText()));
            Window again = waitModal();
            shot("07-picture-set");
            fx(() -> button(again.getScene().getRoot(), b -> "Done".equals(b.getText())).fire());
            waitClosed(again);
        } else {
            fx(() -> button(picture.getScene().getRoot(), b -> "Done".equals(b.getText())).fire());
            waitClosed(picture);
        }
        shot("07-more-avatar");
        fx(() -> { app.setTheme(POSCAFE.Theme.LATTE); restyle(); app.showMoreScreen(); });
        shot("07-more-latte");
        tall("07-more-latte-tall", 1250);
        fx(() -> { app.setTheme(POSCAFE.Theme.ESPRESSO); restyle(); app.showMoreScreen(); });

        // 08 Sales and Close Shift
        fx(() -> { app.showHistoryScreen(); });
        shot("08-sales");
        tall("08-sales-tall", 1300);
        fireAsync(b -> "Close Shift".equals(b.getText()));
        Window close = waitModal();
        fx(() -> { // count a little over the expected cash, so the over/short line has something to show
            Label expected = all(close.getScene().getRoot(), Label.class, l -> l.getText() != null && l.getText().startsWith("₱")).getLast();
            String amount = expected.getText().replace("₱", "").replace(",", "");
            find(close.getScene().getRoot(), TextField.class, t -> "0.00".equals(t.getPromptText()))
                .setText(new java.math.BigDecimal(amount).add(java.math.BigDecimal.valueOf(20)).toPlainString());
        });
        shot("08-close-shift");
        fx(() -> button(close.getScene().getRoot(), b -> "Close Shift".equals(b.getText())).fire());
        waitClosed(close);
        Window report = waitModal();
        shot("08-shift-report");
        fx(() -> button(report.getScene().getRoot(), b -> "Close".equals(b.getText())).fire());
        waitClosed(report);

        // 09 Reports
        fx(() -> { app.showLogIn(); app.login("owner", "owner1234"); app.showReportsScreen(); });
        shot("09-reports");
        tall("09-reports-tall", 1700);

        // 11 admin Order History: selected order, void confirmation (cancelled)
        fx(() -> { app.showHistoryScreen(); });
        shot("11-history");
        tall("11-history-tall", 1400);
        fireAsync(b -> "Void Order".equals(b.getText()));
        Window voidIt = waitModal();
        shot("11-void");
        fx(() -> button(voidIt.getScene().getRoot(), b -> "Cancel".equals(b.getText())).fire());
        waitClosed(voidIt);

        // 12 admin Settings, then the same screen in every theme
        fx(() -> { app.showSettingsScreen(); });
        shot("12-settings");
        tall("12-settings-tall", 1400);
        for (POSCAFE.Theme t : POSCAFE.Theme.values()) {
            fx(() -> { app.setTheme(t); restyle(); app.showSettingsScreen(); });
            tall("12-settings-" + t.name().toLowerCase(), 1400);
        }
        fx(() -> { app.setTheme(POSCAFE.Theme.ESPRESSO); restyle(); });
        fx(app::showLogIn);
        for (POSCAFE.Theme t : POSCAFE.Theme.values()) {
            fx(() -> { app.setTheme(t); restyle(); app.showLogIn(); });
            shot("13-login-" + t.name().toLowerCase());
        }
        fx(() -> { app.setTheme(POSCAFE.Theme.ESPRESSO); restyle(); });
    }

    /** The current screen in each of the four themes, then back to Espresso. */
    static void themes(String name) throws Exception {
        for (POSCAFE.Theme t : POSCAFE.Theme.values()) {
            fx(() -> { app.setTheme(t); restyle(); });
            shot(name + "-" + t.name().toLowerCase());
        }
        fx(() -> { app.setTheme(POSCAFE.Theme.ESPRESSO); restyle(); });
    }

    /** The current screen in a taller window, so content below the fold is in the picture. */
    static void tall(String name, int height) throws Exception {
        pause(450);
        fx(() -> {
            Parent root = view.getRoot();
            view.setRoot(new javafx.scene.layout.Pane());
            Scene t = new Scene(root, 1280, height);
            Main.Styles.install(t); // theme variables live in the scene root's inline style
            restyle(root);
            root.applyCss();
            root.layout();
            ImageIO.write(toImage(snap(t)), "png", out.resolve(name + ".png").toFile());
            t.setRoot(new javafx.scene.layout.Pane());
            view.setRoot(root);
            restyle(root);
            return null;
        });
        System.out.println("captured " + name);
    }

    // ---- snapshots ----

    /** Saves the main window, with any open dialog drawn on top where it sits, plus the dialog alone. */
    static void shot(String name) throws Exception {
        pause(450);
        fx(() -> {
            BufferedImage main = toImage(snap(view));
            Window modal = openModal();
            if (modal != null) {
                BufferedImage card = toImage(snap(modal.getScene()));
                java.awt.Graphics2D g = main.createGraphics();
                g.drawImage(card, (main.getWidth() - card.getWidth()) / 2, (main.getHeight() - card.getHeight()) / 2, null);
                g.dispose();
                ImageIO.write(card, "png", out.resolve(name + "-dialog.png").toFile());
            }
            ImageIO.write(main, "png", out.resolve(name + ".png").toFile());
            return null;
        });
        System.out.println("captured " + name);
    }

    static WritableImage snap(Scene scene){
        SnapshotParameters p = new SnapshotParameters();
        p.setTransform(new Scale(SCALE, SCALE));
        p.setFill(javafx.scene.paint.Color.TRANSPARENT);
        // Clip to the window: a screen taller than the window would otherwise make a taller image.
        p.setViewport(new javafx.geometry.Rectangle2D(0, 0, scene.getWidth() * SCALE, scene.getHeight() * SCALE));
        return scene.getRoot().snapshot(p, null);
    }

    static BufferedImage toImage(WritableImage img){
        int w = (int) img.getWidth(), h = (int) img.getHeight();
        int[] argb = new int[w * h];
        PixelReader r = img.getPixelReader();
        r.getPixels(0, 0, w, h, javafx.scene.image.PixelFormat.getIntArgbInstance(), argb, 0, w);
        BufferedImage b = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        b.setRGB(0, 0, w, h, argb, 0, w);
        return b;
    }

    // ---- driving the UI ----

    interface FxCall<T> { T call() throws Exception; }
    interface FxRun { void run() throws Exception; }

    static <T> T fx(FxCall<T> call) throws Exception {
        Object[] result = new Object[2];
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try { result[0] = call.call(); } catch (Throwable t) { result[1] = t; }
            done.countDown();
        });
        if (!done.await(20, TimeUnit.SECONDS)) throw new IllegalStateException("FX call blocked (did it open a dialog? use fireAsync)");
        if (result[1] instanceof Exception e) throw e;
        if (result[1] instanceof Error e) throw e;
        @SuppressWarnings("unchecked") T t = (T) result[0];
        return t;
    }

    static void fx(FxRun run) throws Exception {
        fx(() -> { run.run(); return null; });
    }

    /** Clicks a button that opens a dialog: the click blocks inside showAndWait, so do not wait for it. */
    static void fireAsync(Predicate<ButtonBase> which) throws Exception {
        Button[] target = new Button[1];
        fx(() -> { target[0] = button(topRoot(), which); });
        Platform.runLater(target[0]::fire);
        pause(250);
    }

    static Parent topRoot(){
        Window modal = openModal();
        return (modal != null ? modal.getScene() : view).getRoot();
    }

    static Window openModal(){
        for (Window w : Window.getWindows()){
            if (w != stage && w.isShowing() && w instanceof Stage) return w;
        }
        return null;
    }

    static Window waitModal() throws Exception {
        for (int i = 0; i < 100; i++){
            Window w = fx(Capture::openModal);
            if (w != null) { pause(300); return w; }
            pause(100);
        }
        throw new IllegalStateException("No dialog opened");
    }

    static void waitClosed(Window w) throws Exception {
        for (int i = 0; i < 100 && fx(w::isShowing); i++) pause(100);
        pause(250);
    }

    static Button button(Parent root, Predicate<ButtonBase> which){
        return find(root, Button.class, which::test);
    }

    static void toggle(Window w, String prefix){
        find(w.getScene().getRoot(), ToggleButton.class, t -> t.getText() != null && t.getText().startsWith(prefix)).setSelected(true);
    }

    static <T extends Node> T find(Parent root, Class<T> type, Predicate<T> which){
        List<T> found = all(root, type, which);
        if (found.isEmpty()) throw new IllegalStateException("Not found: " + type.getSimpleName());
        return found.get(0);
    }

    static <T extends Node> List<T> all(Parent root, Class<T> type, Predicate<T> which){
        List<T> found = new ArrayList<>();
        walk(root, type, which, found);
        return found;
    }

    private static <T extends Node> void walk(Node node, Class<T> type, Predicate<T> which, List<T> found){
        if (type.isInstance(node) && which.test(type.cast(node))) found.add(type.cast(node));
        if (node instanceof javafx.scene.control.ButtonBase b && b.getGraphic() != null) walk(b.getGraphic(), type, which, found);
        if (node instanceof javafx.scene.control.ScrollPane s && s.getContent() != null) walk(s.getContent(), type, which, found);
        if (node instanceof Parent p) for (Node child : p.getChildrenUnmodifiable()) walk(child, type, which, found);
    }

    // ---- reflection into private setup/screen methods (throwaway tooling only) ----

    static Object call(Object target, String method, Object... args) throws Exception {
        for (Class<?> c = target.getClass(); c != null; c = c.getSuperclass()){
            for (java.lang.reflect.Method m : c.getDeclaredMethods()){
                if (m.getName().equals(method) && m.getParameterCount() == args.length) {
                    m.setAccessible(true);
                    return m.invoke(target, args);
                }
            }
        }
        throw new NoSuchMethodException(method);
    }

    static Object field(Object target, String name) throws Exception {
        java.lang.reflect.Field f = target.getClass().getDeclaredField(name);
        f.setAccessible(true);
        return f.get(target);
    }

    /** Styles.setTheme only restyles windows; the off-screen scene has none, so restyle it by hand. */
    static void restyle() throws Exception {
        restyle(view.getRoot());
    }

    static void restyle(Node node) throws Exception {
        java.lang.reflect.Method m = Main.Styles.class.getDeclaredMethod("restyleTree", Node.class);
        m.setAccessible(true);
        m.invoke(null, node);
    }

    static Path firstExisting(Path dir, String base){
        for (String ext : new String[]{"jpg", "jpeg", "png"}){
            Path p = dir.resolve(base + "." + ext);
            if (Files.exists(p)) return p;
        }
        return null;
    }

    static void pause(long ms) throws InterruptedException {
        Thread.sleep(ms);
    }
}
