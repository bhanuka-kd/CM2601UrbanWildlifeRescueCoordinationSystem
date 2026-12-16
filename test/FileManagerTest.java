import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FileManagerTest {

    @TempDir
    Path tempDir;

    private Path incidentFile;
    private Path teamFile;
    private FileManager fileManager;

    @BeforeEach
    void setUp() {
        incidentFile = tempDir.resolve("incidents.csv");
        teamFile = tempDir.resolve("teams.csv");
        fileManager = new FileManager(incidentFile.toString(), teamFile.toString());
    }

    private RescueTeam birdTeam() {
        return new RescueTeam("TEAM-A", List.of("Kamal", "Ayesha"), List.of("BIRD"),
                List.of("FIRST_AID"), List.of("LADDER"), TeamStatus.AVAILABLE, 2);
    }

    @Test
    void savedDataLoadsBackTheSame() throws IOException {
        IncidentManager incidents = new IncidentManager();
        TeamManager teams = new TeamManager();
        teams.registerTeam(birdTeam());
        RescueIncident assigned = incidents.createIncident("BIRD", "INJURED", "Galle Road", 1, true,
                "HIGH", List.of("LADDER"), "Nimal Perera", "0771234567");
        incidents.createIncident("MAMMAL", "DISPLACED", "Viharamahadevi Park", 1, false, "LOW",
                new ArrayList<>(), "Ayesha Silva", "0712345678");
        teams.assignTeam(assigned, "TEAM-A");

        fileManager.saveIncidents(incidents.getAllIncidents());
        fileManager.saveTeams(teams.getAllTeams());

        IncidentManager loadedIncidents = new IncidentManager();
        TeamManager loadedTeams = new TeamManager();
        assertEquals(1, fileManager.loadTeams(loadedTeams));
        assertEquals(2, fileManager.loadIncidents(loadedIncidents, loadedTeams));
        for (RescueIncident original : incidents.getAllIncidents()) {
            assertEquals(original.toCsvRow(), loadedIncidents.getIncident(original.getId()).toCsvRow());
        }
        assertEquals(1, loadedTeams.getTeam("TEAM-A").getActiveIncidents());
        assertEquals(TeamStatus.ASSIGNED, loadedTeams.getTeam("TEAM-A").getStatus());
    }

    @Test
    void completedIncidentDoesNotCountInWorkloadAfterLoading() throws IOException {
        IncidentManager incidents = new IncidentManager();
        TeamManager teams = new TeamManager();
        teams.registerTeam(birdTeam());
        RescueIncident incident = incidents.createIncident("BIRD", "INJURED", "Galle Road", 1, false,
                "LOW", new ArrayList<>(), "Nimal Perera", "0771234567");
        teams.assignTeam(incident, "TEAM-A");
        teams.updateIncidentStatus(incident, IncidentStatus.IN_PROGRESS);
        teams.updateIncidentStatus(incident, IncidentStatus.RESCUED);
        fileManager.saveIncidents(incidents.getAllIncidents());
        fileManager.saveTeams(teams.getAllTeams());

        IncidentManager loadedIncidents = new IncidentManager();
        TeamManager loadedTeams = new TeamManager();
        fileManager.loadTeams(loadedTeams);
        fileManager.loadIncidents(loadedIncidents, loadedTeams);

        assertEquals(IncidentStatus.RESCUED, loadedIncidents.getIncident("INC-0001").getStatus());
        assertEquals(0, loadedTeams.getTeam("TEAM-A").getActiveIncidents());
        assertEquals(TeamStatus.AVAILABLE, loadedTeams.getTeam("TEAM-A").getStatus());
    }

    @Test
    void missingFilesLoadNothing() throws IOException {
        assertEquals(0, fileManager.loadTeams(new TeamManager()));
        assertEquals(0, fileManager.loadIncidents(new IncidentManager(), new TeamManager()));
    }

    @Test
    void badRowIsSkippedAndTheOriginalFileIsBackedUp() throws IOException {
        List<String> lines = List.of(FileManager.INCIDENT_HEADER,
                "INC-0001,BIRD,INJURED,Galle Road,1,YES,HIGH,LADDER,Nimal Perera,0771234567,80,CRITICAL,"
                        + "PENDING_ASSIGNMENT,",
                "INC-0002,BIRD,INJURED,Marine Drive,two,NO,LOW,NONE,Ayesha Silva,0712345678,30,MEDIUM,"
                        + "PENDING_ASSIGNMENT,");
        Files.write(incidentFile, lines);
        IncidentManager incidents = new IncidentManager();

        assertEquals(1, fileManager.loadIncidents(incidents, new TeamManager()));

        assertEquals(1, incidents.getAllIncidents().size());
        Path backup = tempDir.resolve("incidents_backup.csv");
        assertTrue(Files.exists(backup));
        assertEquals(lines, Files.readAllLines(backup));
    }

    @Test
    void badIncomingReportsAreRejectedAndDuplicatesIgnored() {
        IncidentManager incidents = new IncidentManager();
        String row = "BIRD,INJURED,Galle Road,1,YES,HIGH,LADDER,Nimal Perera,0771234567";
        fileManager.importIncomingReport(row, incidents);

        assertNull(fileManager.importIncomingReport(row, incidents));
        assertThrows(IllegalArgumentException.class,
                () -> fileManager.importIncomingReport("BIRD,INJURED,Galle Road,1,YES,HIGH", incidents));
        assertThrows(IllegalArgumentException.class, () -> fileManager.importIncomingReport(
                "BIRD,INJURED,Galle Road,two,YES,HIGH,NONE,Nimal Perera,0771234567", incidents));
        assertThrows(IllegalArgumentException.class, () -> fileManager.importIncomingReport(
                "BIRD,INJURED,Galle Road,1,MAYBE,HIGH,NONE,Nimal Perera,0771234567", incidents));
        assertEquals(1, incidents.getAllIncidents().size());
    }
}
