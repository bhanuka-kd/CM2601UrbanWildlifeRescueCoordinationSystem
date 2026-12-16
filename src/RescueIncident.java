import java.util.ArrayList;
import java.util.List;

public class RescueIncident extends RescueRecord implements Comparable<RescueIncident> {

    public static final String[] ANIMAL_TYPES = {"BIRD", "REPTILE", "MAMMAL"};
    public static final String[] CONDITIONS = {"INJURED", "TRAPPED", "DISPLACED", "ABANDONED"};
    public static final String[] RISK_LEVELS = {"HIGH", "MEDIUM", "LOW"};

    private final String animalType;
    private final String condition;
    private final String location;
    private final int numberOfAnimals;
    private final boolean immediateDanger;
    private final String environmentalRisk;
    private final List<String> specialEquipment;
    private final String reporterName;
    private final String reporterContact;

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

        calculatePriority();
        this.status = IncidentStatus.PENDING_ASSIGNMENT;
        this.assignedTeamId = "";
    }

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

    public void assignTeam(String teamId) {
        if (status != IncidentStatus.PENDING_ASSIGNMENT) {
            throw new IllegalStateException(getId() + " is not waiting for a team.");
        }
        this.assignedTeamId = checkText(teamId, "Team ID").toUpperCase();
        this.status = IncidentStatus.ASSIGNED;
    }

    public List<IncidentStatus> getNextStatuses() {
        List<IncidentStatus> nextStatuses = new ArrayList<>();
        if (status == IncidentStatus.ASSIGNED) {
            nextStatuses.add(IncidentStatus.IN_PROGRESS);
        } else if (status == IncidentStatus.IN_PROGRESS) {
            nextStatuses.add(IncidentStatus.RESCUED);
            nextStatuses.add(IncidentStatus.CLOSED);
        }
        return nextStatuses;
    }

    public void setStatus(IncidentStatus newStatus) {
        if (!getNextStatuses().contains(newStatus)) {
            throw new IllegalStateException("Cannot change " + getId() + " from " + status
                    + " to " + newStatus + ".");
        }
        this.status = newStatus;
    }

    public boolean isCompleted() {
        return status == IncidentStatus.RESCUED || status == IncidentStatus.CLOSED;
    }

    public boolean isSameReport(RescueIncident other) {
        return getReportDetails().equalsIgnoreCase(other.getReportDetails());
    }

    private String getReportDetails() {
        return animalType + "," + condition + "," + location + "," + numberOfAnimals + ","
                + immediateDanger + "," + environmentalRisk + "," + joinList(specialEquipment)
                + "," + reporterName + "," + reporterContact;
    }

    public String getRequiredSkill() {
        if (condition.equals("INJURED")) {
            return "FIRST_AID";
        } else if (condition.equals("TRAPPED")) {
            return "EXTRACTION";
        } else if (condition.equals("DISPLACED")) {
            return "RELOCATION";
        } else {
            return "ANIMAL_CARE";
        }
    }

    // How points are given: condition 10-30, immediate danger 30, number of animals 0-20, environmental risk 0-20
    // Totals run from 10 to 100 and the levels below leave no gaps
    private void calculatePriority() {
        int score = getConditionPoints();

        if (immediateDanger) {
            score = score + 30;
        }

        if (numberOfAnimals >= 4) {
            score = score + 20;
        } else if (numberOfAnimals >= 2) {
            score = score + 10;
        }

        if (environmentalRisk.equals("HIGH")) {
            score = score + 20;
        } else if (environmentalRisk.equals("MEDIUM")) {
            score = score + 10;
        }

        this.priorityScore = score;

        if (score >= 70) {
            this.priorityLevel = PriorityLevel.CRITICAL;
        } else if (score >= 50) {
            this.priorityLevel = PriorityLevel.HIGH;
        } else if (score >= 30) {
            this.priorityLevel = PriorityLevel.MEDIUM;
        } else {
            this.priorityLevel = PriorityLevel.LOW;
        }
    }

    private int getConditionPoints() {
        if (condition.equals("INJURED")) {
            return 30;
        } else if (condition.equals("TRAPPED")) {
            return 25;
        } else if (condition.equals("ABANDONED")) {
            return 15;
        } else {
            return 10;
        }
    }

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