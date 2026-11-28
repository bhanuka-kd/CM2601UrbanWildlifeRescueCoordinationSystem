import java.util.ArrayList;
import java.util.List;

public class TeamManager {

    private final List<RescueTeam> teams = new ArrayList<>();

    public void registerTeam(RescueTeam team) {
        if (team == null) {
            throw new IllegalArgumentException("Team cannot be null.");
        }
        if (findById(team.getId()) != null) {
            throw new IllegalArgumentException("Team ID " + team.getId() + " already exists.");
        }
        teams.add(team);
    }

    public RescueTeam getTeam(String id) {
        RescueTeam team = findById(id);
        if (team == null) {
            throw new IllegalArgumentException("No team found with ID " + id.trim().toUpperCase() + ".");
        }
        return team;
    }

    public List<RescueTeam> getAllTeams() {
        return new ArrayList<>(teams);
    }

    public boolean isTeamAvailable(String id) {
        return getTeam(id).canAcceptIncident();
    }

    private RescueTeam findById(String id) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("Team ID cannot be empty.");
        }
        for (RescueTeam team : teams) {
            if (team.getId().equalsIgnoreCase(id.trim())) {
                return team;
            }
        }
        return null;
    }
}