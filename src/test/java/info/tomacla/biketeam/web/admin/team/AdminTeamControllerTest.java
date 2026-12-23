package info.tomacla.biketeam.web.admin.team;

import info.tomacla.biketeam.service.export.AllTeamsArchiveExporter;
import info.tomacla.biketeam.web.ControllerTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.io.OutputStream;
import java.util.List;

import static org.hamcrest.Matchers.matchesPattern;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

public class AdminTeamControllerTest {

    @Test
    public void testExportIsAZipAttachment() throws Exception {
        final AllTeamsArchiveExporter exporter = mock(AllTeamsArchiveExporter.class);
        when(exporter.teamIds()).thenReturn(List.of("a"));
        when(exporter.write(eq(List.of("a")), any())).thenAnswer(i -> {
            i.<OutputStream>getArgument(1).write("zip".getBytes());
            return new AllTeamsArchiveExporter.Result(1, List.of());
        });
        final AdminTeamController controller = new AdminTeamController();
        ReflectionTestUtils.setField(controller, "allTeamsArchiveExporter", exporter);
        final MockMvc mockMvc = ControllerTestSupport.mockMvc(controller);

        mockMvc.perform(get("/admin/teams/export"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/zip"))
                .andExpect(content().string("zip"))
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(header().string("Content-Disposition",
                        matchesPattern("attachment; filename=\"biketeam-groupes-\\d{4}-\\d{2}-\\d{2}\\.zip\"")));
    }

}
