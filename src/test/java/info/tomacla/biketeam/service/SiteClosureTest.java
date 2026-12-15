package info.tomacla.biketeam.service;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

public class SiteClosureTest {

    @Test
    public void testNotAnnouncedWhenEmpty() {
        for (String value : new String[]{null, "", "   "}) {
            SiteClosure closure = new SiteClosure(value);
            assertFalse(closure.isAnnounced());
            assertNull(closure.getDate());
            assertEquals("", closure.getFormattedDate());
        }
    }

    @Test
    public void testAnnounced() {
        SiteClosure closure = new SiteClosure(" 2027-06-09 ");
        assertTrue(closure.isAnnounced());
        assertEquals(LocalDate.of(2027, 6, 9), closure.getDate());
        assertEquals("9 juin 2027", closure.getFormattedDate());
    }

    @Test
    public void testUnreadableDateFailsStartup() {
        assertThrows(IllegalStateException.class, () -> new SiteClosure("09/06/2027"));
    }

}
