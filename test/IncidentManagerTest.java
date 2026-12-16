import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class IncidentManagerTest {

    private IncidentManager manager;

    @BeforeEach
    void setUp() {
        manager = new IncidentManager();
    }

    private RescueIncident report(String location, boolean danger) {
        return manager.createIncident("BIRD", "INJURED", location, 1, danger, "LOW",
                new ArrayList<>(), "Nimal Perera", "0771234567");
    }

    @Test
    void createdIncidentsGetSequentialIds() {
        assertEquals("INC-0001", report("Galle Road", false).getId());
        assertEquals("INC-0002", report("Marine Drive", false).getId());
        assertEquals(2, manager.getAllIncidents().size());
    }

    @Test
    void newIdFollowsTheHighestExistingId() {
        manager.addIncident(new RescueIncident("INC-0007", "BIRD", "INJURED", "Old Town", 1, false,
                "LOW", new ArrayList<>(), "Old Reporter", "0711111111"));

        assertEquals("INC-0008", report("Galle Road", false).getId());
    }

    @Test
    void unknownOrEmptyIdIsRejected() {
        report("Galle Road", false);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> manager.getIncident("INC-0999"));
        assertEquals("No incident found with ID INC-0999.", error.getMessage());
        assertThrows(IllegalArgumentException.class, () -> manager.getIncident(""));
    }

    @Test
    void addIncidentRejectsDuplicateAndBadIds() {
        report("Galle Road", false);

        assertThrows(IllegalArgumentException.class, () -> manager.addIncident(new RescueIncident(
                "INC-0001", "BIRD", "INJURED", "Elsewhere", 1, false, "LOW", new ArrayList<>(),
                "Someone", "0700000000")));
        assertThrows(IllegalArgumentException.class, () -> manager.addIncident(new RescueIncident(
                "INC-1", "BIRD", "INJURED", "Elsewhere", 1, false, "LOW", new ArrayList<>(),
                "Someone", "0700000000")));
        assertThrows(IllegalArgumentException.class, () -> manager.addIncident(null));
        assertEquals(1, manager.getAllIncidents().size());
    }

    @Test
    void pendingListLeavesOutAssignedIncidents() {
        RescueIncident waiting = report("Galle Road", false);
        RescueIncident assigned = report("Marine Drive", true);
        assigned.assignTeam("TEAM-A");

        assertEquals(List.of(waiting), manager.getPendingIncidents());
    }

    @Test
    void sameReportIsOnlyAddedOnce() {
        RescueIncident first = manager.createIncidentIfNew("BIRD", "INJURED", "Galle Road", 1, false,
                "LOW", new ArrayList<>(), "Nimal Perera", "0771234567");
        RescueIncident again = manager.createIncidentIfNew("bird", "injured", "Galle Road", 1, false,
                "low", new ArrayList<>(), "Nimal Perera", "0771234567");

        assertNotNull(first);
        assertNull(again);
        assertEquals(1, manager.getAllIncidents().size());
    }
}
