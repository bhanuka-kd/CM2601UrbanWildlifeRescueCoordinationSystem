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

    public boolean hasTeam(String id) {
        return findById(id) != null;
    }

    public List<RescueTeam> getAllTeams() {
        return new ArrayList<>(teams);
    }

    public boolean isTeamAvailable(String id) {
        return getTeam(id).canAcceptIncident();
    }

    public List<RescueTeam> findSuitableTeams(RescueIncident incident) {
        if (incident == null) {
            throw new IllegalArgumentException("Incident cannot be null.");
        }

        List<RescueTeam> suitableTeams = new ArrayList<>();
        for (RescueTeam team : teams) {
            if (getUnsuitableReason(team, incident) == null) {
                int position = 0;
                while (position < suitableTeams.size()
                        && suitableTeams.get(position).getActiveIncidents()
                        <= team.getActiveIncidents()) {
                    position++;
                }
                suitableTeams.add(position, team);
            }
        }
        return suitableTeams;
    }

    public void assignTeam(RescueIncident incident, String teamId) {
        if (incident == null) {
            throw new IllegalArgumentException("Incident cannot be null.");
        }
        if (incident.getStatus() != IncidentStatus.PENDING_ASSIGNMENT) {
            throw new IllegalStateException(incident.getId() + " is not waiting for a team. "
                    + "Its status is " + incident.getStatus() + ".");
        }

        RescueTeam team = getTeam(teamId);
        String reason = getUnsuitableReason(team, incident);
        if (reason != null) {
            throw new IllegalStateException("Cannot assign " + team.getId() + ": " + reason);
        }

        team.addIncident();
        incident.assignTeam(team.getId());
    }

    public void updateIncidentStatus(RescueIncident incident, IncidentStatus newStatus) {
        if (incident == null || newStatus == null) {
            throw new IllegalArgumentException("Incident and new status cannot be null.");
        }
        if (incident.getStatus() == IncidentStatus.PENDING_ASSIGNMENT) {
            throw new IllegalStateException(incident.getId()
                    + " has no team yet. Assign a team first.");
        }

        RescueTeam team = getTeam(incident.getAssignedTeamId());
        incident.setStatus(newStatus);
        if (incident.isCompleted()) {
            team.releaseIncident();
        }
    }

    private String getUnsuitableReason(RescueTeam team, RescueIncident incident) {
        if (team.getStatus() == TeamStatus.UNAVAILABLE) {
            return "the team is unavailable.";
        }
        if (!team.canAcceptIncident()) {
            return "the team is already handling its maximum of " + team.getMaxIncidents()
                    + " incidents.";
        }
        if (!team.handlesAnimal(incident.getAnimalType())) {
            return "the team does not handle " + incident.getAnimalType() + ".";
        }
        if (!team.hasSkill(incident.getRequiredSkill())) {
            return "the team does not have the required skill " + incident.getRequiredSkill() + ".";
        }
        if (!team.hasEquipment(incident.getSpecialEquipment())) {
            return "the team does not have all the required equipment ("
                    + String.join(", ", incident.getSpecialEquipment()) + ").";
        }
        return null;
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