import java.util.ArrayList;
import java.util.List;

public class RescueTeam extends RescueRecord {
    public static final String[] SKILLS = {"FIRST_AID", "EXTRACTION", "RELOCATION", "ANIMAL_CARE"};
    public static final String[] EQUIPMENT_TYPES = {"CLIMBING_GEAR", "ANIMAL_CARRIER", "NET",
            "LADDER", "BOAT", "FIRST_AID_KIT"};
    private final List<String> members;
    private final List<String> animalTypes;
    private final List<String> skills;
    private final List<String> equipment;
    private final int maxIncidents;
    private TeamStatus status;
    private int activeIncidents;
    public RescueTeam(String id, List<String> members, List<String> animalTypes, List<String> skills,
                      List<String> equipment, TeamStatus status, int maxIncidents) {
        super(id);
        this.members = new ArrayList<>();
        for (String member : members) {
            this.members.add(checkText(member, "Team member name"));
        }
        if (this.members.isEmpty()) {
            throw new IllegalArgumentException("A team needs at least one member.");
        }
        this.animalTypes = checkOptionList(animalTypes, RescueIncident.ANIMAL_TYPES, "Animal type");
        if (this.animalTypes.isEmpty()) {
            throw new IllegalArgumentException("A team must handle at least one animal type.");
        }
        this.skills = checkOptionList(skills, SKILLS, "Skill");
        if (this.skills.isEmpty()) {
            throw new IllegalArgumentException("A team needs at least one skill.");
        }
        this.equipment = checkOptionList(equipment, EQUIPMENT_TYPES, "Equipment");
        if (maxIncidents < 1) {
            throw new IllegalArgumentException("Maximum incidents must be at least 1.");
        }
        this.maxIncidents = maxIncidents;
        // A new team has no active incidents so it can only be Available or Unavailable
        this.activeIncidents = 0;
        if (status == TeamStatus.UNAVAILABLE) {
            this.status = TeamStatus.UNAVAILABLE;
        } else {
            this.status = TeamStatus.AVAILABLE;
        }
    }
    public boolean handlesAnimal(String animalType) {
        return animalTypes.contains(animalType);
    }
    public boolean hasSkill(String skill) {
        return skills.contains(skill);
    }
    public boolean hasEquipment(List<String> requiredEquipment) {
        return equipment.containsAll(requiredEquipment);
    }
    public boolean canAcceptIncident() {
        return status != TeamStatus.UNAVAILABLE && activeIncidents < maxIncidents;
    }

    // Called when the team is assigned to an incident
    public void addIncident() {
        if (status == TeamStatus.UNAVAILABLE) {
            throw new IllegalStateException("Team " + getId() + " is unavailable.");
        }
        if (activeIncidents >= maxIncidents) {
            throw new IllegalStateException("Team " + getId() + " is already handling its maximum of "
                    + maxIncidents + " incidents.");
        }
        activeIncidents++;
        status = TeamStatus.ASSIGNED;
    }

    // Called when one of the team's incidents is rescued or closed
    public void releaseIncident() {
        if (activeIncidents > 0) {
            activeIncidents--;
        }
        // Only free the team once all its incidents are finished and Unavailable stays Unavailable
        if (activeIncidents == 0 && status != TeamStatus.UNAVAILABLE) {
            status = TeamStatus.AVAILABLE;
        }
    }

    @Override
    public String toCsvRow() {
        return getId() + "," + String.join(";", members) + "," + joinList(animalTypes) + ","
                + joinList(skills) + "," + joinList(equipment) + "," + status + "," + maxIncidents;
    }

    @Override
    public String getSummary() {
        return getId() + " | Animals: " + joinList(animalTypes) + " | Skills: " + joinList(skills)
                + " | Equipment: " + joinList(equipment) + " | " + status
                + " | Workload: " + activeIncidents + "/" + maxIncidents;
    }

    // Lists are returned as copies so other classes cannot change the team's own lists
    public List<String> getMembers() {
        return new ArrayList<>(members);
    }
    public List<String> getAnimalTypes() {
        return new ArrayList<>(animalTypes);
    }
    public List<String> getSkills() {
        return new ArrayList<>(skills);
    }
    public List<String> getEquipment() {
        return new ArrayList<>(equipment);
    }
    public TeamStatus getStatus() {
        return status;
    }
    public int getMaxIncidents() {
        return maxIncidents;
    }
    public int getActiveIncidents() {
        return activeIncidents;
    }
}
