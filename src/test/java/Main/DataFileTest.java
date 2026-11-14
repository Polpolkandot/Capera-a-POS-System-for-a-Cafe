package Main;
import Main.POSCAFE.DataFile;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DataFileTest {
    @TempDir
    Path dir;

    @Test
    void roundTripsCommasQuotesAndEmptyFields(){
        String[] row = {"PAS-9", "Ham, Egg \"Special\"", "", "99.50"};
        DataFile file = new DataFile(dir.resolve("x.csv"));
        file.writeRows(List.<String[]>of(row));

        List<String[]> read = file.readRows();
        assertEquals(1, read.size());
        assertArrayEquals(row, read.get(0));
    }

    @Test
    void missingFileReadsAsEmpty(){
        assertEquals(0, new DataFile(dir.resolve("none.csv")).readRows().size());
    }
}
