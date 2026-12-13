import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ReportGenerator {

    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final String DIVIDER = "============================================================";

    private final String reportPath;

    public ReportGenerator(String reportPath) {
        this.reportPath = reportPath;
    }

    public String getReportPath() {
        return reportPath;
    }

    public List<String> buildReport(List<RescueIncident> incidents, List<RescueTeam> teams,
                                    LocalDateTime generatedAt) {
        List<String> lines = new ArrayList<>();
        List<RescueIncident> sortedIncidents = new ArrayList<>(incidents);
        Collections.sort(sortedIncidents);

        List<RescueIncident> waiting = new ArrayList<>();
        List<RescueIncident> assigned = new ArrayList<>();
        List<RescueIncident> completed = new ArrayList<>();
        for (RescueIncident incident : sortedIncidents) {
            if (incident.isCompleted()) {
                completed.add(incident);
            } else if (incident.getStatus() == IncidentStatus.PENDING_ASSIGNMENT) {
                waiting.add(incident);
            } else {
                assigned.add(incident);
            }
        }

        lines.add("URBAN WILDLIFE RESCUE COORDINATION SYSTEM - RESCUE REPORT");
        lines.add("Generated: " + generatedAt.format(TIME_FORMAT));
        lines.add(DIVIDER);

        lines.add("");
        lines.add("SUMMARY");
        lines.add("Total incidents: " + incidents.size());
        lines.add("Pending incidents (not yet rescued or closed): "
                + (waiting.size() + assigned.size()));
        lines.add("Completed incidents (rescued or closed): " + completed.size());
        lines.add("Rescue teams: " + teams.size());

        addStatusCounts(lines, incidents);
        addPriorityCounts(lines, incidents);
        addAnimalTypes(lines, incidents);

        addIncidentSection(lines, "WAITING FOR A TEAM (PENDING_ASSIGNMENT)", waiting);
        addIncidentSection(lines, "ASSIGNED INCIDENTS (ASSIGNED or IN_PROGRESS)", assigned);
        addIncidentSection(lines, "COMPLETED INCIDENTS (RESCUED or CLOSED)", completed);
        addTeams(lines, teams);

        lines.add("");
        lines.add(DIVIDER);
        lines.add("End of report");
        return lines;
    }

    public void saveReport(List<String> lines) throws IOException {
        File file = new File(reportPath);
        if (file.getParentFile() != null) {
            file.getParentFile().mkdirs();
        }

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
            for (String line : lines) {
                writer.write(line);
                writer.newLine();
            }
        } catch (IOException e) {
            throw new IOException("Could not write the report to " + reportPath + ": "
                    + e.getMessage(), e);
        }
    }

    private void addStatusCounts(List<String> lines, List<RescueIncident> incidents) {
        lines.add("");
        lines.add("INCIDENTS BY STATUS");
        for (IncidentStatus status : IncidentStatus.values()) {
            int count = 0;
            for (RescueIncident incident : incidents) {
                if (incident.getStatus() == status) {
                    count++;
                }
            }
            lines.add("  " + status + ": " + count);
        }
    }

    private void addPriorityCounts(List<String> lines, List<RescueIncident> incidents) {
        lines.add("");
        lines.add("PRIORITY BREAKDOWN");
        for (PriorityLevel level : PriorityLevel.values()) {
            int count = 0;
            for (RescueIncident incident : incidents) {
                if (incident.getPriorityLevel() == level) {
                    count++;
                }
            }
            lines.add("  " + level + ": " + count);
        }
    }

    private void addAnimalTypes(List<String> lines, List<RescueIncident> incidents) {
        lines.add("");
        lines.add("ANIMAL TYPES INVOLVED");
        for (String animalType : RescueIncident.ANIMAL_TYPES) {
            int incidentCount = 0;
            int animalCount = 0;
            for (RescueIncident incident : incidents) {
                if (incident.getAnimalType().equals(animalType)) {
                    incidentCount++;
                    animalCount = animalCount + incident.getNumberOfAnimals();
                }
            }
            lines.add("  " + animalType + ": " + incidentCount + " incident(s), " + animalCount
                    + " animal(s)");
        }
    }

    private void addIncidentSection(List<String> lines, String title, List<RescueIncident> incidents) {
        lines.add("");
        lines.add(title + " - " + incidents.size());
        if (incidents.isEmpty()) {
            lines.add("  None.");
        }
        for (RescueIncident incident : incidents) {
            lines.add("  " + incident.getSummary());
        }
    }

    private void addTeams(List<String> lines, List<RescueTeam> teams) {
        lines.add("");
        lines.add("RESCUE TEAMS - " + teams.size());
        if (teams.isEmpty()) {
            lines.add("  None.");
        }
        for (RescueTeam team : teams) {
            lines.add("  " + team.getId() + " | Members: " + String.join(", ", team.getMembers()));
            lines.add("    Animals: " + String.join(", ", team.getAnimalTypes())
                    + " | Skills: " + String.join(", ", team.getSkills()));
            lines.add("    Equipment: " + listOrNone(team.getEquipment()));
        }

        lines.add("");
        lines.add("CURRENT TEAM WORKLOADS");
        if (teams.isEmpty()) {
            lines.add("  None.");
        }
        for (RescueTeam team : teams) {
            lines.add("  " + team.getId() + ": " + team.getActiveIncidents() + " of "
                    + team.getMaxIncidents() + " active incident(s) - " + team.getStatus());
        }
    }

    private String listOrNone(List<String> values) {
        if (values.isEmpty()) {
            return "NONE";
        }
        return String.join(", ", values);
    }
}