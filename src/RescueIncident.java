import java.util.ArrayList;
import java.util.List;

public class RescueIncident extends RescueRecord implements Comparable<RescueIncident> {
    public static final String[] ANIMAL_TYPES = {"BIRD", "REPTILE", "MAMMAL"};
    public static final String[] CONDITIONS = {"INJURED", "TRAPPED", "DISPLACED", "ABANDONED"};
    public static final String[] RISK_LEVELS = {"HIGH", "MEDIUM", "LOW"};

    // Details given by the reporter and these never change after the report is made
    private final String animalType;
    private final String condition;
    private final String location;
    private final int numberOfAnimals;
    private final boolean immediateDanger;
    private final String environmentalRisk;
    private final List<String> specialEquipment;
    private final String reporterName;
    private final String reporterContact;

    // Details that change while the incident is handled
    private int priorityScore;
    private PriorityLevel priorityLevel;
    private IncidentStatus status;
    private String assignedTeamId;

    public RescueIncident(String id, String animalType, String condition, String location,
                          int numberOfAnimals, boolean immediateDanger, String environmentalRisk,
                          List<String> specialEquipment, String reporterName, String reporterContact) {
        super(id);
        this.animalType = checkOption(animalType, ANIMAL_TYPES, "Animal type");
        this.condition = checkOption(condition, CONDITIONS, "Condition");
        this.location = checkText(location, "Location");
        if (numberOfAnimals < 1) {
            throw new IllegalArgumentException("Number of animals must be at least 1.");
        }
        this.numberOfAnimals = numberOfAnimals;
        this.immediateDanger = immediateDanger;
        this.environmentalRisk = checkOption(environmentalRisk, RISK_LEVELS, "Environmental risk");
        this.specialEquipment = checkOptionList(specialEquipment, RescueTeam.EQUIPMENT_TYPES,
                "Equipment");
        this.reporterName = checkText(reporterName, "Reporter name");
        this.reporterContact = checkText(reporterContact, "Reporter contact");

        this.priorityScore = 0;
        this.priorityLevel = PriorityLevel.LOW;
        this.status = IncidentStatus.PENDING_ASSIGNMENT;
        this.assignedTeamId = "";
    }

    // Used when an existing incident is loaded from incidents.csv
    public RescueIncident(String id, String animalType, String condition, String location,
                          int numberOfAnimals, boolean immediateDanger, String environmentalRisk,
                          List<String> specialEquipment, String reporterName, String reporterContact,
                          int priorityScore, PriorityLevel priorityLevel,
                          IncidentStatus status, String assignedTeamId) {
        this(id, animalType, condition, location, numberOfAnimals, immediateDanger,
                environmentalRisk, specialEquipment, reporterName, reporterContact);
        this.priorityScore = priorityScore;
        this.priorityLevel = priorityLevel;
        this.status = status;
        this.assignedTeamId = assignedTeamId.trim().toUpperCase();
    }

    // The way an incident moves from PENDING_ASSIGNMENT to ASSIGNED
    public void assignTeam(String teamId) {
        if (status != IncidentStatus.PENDING_ASSIGNMENT) {
            throw new IllegalStateException(getId() + " is not waiting for a team.");
        }
        this.assignedTeamId = checkText(teamId, "Team ID").toUpperCase();
        this.status = IncidentStatus.ASSIGNED;
    }

    // Progress updates from ASSIGNED to IN_PROGRESS then IN_PROGRESS to RESCUED or CLOSED
    public void setStatus(IncidentStatus newStatus) {
        boolean allowed = false;
        if (status == IncidentStatus.ASSIGNED && newStatus == IncidentStatus.IN_PROGRESS) {
            allowed = true;
        }
        if (status == IncidentStatus.IN_PROGRESS
                && (newStatus == IncidentStatus.RESCUED || newStatus == IncidentStatus.CLOSED)) {
            allowed = true;
        }
        if (!allowed) {
            throw new IllegalStateException("Cannot change " + getId() + " from " + status
                    + " to " + newStatus + ".");
        }
        this.status = newStatus;
    }
    public boolean isCompleted() {
        return status == IncidentStatus.RESCUED || status == IncidentStatus.CLOSED;
    }

    // Higher score first so a sorted list starts with the most urgent incidents
    @Override
    public int compareTo(RescueIncident other) {
        return Integer.compare(other.priorityScore, this.priorityScore);
    }

    @Override
    public String toCsvRow() {
        String danger = "NO";
        if (immediateDanger) {
            danger = "YES";
        }
        return getId() + "," + animalType + "," + condition + "," + location + ","
                + numberOfAnimals + "," + danger + "," + environmentalRisk + ","
                + joinList(specialEquipment) + "," + reporterName + "," + reporterContact + ","
                + priorityScore + "," + priorityLevel + "," + status + "," + assignedTeamId;
    }

    @Override
    public String getSummary() {
        String summary = getId() + " | " + animalType + " | " + condition + " | " + location
                + " | " + priorityLevel + " (" + priorityScore + ") | " + status;
        if (!assignedTeamId.isEmpty()) {
            summary = summary + " | Team: " + assignedTeamId;
        }
        return summary;
    }
    public String getAnimalType() {
        return animalType;
    }
    public String getCondition() {
        return condition;
    }
    public String getLocation() {
        return location;
    }
    public int getNumberOfAnimals() {
        return numberOfAnimals;
    }
    public boolean isImmediateDanger() {
        return immediateDanger;
    }
    public String getEnvironmentalRisk() {
        return environmentalRisk;
    }
    // Returns a copy so other classes cannot change the incident's own list
    public List<String> getSpecialEquipment() {
        return new ArrayList<>(specialEquipment);
    }
    public String getReporterName() {
        return reporterName;
    }
    public String getReporterContact() {
        return reporterContact;
    }
    public int getPriorityScore() {
        return priorityScore;
    }
    public PriorityLevel getPriorityLevel() {
        return priorityLevel;
    }
    public IncidentStatus getStatus() {
        return status;
    }
    public String getAssignedTeamId() {
        return assignedTeamId;
    }
}