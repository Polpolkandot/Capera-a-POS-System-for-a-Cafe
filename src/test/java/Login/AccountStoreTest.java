package Login;
import Login.LogInScreen.Account;
import Login.LogInScreen.AccountStore;
import Login.LogInScreen.Permission;
import Login.LogInScreen.Role;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.nio.file.Path;
import java.util.EnumSet;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AccountStoreTest {
    @TempDir
    Path dir;

    @Test
    void seedsDefaultAdminAndChecksPasswords(){
        AccountStore store = new AccountStore(dir);
        assertNotNull(store.authenticate("admin", "admin123"));
        assertNull(store.authenticate("admin", "wrong"));
    }

    @Test
    void staffOnlyGetsCheckedPermissionsAndPersists(){
        AccountStore store = new AccountStore(dir);
        assertNull(store.add("barista", "1234", Role.STAFF, EnumSet.of(Permission.TENDER)));

        Account staff = new AccountStore(dir).authenticate("barista", "1234");
        assertNotNull(staff);
        assertTrue(staff.can(Permission.TENDER));
        assertFalse(staff.can(Permission.CATALOG));
    }

    @Test
    void rejectsDuplicatesAndProtectsLastAdmin(){
        AccountStore store = new AccountStore(dir);
        assertNotNull(store.add("ADMIN", "1234", Role.STAFF, EnumSet.of(Permission.TENDER)));
        assertNotNull(store.add("nobody", "1234", Role.STAFF, EnumSet.noneOf(Permission.class)));
        assertNotNull(store.remove("admin", null));
    }
}
