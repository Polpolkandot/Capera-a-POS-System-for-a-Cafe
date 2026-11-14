package Login;

import Main.POSCAFE.CsvStore;
import Main.POSCAFE.UI;
import Main.POSCAFE;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Base64;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import javafx.geometry.Insets;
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
import javafx.scene.shape.Rectangle;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class LogInScreen extends Main.POSCAFE.Screen{
    @Override
    public String getTitle(){
        return "Sign In";
    }

    public LogInScreen(POSCAFE app){
        super(app, new StackPane());

        ImageView logoView = new ImageView(new Image("/logo.png"));
        logoView.setFitWidth(64);
        logoView.setFitHeight(64);
        Rectangle logoClip = new Rectangle(64, 64);
        logoClip.setArcWidth(64);
        logoClip.setArcHeight(64);
        logoView.setClip(logoClip);

        Label title = UI.label("Sign In to CaPera", "display");
        Label subtitle = UI.label("Enter your staff credentials to unlock the register.", "muted");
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

        Button loginButton = new Button("Sign In  →");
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

        Label footer = UI.label("CaPera POS v2.4.0", "muted", "small");
        VBox page = new VBox(18, card, footer);
        page.setAlignment(Pos.CENTER);

        root.setBackground(new Background(new BackgroundImage(new Image("/loginBackground.jpg"),
            BackgroundRepeat.NO_REPEAT, BackgroundRepeat.NO_REPEAT, BackgroundPosition.CENTER,
            new BackgroundSize(1, 1, true, true, false, true))));
        StackPane shade = new StackPane(page);
        shade.getStyleClass().add("dim");
        root.getChildren().add(shade);
    }

    public static enum Permission {
        TENDER("Tender"),
        HISTORY("History"),
        CATALOG("Catalog"),
        SETTINGS("Settings");

        private final String label;

        Permission(String label){
            this.label = label;
        }

        public String getLabel(){
            return label;
        }
    }

    public static class Account {
        private static final int ITERATIONS = 120000;

        private final String username;
        private final String salt;
        private final String passwordHash;
        private final Role role;
        private final EnumSet<Permission> permissions;

        public Account(String username, String salt, String passwordHash, Role role, Set<Permission> permissions){
            this.username = username;
            this.salt = salt;
            this.passwordHash = passwordHash;
            this.role = role;
            this.permissions = permissions.isEmpty() ? EnumSet.noneOf(Permission.class) : EnumSet.copyOf(permissions);
        }

        public static Account create(String username, String password, Role role, Set<Permission> permissions){
            byte[] saltBytes = new byte[16];
            new SecureRandom().nextBytes(saltBytes);
            String salt = Base64.getEncoder().encodeToString(saltBytes);
            return new Account(username, salt, hash(password, salt), role, permissions);
        }

        public boolean checkPassword(String password){
            byte[] expected = Base64.getDecoder().decode(passwordHash);
            byte[] actual = Base64.getDecoder().decode(hash(password, salt));
            return MessageDigest.isEqual(expected, actual);
        }

        public boolean can(Permission permission){
            return role == Role.ADMIN || permissions.contains(permission);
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

        public Set<Permission> getPermissions(){
            return EnumSet.copyOf(permissions);
        }

        public String getSalt(){
            return salt;
        }

        public String getPasswordHash(){
            return passwordHash;
        }

        public String getPermissionsText(){
            if (isAdmin()) return "All";
            if (permissions.isEmpty()) return "None";
            StringBuilder text = new StringBuilder();
            for (Permission p : permissions){
                if (text.length() > 0) text.append(", ");
                text.append(p.getLabel());
            }
            return text.toString();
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
        ADMIN("ADMIN (Full Access)"),
        STAFF("STAFF (Cashier & Barista)");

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
        public AccountStore(Path dataDir){
            super(dataDir.resolve("accounts.csv"));
            load();
            if (items.isEmpty()) {

                items.add(Account.create("admin", "admin123", Role.ADMIN, EnumSet.allOf(Permission.class)));
                save();
            }
        }

        @Override
        protected Account fromRow(String[] row){
            Set<Permission> permissions = EnumSet.noneOf(Permission.class);
            if (!row[4].isEmpty()) {
                for (String p : row[4].split(";")){
                    permissions.add(Permission.valueOf(p));
                }
            }
            return new Account(row[0], row[1], row[2], Role.valueOf(row[3]), permissions);
        }

        @Override
        protected String[] toRow(Account a){
            StringBuilder permissions = new StringBuilder();
            for (Permission p : a.getPermissions()){
                if (permissions.length() > 0) permissions.append(';');
                permissions.append(p.name());
            }
            return new String[]{a.getUsername(), a.getSalt(), a.getPasswordHash(), a.getRole().name(), permissions.toString()};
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

        public String add(String username, String password, Role role, Set<Permission> permissions){
            if (username == null || username.isBlank()) return "Please enter a username.";
            if (username.contains(",") || username.contains(" ")) return "Username cannot contain spaces or commas.";
            if (find(username) != null) return "Username \"" + username + "\" already exists.";
            if (password == null || password.length() < 4) return "PIN / password must be at least 4 characters.";
            if (role == Role.STAFF && permissions.isEmpty()) return "Select at least one permission for a staff account.";
            items.add(Account.create(username.trim(), password, role, permissions));
            save();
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
