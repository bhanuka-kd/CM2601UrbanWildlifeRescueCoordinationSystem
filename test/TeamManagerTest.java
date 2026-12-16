import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TeamManagerTest {

    private TeamManager teamManager;
    private RescueTeam birdTeam;
    private RescueTeam reptileTeam;

    @BeforeEach
    void setUp() {
        teamManager = new TeamManager();
        birdTeam = new RescueTeam("TEAM-A", List.of("Kamal"), List.of("BIRD"), List.of("FIRST_AID"),
                List.of("LADDER"), TeamStatus.AVAILABLE, 2);
        reptileTeam = new RescueTeam("TEAM-B", List.of("Ruwan"), List.of("REPTILE"),
                List.of("EXTRACTION"), List.of("BOAT"), TeamStatus.AVAILABLE, 1);
        teamManager.registerTeam(birdTeam);
        teamManager.registerTeam(reptileTeam);
    }

    private RescueIncident injuredBird(String id, List<String> equipment) {
        return new RescueIncident(id, "BIRD", "INJURED", "Galle Road", 1, false, "LOW", equipment,
                "Nimal Perera", "0771234567");
    }

    private RescueIncident trappedReptile(String id) {
        return new RescueIncident(id, "REPTILE", "TRAPPED", "Kelani River", 1, false, "LOW",
                List.of("BOAT"), "Kamal Fernando", "0769876543");
    }

    @Test
    void onlyTeamsWithTheRightAnimalSkillAndEquipmentAreSuitable() {
        assertEquals(List.of(birdTeam), teamManager.findSuitableTeams(injuredBird("INC-0001",
                List.of("LADDER"))));
        assertEquals(List.of(reptileTeam), teamManager.findSuitableTeams(trappedReptile("INC-0002")));
        assertTrue(teamManager.findSuitableTeams(injuredBird("INC-0003", List.of("BOAT"))).isEmpty());
    }

    @Test
    void leastBusyTeamIsListedFirst() {
        RescueTeam secondBirdTeam = new RescueTeam("TEAM-C", List.of("Nadia"), List.of("BIRD"),
                List.of("FIRST_AID"), List.of("LADDER"), TeamStatus.AVAILABLE, 3);
        teamManager.registerTeam(secondBirdTeam);
        teamManager.assignTeam(injuredBird("INC-0001", new ArrayList<>()), "TEAM-A");

        assertEquals(List.of(secondBirdTeam, birdTeam),
                teamManager.findSuitableTeams(injuredBird("INC-0002", new ArrayList<>())));
    }

    @Test
    void assigningUpdatesBothIncidentAndTeam() {
        RescueIncident incident = injuredBird("INC-0001", List.of("LADDER"));

        teamManager.assignTeam(incident, "team-a");

        assertEquals(IncidentStatus.ASSIGNED, incident.getStatus());
        assertEquals("TEAM-A", incident.getAssignedTeamId());
        assertEquals(1, birdTeam.getActiveIncidents());
        assertEquals(TeamStatus.ASSIGNED, birdTeam.getStatus());
    }

    @Test
    void unsuitableAssignmentIsRefusedAndNothingChanges() {
        RescueIncident incident = injuredBird("INC-0001", new ArrayList<>());

        assertThrows(IllegalStateException.class, () -> teamManager.assignTeam(incident, "TEAM-B"));

        assertEquals(IncidentStatus.PENDING_ASSIGNMENT, incident.getStatus());
        assertEquals(0, reptileTeam.getActiveIncidents());
    }

    @Test
    void completingAnIncidentFreesTheTeam() {
        RescueIncident incident = injuredBird("INC-0001", new ArrayList<>());
        teamManager.assignTeam(incident, "TEAM-A");

        teamManager.updateIncidentStatus(incident, IncidentStatus.IN_PROGRESS);
        assertEquals(1, birdTeam.getActiveIncidents());

        teamManager.updateIncidentStatus(incident, IncidentStatus.RESCUED);
        assertEquals(IncidentStatus.RESCUED, incident.getStatus());
        assertEquals(0, birdTeam.getActiveIncidents());
        assertEquals(TeamStatus.AVAILABLE, birdTeam.getStatus());
    }

    @Test
    void invalidStatusUpdatesAreRefused() {
        RescueIncident waiting = injuredBird("INC-0001", new ArrayList<>());
        assertThrows(IllegalStateException.class,
                () -> teamManager.updateIncidentStatus(waiting, IncidentStatus.IN_PROGRESS));

        RescueIncident assigned = injuredBird("INC-0002", new ArrayList<>());
        teamManager.assignTeam(assigned, "TEAM-A");
        assertThrows(IllegalStateException.class,
                () -> teamManager.updateIncidentStatus(assigned, IncidentStatus.CLOSED));
        assertThrows(IllegalArgumentException.class,
                () -> teamManager.updateIncidentStatus(assigned, null));

        assertEquals(IncidentStatus.ASSIGNED, assigned.getStatus());
        assertEquals(1, birdTeam.getActiveIncidents());
        assertFalse(assigned.isCompleted());
    }
}
