package info.tomacla.biketeam.service.export;

import com.fasterxml.jackson.databind.ObjectMapper;
import info.tomacla.biketeam.domain.team.Team;
import info.tomacla.biketeam.service.TeamService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipInputStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Archive de tous les groupes : une archive lisible par groupe, un groupe en echec n'arrete pas les autres.
 */
public class AllTeamsArchiveExporterTest {

    @TempDir
    Path tmp;

    private TeamService teamService;
    private TeamSnapshotBuilder builder;
    private EntityManager entityManager;
    private AllTeamsArchiveExporter exporter;

    @BeforeEach
    public void setUp() {
        teamService = mock(TeamService.class);
        builder = mock(TeamSnapshotBuilder.class);
        entityManager = mock(EntityManager.class);
        exporter = new AllTeamsArchiveExporter(teamService, new TeamArchiveExporter(builder, new ObjectMapper()), entityManager);
    }

    private Team team(String id) {
        final Team team = new Team();
        team.setId(id);
        when(teamService.get(id)).thenReturn(Optional.of(team));
        return team;
    }

    private void export(Team team) throws IOException {
        final Path path = tmp.resolve(team.getId() + ".gpx");
        Files.writeString(path, "<gpx>" + team.getId() + "</gpx>");
        final TeamExportFiles.ExportFile file = new TeamExportFiles.ExportFile(path, "map.gpx", TeamExportFiles.GPX_CONTENT_TYPE);
        final TeamSnapshot.FileRef ref = new TeamSnapshot.FileRef("GPX", "files/gpx/map.gpx", "map.gpx",
                file.contentType(), Files.size(path), "md5");
        final TeamSnapshot.Snapshot snapshot = new TeamSnapshot.Snapshot(1, "2026-12-23T10:00:00Z",
                new TeamSnapshot.SnapshotTeam(team.getId(), team.getId(), "Nantes", "FR", "2019-03-02", "PUBLIC",
                        "Europe/Paris", null, null, null),
                List.of(), List.of(new TeamSnapshot.SnapshotMap("map", "map", "Parcours", 42.0, "ROAD", 100, 100, null, null,
                null, null, List.of(), false, ref)), List.of(), List.of(), List.of(), List.of());
        when(builder.build(eq(team), any())).thenReturn(new TeamSnapshotBuilder.TeamExport(snapshot,
                List.of(new TeamSnapshotBuilder.ExportedFile(ref, file))));
    }

    private static Map<String, byte[]> unzip(byte[] content) throws IOException {
        final Map<String, byte[]> entries = new LinkedHashMap<>();
        try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(content), StandardCharsets.UTF_8)) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                entries.put(entry.getName(), zis.readAllBytes());
            }
        }
        return entries;
    }

    @Test
    public void testTeamIdsAreSorted() {
        final Team b = team("b");
        final Team a = team("a");
        when(teamService.list()).thenReturn(List.of(b, a));
        assertEquals(List.of("a", "b"), exporter.teamIds());
    }

    @Test
    public void testOneReadableArchivePerTeam() throws Exception {
        export(team("a"));
        export(team("b"));

        final ByteArrayOutputStream out = new ByteArrayOutputStream();
        assertEquals(new AllTeamsArchiveExporter.Result(2, List.of()), exporter.write(List.of("a", "b"), out));

        // lecture par le repertoire central, comme un gestionnaire d'archives
        final Path global = Files.write(tmp.resolve("global.zip"), out.toByteArray());
        try (ZipFile zip = new ZipFile(global.toFile())) {
            assertEquals(List.of("a.zip", "b.zip"), zip.stream().map(ZipEntry::getName).toList());
            for (String id : List.of("a", "b")) {
                final Path inner = Files.write(tmp.resolve(id + ".zip"), zip.getInputStream(zip.getEntry(id + ".zip")).readAllBytes());
                try (ZipFile teamZip = new ZipFile(inner.toFile())) {
                    assertEquals(List.of("README.txt", "team.json", "files/gpx/map.gpx"),
                            teamZip.stream().map(ZipEntry::getName).toList());
                    assertEquals("<gpx>" + id + "</gpx>", new String(
                            teamZip.getInputStream(teamZip.getEntry("files/gpx/map.gpx")).readAllBytes(), StandardCharsets.UTF_8));
                }
            }
        }
        verify(entityManager, times(2)).clear();
    }

    @Test
    public void testUnreadableTeamIsListedAndVanishedTeamIsSkipped() throws Exception {
        final Team broken = team("broken");
        when(builder.build(eq(broken), any())).thenThrow(new IllegalStateException("boom"));
        when(teamService.get("vanished")).thenReturn(Optional.empty());
        export(team("ok"));

        final ByteArrayOutputStream out = new ByteArrayOutputStream();
        assertEquals(new AllTeamsArchiveExporter.Result(1, List.of("broken")),
                exporter.write(List.of("broken", "vanished", "ok"), out));

        final Map<String, byte[]> entries = unzip(out.toByteArray());
        assertEquals(List.of("ok.zip", "ERREURS.txt"), List.copyOf(entries.keySet()));
        final String errors = new String(entries.get("ERREURS.txt"), StandardCharsets.UTF_8);
        assertTrue(errors.contains("broken"));
        assertFalse(errors.contains("vanished"));
    }

    @Test
    public void testWriteErrorStopsTheExport() throws Exception {
        export(team("a"));
        final OutputStream closed = new OutputStream() {
            @Override
            public void write(int b) throws IOException {
                throw new IOException("Broken pipe");
            }
        };
        assertThrows(IOException.class, () -> exporter.write(List.of("a", "b"), closed));
        verify(teamService, never()).get("b");
    }

}
