package Login;

import Main.POSCAFE.CsvStore;
import Main.POSCAFE.UI;
import Main.POSCAFE;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundImage;
import javafx.scene.layout.BackgroundPosition;
import javafx.scene.layout.BackgroundRepeat;
import javafx.scene.layout.BackgroundSize;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class LogInScreen extends Main.POSCAFE.Screen{
    @Override
    public String getTitle(){
        return "Sign In";
    }

    public LogInScreen(POSCAFE app){
        super(app, new StackPane());

        ImageView logoView = app.logoView(64);

        Label title = UI.label("Sign-in to " + app.getSettings().getBusinessName(), "display");
        title.setWrapText(true);
        Label subtitle = UI.label("Staff open the register; admins manage the business.", "muted");
        VBox header = new VBox(10, logoView, title, subtitle);
        header.setAlignment(Pos.CENTER);

        TextField inputUser = new TextField();
        inputUser.setPromptText("e.g. admin");

        PasswordField inputPass = new PasswordField();
        inputPass.setPromptText("Enter password");
        StackPane passwordStack = UI.revealable(inputPass);

        Label errorLabel = UI.label("", "error-text");
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);

        Button loginButton = new Button("Sign In  \u2192");
        loginButton.getStyleClass().add("btn-primary");
        loginButton.setMaxWidth(Double.MAX_VALUE);
        loginButton.setOnAction(e -> {
            if (!app.login(inputUser.getText().trim(), inputPass.getText())) {
                errorLabel.setText("Incorrect username or password.");
                errorLabel.setVisible(true);
                errorLabel.setManaged(true);
                inputPass.clear();
                inputPass.requestFocus();
            }
        });

        inputUser.setOnAction(e -> loginButton.fire());
        inputPass.setOnAction(e -> loginButton.fire());

        VBox card = new VBox(18, header, UI.divider(),
            UI.field("Username", inputUser),
            UI.field("Password", passwordStack),
            errorLabel, loginButton);
        card.getStyleClass().add("modal");
        card.setMaxWidth(440);
        card.setMaxHeight(VBox.USE_PREF_SIZE);

        Label footer = UI.label("Powered by CaPera POS v2.4.0", "on-photo", "small");
        VBox page = new VBox(18, card, footer);
        page.setAlignment(Pos.CENTER);

        root.setBackground(new Background(new BackgroundImage(new Image("/loginBackground.jpg"),
            BackgroundRepeat.NO_REPEAT, BackgroundRepeat.NO_REPEAT, BackgroundPosition.CENTER,
            new BackgroundSize(1, 1, true, true, false, true))));
        StackPane shade = new StackPane(page);
        shade.getStyleClass().add("dim");
        root.getChildren().add(shade);
    }

    public static class Account {
        private static final int ITERATIONS = 120000;

        private final String username;
        private final String salt;
        private final String passwordHash;
        private final Role role;

        public Account(String username, String salt, String passwordHash, Role role){
            this.username = username;
            this.salt = salt;
            this.passwordHash = passwordHash;
            this.role = role;
        }

        public static Account create(String username, String password, Role role){
            byte[] saltBytes = new byte[16];
            new SecureRandom().nextBytes(saltBytes);
            String salt = Base64.getEncoder().encodeToString(saltBytes);
            return new Account(username, salt, hash(password, salt), role);
        }

        public boolean checkPassword(String password){
            byte[] expected = Base64.getDecoder().decode(passwordHash);
            byte[] actual = Base64.getDecoder().decode(hash(password, salt));
            return MessageDigest.isEqual(expected, actual);
        }

        public boolean isAdmin(){
            return role == Role.ADMIN;
        }

        public String getUsername(){
            return username;
        }

        public Role getRole(){
            return role;
        }

        public String getSalt(){
            return salt;
        }

        public String getPasswordHash(){
            return passwordHash;
        }

        private static String hash(String password, String salt){
            try {
                PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), Base64.getDecoder().decode(salt), ITERATIONS, 256);
                byte[] hashed = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
                return Base64.getEncoder().encodeToString(hashed);
            } catch (GeneralSecurityException e) {
                throw new IllegalStateException("Password hashing unavailable", e);
            }
        }
    }

    public static enum Role {
        ADMIN("Admin (accounts, menu, sales history, settings)"),
        STAFF("Staff (POS, shift & today's sales)");

        private final String label;

        Role(String label){
            this.label = label;
        }

        public String getLabel(){
            return label;
        }

        public static Role fromLabel(String label){
            for (Role r : values()){
                if (r.label.equals(label)) return r;
            }
            return STAFF;
        }
    }

    public static class AccountStore extends CsvStore<Account> {
        public static final String DEFAULT_ADMIN = "admin";
        public static final String DEFAULT_PASSWORD = "admin123";

        public AccountStore(Path dataDir){
            super(dataDir.resolve("accounts.csv"));
            load();
            if (items.isEmpty()) {

                items.add(Account.create(DEFAULT_ADMIN, DEFAULT_PASSWORD, Role.ADMIN));
                save();
            }
        }

        @Override
        protected Account fromRow(String[] row){
            // Older files have a 5th "permissions" column; the role alone decides access now, so it is ignored.
            return new Account(row[0], row[1], row[2], Role.valueOf(row[3]));
        }

        @Override
        protected String[] toRow(Account a){
            return new String[]{a.getUsername(), a.getSalt(), a.getPasswordHash(), a.getRole().name()};
        }

        public Account authenticate(String username, String password){
            Account account = find(username);
            if (account != null && account.checkPassword(password)) return account;
            return null;
        }

        public Account find(String username){
            for (Account a : items){
                if (a.getUsername().equalsIgnoreCase(username)) return a;
            }
            return null;
        }

        public String add(String username, String password, Role role){
            if (username == null || username.isBlank()) return "Please enter a username.";
            if (username.contains(",") || username.contains(" ")) return "Username cannot contain spaces or commas.";
            if (find(username) != null) return "Username \"" + username + "\" already exists.";
            String error = checkPassword(password);
            if (error != null) return error;
            items.add(Account.create(username.trim(), password, role));
            save();
            return null;
        }

        private static String checkPassword(String password){
            return password == null || password.length() < 4 ? "PIN / password must be at least 4 characters." : null;
        }

        public String resetPassword(String username, String password){
            Account account = find(username);
            if (account == null) return "Account not found.";
            String error = checkPassword(password);
            if (error != null) return error;
            items.set(items.indexOf(account), Account.create(account.getUsername(), password, account.getRole()));
            save();
            return null;
        }

        /** True while the factory admin/admin123 login still works, i.e. the system has not been secured yet. */
        public boolean hasDefaultAdmin(){
            return authenticate(DEFAULT_ADMIN, DEFAULT_PASSWORD) != null;
        }

        /**
         * First-time setup: creates the owner's admin account and removes the factory admin/admin123 login.
         * Returns an error message (nothing changes) or null.
         */
        public String claimAdmin(String username, String password){
            Account factory = authenticate(DEFAULT_ADMIN, DEFAULT_PASSWORD);
            boolean reusingName = factory != null && factory.getUsername().equalsIgnoreCase(username == null ? "" : username.trim());
            if (reusingName) {
                String error = checkPassword(password);
                if (error != null) return error;
                if (password.equals(DEFAULT_PASSWORD)) return "Choose a password other than the default.";
                return resetPassword(factory.getUsername(), password);
            }
            String error = add(username == null ? "" : username.trim(), password, Role.ADMIN);
            if (error != null) return error;
            if (factory != null) {
                items.remove(factory);
                save();
            }
            return null;
        }

        public String remove(String username, Account currentUser){
            Account account = find(username);
            if (account == null) return "Account not found.";
            if (currentUser != null && account.getUsername().equals(currentUser.getUsername())) return "You cannot remove your own account.";
            if (account.isAdmin() && adminCount() <= 1) return "Cannot remove the last admin account.";
            items.remove(account);
            save();
            return null;
        }

        private int adminCount(){
            int count = 0;
            for (Account a : items){
                if (a.isAdmin()) count++;
            }
            return count;
        }
    }
}
