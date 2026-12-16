import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class IncidentManager {

    private static final String ID_PREFIX = "INC-";

    private final List<RescueIncident> incidents = new ArrayList<>();

    public synchronized RescueIncident createIncident(String animalType, String condition, String location,
                                                      int numberOfAnimals, boolean immediateDanger,
                                                      String environmentalRisk, List<String> specialEquipment,
                                                      String reporterName, String reporterContact) {
        RescueIncident incident = new RescueIncident(generateNextId(), animalType, condition, location,
                numberOfAnimals, immediateDanger, environmentalRisk, specialEquipment,
                reporterName, reporterContact);
        addIncident(incident);
        return incident;
    }

    // Checking for a duplicate, choosing the ID and adding happen in one synchronized method so two threads can never take the same ID or add the same report twice
    public synchronized RescueIncident createIncidentIfNew(String animalType, String condition,
                                                           String location, int numberOfAnimals,
                                                           boolean immediateDanger,
                                                           String environmentalRisk,
                                                           List<String> specialEquipment,
                                                           String reporterName,
                                                           String reporterContact) {
        RescueIncident incident = new RescueIncident(generateNextId(), animalType, condition, location,
                numberOfAnimals, immediateDanger, environmentalRisk, specialEquipment,
                reporterName, reporterContact);
        for (RescueIncident existing : incidents) {
            if (existing.isSameReport(incident)) {
                return null;
            }
        }
        incidents.add(incident);
        return incident;
    }

    public synchronized void addIncident(RescueIncident incident) {
        if (incident == null) {
            throw new IllegalArgumentException("Incident cannot be null.");
        }
        String id = incident.getId();

        if (!isValidIdFormat(id)) {
            throw new IllegalArgumentException("Incident ID " + id
                    + " is not valid. Use the format INC-0001.");
        }
        if (findById(id) != null) {
            throw new IllegalArgumentException("Incident ID " + id + " already exists.");
        }
        incidents.add(incident);
    }

    public synchronized RescueIncident getIncident(String id) {
        RescueIncident incident = findById(id);
        if (incident == null) {
            throw new IllegalArgumentException("No incident found with ID "
                    + id.trim().toUpperCase() + ".");
        }
        return incident;
    }

    public synchronized List<RescueIncident> getAllIncidents() {
        return new ArrayList<>(incidents);
    }

    public List<RescueIncident> getIncidentsByPriority() {
        List<RescueIncident> sortedIncidents = getAllIncidents();
        Collections.sort(sortedIncidents);
        return sortedIncidents;
    }

    public List<RescueIncident> getPendingIncidents() {
        List<RescueIncident> pendingIncidents = new ArrayList<>();
        for (RescueIncident incident : getIncidentsByPriority()) {
            if (incident.getStatus() == IncidentStatus.PENDING_ASSIGNMENT) {
                pendingIncidents.add(incident);
            }
        }
        return pendingIncidents;
    }

    private RescueIncident findById(String id) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("Incident ID cannot be empty.");
        }
        for (RescueIncident incident : incidents) {
            if (incident.getId().equalsIgnoreCase(id.trim())) {
                return incident;
            }
        }
        return null;
    }

    // The new ID is one higher than the highest ID already in the list so it never repeats an existing ID even if IDs were added out of order
    private String generateNextId() {
        int highestNumber = 0;
        for (RescueIncident incident : incidents) {
            int number = Integer.parseInt(incident.getId().substring(ID_PREFIX.length()));
            if (number > highestNumber) {
                highestNumber = number;
            }
        }
        return String.format("INC-%04d", highestNumber + 1);
    }

    private boolean isValidIdFormat(String id) {
        if (!id.startsWith(ID_PREFIX)) {
            return false;
        }
        String digits = id.substring(ID_PREFIX.length());
        try {
            int number = Integer.parseInt(digits);
            // The digits must match what generateNextId() would produce so INC-0001 and INC-10000 are accepted but INC-1 and INC-01 are not
            return number > 0 && digits.equals(String.format("%04d", number));
        } catch (NumberFormatException e) {
            return false;
        }
    }
}