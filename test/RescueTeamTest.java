import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RescueTeamTest {

    private RescueTeam createTeam(TeamStatus status, int maxIncidents) {
        return new RescueTeam("team-a", List.of("Kamal", "Ayesha"), List.of("bird", "mammal"),
                List.of("first_aid", "relocation"), List.of("ladder"), status, maxIncidents);
    }

    @Test
    void newTeamStoresCleanedValuesAndStartsAvailable() {
        RescueTeam team = createTeam(TeamStatus.AVAILABLE, 2);

        assertEquals("TEAM-A", team.getId());
        assertEquals(List.of("BIRD", "MAMMAL"), team.getAnimalTypes());
        assertEquals(List.of("FIRST_AID", "RELOCATION"), team.getSkills());
        assertEquals(TeamStatus.AVAILABLE, team.getStatus());
        assertEquals(0, team.getActiveIncidents());
        assertEquals(2, team.getMaxIncidents());
    }

    @Test
    void invalidTeamDetailsAreRejected() {
        List<String> animals = List.of("BIRD");
        List<String> skills = List.of("FIRST_AID");
        List<String> none = new ArrayList<>();

        assertThrows(IllegalArgumentException.class, () -> new RescueTeam("TEAM-A", none, animals,
                skills, none, TeamStatus.AVAILABLE, 2));
        assertThrows(IllegalArgumentException.class, () -> new RescueTeam("TEAM-A", List.of("Kamal"),
                none, skills, none, TeamStatus.AVAILABLE, 2));
        assertThrows(IllegalArgumentException.class, () -> new RescueTeam("TEAM-A", List.of("Kamal"),
                animals, List.of("FLYING"), none, TeamStatus.AVAILABLE, 2));
        assertThrows(IllegalArgumentException.class, () -> new RescueTeam("TEAM-A", List.of("Kamal"),
                animals, skills, none, TeamStatus.AVAILABLE, 0));
        assertThrows(IllegalArgumentException.class, () -> new RescueTeam("", List.of("Kamal"),
                animals, skills, none, TeamStatus.AVAILABLE, 2));
    }

    @Test
    void matchingChecksAnimalsSkillsAndEquipment() {
        RescueTeam team = createTeam(TeamStatus.AVAILABLE, 2);

        assertTrue(team.handlesAnimal("BIRD"));
        assertFalse(team.handlesAnimal("REPTILE"));
        assertTrue(team.hasSkill("FIRST_AID"));
        assertFalse(team.hasSkill("EXTRACTION"));
        assertTrue(team.hasEquipment(List.of("LADDER")));
        assertTrue(team.hasEquipment(new ArrayList<>()));
        assertFalse(team.hasEquipment(List.of("LADDER", "BOAT")));
    }

    @Test
    void workloadGoesUpToTheMaximumAndBackDown() {
        RescueTeam team = createTeam(TeamStatus.AVAILABLE, 2);

        team.addIncident();
        assertEquals(TeamStatus.ASSIGNED, team.getStatus());
        team.addIncident();
        assertEquals(2, team.getActiveIncidents());
        assertFalse(team.canAcceptIncident());
        assertThrows(IllegalStateException.class, team::addIncident);

        team.releaseIncident();
        assertEquals(1, team.getActiveIncidents());
        assertEquals(TeamStatus.ASSIGNED, team.getStatus());
        team.releaseIncident();
        assertEquals(0, team.getActiveIncidents());
        assertEquals(TeamStatus.AVAILABLE, team.getStatus());
    }

    @Test
    void unavailableTeamCannotTakeIncidents() {
        RescueTeam team = createTeam(TeamStatus.UNAVAILABLE, 2);

        assertFalse(team.canAcceptIncident());
        assertThrows(IllegalStateException.class, team::addIncident);
        team.releaseIncident();
        assertEquals(TeamStatus.UNAVAILABLE, team.getStatus());
        assertEquals(0, team.getActiveIncidents());
    }
}
