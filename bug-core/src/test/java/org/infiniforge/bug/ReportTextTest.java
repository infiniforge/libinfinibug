package org.infiniforge.bug;
import org.junit.Test;
import static org.junit.Assert.*;
public class ReportTextTest {
    @Test public void newestEventsSurviveBeyondOldExporterLimit(){
        String text="old ".repeat(40000)+"é😀 latest-import-failure";
        String result=ReportText.tail(text,128*1024);
        assertTrue(result.endsWith("é😀 latest-import-failure"));
        assertTrue(result.getBytes(java.nio.charset.StandardCharsets.UTF_8).length<=128*1024);
        assertFalse(result.contains("�"));
    }
    @Test public void credentialsAndStorageLocationsAreRemoved(){
        String result=ReportText.redact("password=hunter token=abcdef ghp_123456789 sftp://bob:secret@server/game.bin");
        assertFalse(result.contains("hunter"));assertFalse(result.contains("abcdef"));assertFalse(result.contains("server"));
    }
    @Test public void rejectsInvalidRepository(){
        assertEquals("infiniforge/infiniplay",Repository.parse("infiniforge/infiniplay").fullName());
        assertThrows(IllegalArgumentException.class,()->Repository.parse("../bad"));
    }
}
