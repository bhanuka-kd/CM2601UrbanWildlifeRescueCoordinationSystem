import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RescueIncidentTest {

    private RescueIncident createIncident(String condition, int animals, boolean danger, String risk) {
        return new RescueIncident("INC-0001", "BIRD", condition, "Galle Road", animals, danger, risk,
                new ArrayList<>(), "Nimal Perera", "0771234567");
    }

    @Test
    void injuredBirdInDangerOnHighRiskSiteIsCritical() {
        RescueIncident incident = createIncident("INJURED", 1, true, "HIGH");

        assertEquals(80, incident.getPriorityScore());
        assertEquals(PriorityLevel.CRITICAL, incident.getPriorityLevel());
    }

    @Test
    void priorityLevelsChangeAtTheCorrectScores() {
        RescueIncident low = createIncident("TRAPPED", 1, false, "LOW");
        RescueIncident medium = createIncident("INJURED", 1, false, "LOW");
        RescueIncident high = createIncident("INJURED", 1, false, "HIGH");
        RescueIncident critical = createIncident("INJURED", 2, true, "LOW");

        assertEquals(25, low.getPriorityScore());
        assertEquals(PriorityLevel.LOW, low.getPriorityLevel());
        assertEquals(30, medium.getPriorityScore());
        assertEquals(PriorityLevel.MEDIUM, medium.getPriorityLevel());
        assertEquals(50, high.getPriorityScore());
        assertEquals(PriorityLevel.HIGH, high.getPriorityLevel());
        assertEquals(70, critical.getPriorityScore());
        assertEquals(PriorityLevel.CRITICAL, critical.getPriorityLevel());
    }

    @Test
    void newIncidentWaitsForATeam() {
        RescueIncident incident = createIncident("INJURED", 1, false, "LOW");

        assertEquals(IncidentStatus.PENDING_ASSIGNMENT, incident.getStatus());
        assertEquals("", incident.getAssignedTeamId());
        assertFalse(incident.isCompleted());
    }

    @Test
    void invalidInputIsRejected() {
        List<String> none = new ArrayList<>();
        assertThrows(IllegalArgumentException.class, () -> new RescueIncident("INC-0001", "FISH",
                "INJURED", "Galle Road", 1, false, "LOW", none, "Nimal", "077"));
        assertThrows(IllegalArgumentException.class, () -> new RescueIncident("INC-0001", "BIRD",
                "INJURED", "Galle Road", 0, false, "LOW", none, "Nimal", "077"));
        assertThrows(IllegalArgumentException.class, () -> new RescueIncident("INC-0001", "BIRD",
                "INJURED", "   ", 1, false, "LOW", none, "Nimal", "077"));
        assertThrows(IllegalArgumentException.class, () -> new RescueIncident("INC-0001", "BIRD",
                "INJURED", "Galle Road, Colombo", 1, false, "LOW", none, "Nimal", "077"));
        assertThrows(IllegalArgumentException.class, () -> new RescueIncident("INC-0001", "BIRD",
                "INJURED", "Galle Road", 1, false, "EXTREME", none, "Nimal", "077"));
        assertThrows(IllegalArgumentException.class, () -> new RescueIncident("INC-0001", "BIRD",
                "INJURED", "Galle Road", 1, false, "LOW", List.of("ROPE"), "Nimal", "077"));
    }

    @Test
    void eachConditionNeedsTheRightSkill() {
        assertEquals("FIRST_AID", createIncident("INJURED", 1, false, "LOW").getRequiredSkill());
        assertEquals("EXTRACTION", createIncident("TRAPPED", 1, false, "LOW").getRequiredSkill());
        assertEquals("RELOCATION", createIncident("DISPLACED", 1, false, "LOW").getRequiredSkill());
        assertEquals("ANIMAL_CARE", createIncident("ABANDONED", 1, false, "LOW").getRequiredSkill());
    }

    @Test
    void statusMovesThroughTheAllowedSteps() {
        RescueIncident incident = createIncident("INJURED", 1, false, "LOW");

        incident.assignTeam("team-a");
        assertEquals(IncidentStatus.ASSIGNED, incident.getStatus());
        assertEquals("TEAM-A", incident.getAssignedTeamId());
        assertEquals(List.of(IncidentStatus.IN_PROGRESS), incident.getNextStatuses());

        incident.setStatus(IncidentStatus.IN_PROGRESS);
        assertEquals(List.of(IncidentStatus.RESCUED, IncidentStatus.CLOSED), incident.getNextStatuses());

        incident.setStatus(IncidentStatus.RESCUED);
        assertTrue(incident.isCompleted());
        assertTrue(incident.getNextStatuses().isEmpty());
    }

    @Test
    void invalidStatusChangesAreRejected() {
        RescueIncident incident = createIncident("INJURED", 1, false, "LOW");
        assertThrows(IllegalStateException.class, () -> incident.setStatus(IncidentStatus.IN_PROGRESS));

        incident.assignTeam("TEAM-A");
        assertThrows(IllegalStateException.class, () -> incident.assignTeam("TEAM-B"));
        assertThrows(IllegalStateException.class, () -> incident.setStatus(IncidentStatus.RESCUED));
        assertEquals(IncidentStatus.ASSIGNED, incident.getStatus());

        incident.setStatus(IncidentStatus.IN_PROGRESS);
        incident.setStatus(IncidentStatus.CLOSED);
        assertThrows(IllegalStateException.class, () -> incident.setStatus(IncidentStatus.IN_PROGRESS));
        assertEquals(IncidentStatus.CLOSED, incident.getStatus());
    }

    @Test
    void sortingPutsTheHighestPriorityFirst() {
        RescueIncident low = createIncident("DISPLACED", 1, false, "LOW");
        RescueIncident critical = createIncident("INJURED", 1, true, "HIGH");
        RescueIncident medium = createIncident("INJURED", 1, false, "LOW");
        List<RescueIncident> incidents = new ArrayList<>(List.of(low, critical, medium));

        Collections.sort(incidents);

        assertEquals(List.of(critical, medium, low), incidents);
    }
}
