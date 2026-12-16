import java.io.FileNotFoundException;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Scanner;

public class Main {

    private static final Scanner scanner = new Scanner(System.in);
    private static final IncidentManager incidentManager = new IncidentManager();
    private static final TeamManager teamManager = new TeamManager();
    private static final FileManager fileManager = new FileManager("data/incidents.csv",
            "data/teams.csv");
    private static final ReportGenerator reportGenerator =
            new ReportGenerator("reports/rescue_report.txt");
    private static final String INCOMING_FILE = "data/incoming_reports.csv";
    private static final int WORKER_THREADS = 3;

    public static void main(String[] args) {
        System.out.println("==============================================");
        System.out.println("   Urban Wildlife Rescue Coordination System");
        System.out.println("==============================================");
        if (!loadData()) {
            scanner.close();
            return;
        }

        boolean running = true;

        while (running) {
            printMenu();
            int choice = readInt("Enter your choice (0-11): ", 0, 11);

            switch (choice) {
                case 1:
                    reportIncident();
                    break;
                case 2:
                    viewIncident();
                    break;
                case 3:
                    listIncidents();
                    break;
                case 4:
                    listPendingIncidents();
                    break;
                case 5:
                    registerTeam();
                    break;
                case 6:
                    listTeams();
                    break;
                case 7:
                    searchSuitableTeams();
                    break;
                case 8:
                    assignRescueTeam();
                    break;
                case 9:
                    updateIncidentStatus();
                    break;
                case 10:
                    generateRescueReport();
                    break;
                case 11:
                    processIncomingReports();
                    break;
                case 0:
                    running = false;
                    System.out.println("Exiting the system.");
                    break;
            }
        }

        scanner.close();
    }

    // If a saved file cannot be read or backed up the program stops so it never saves over that file
    private static boolean loadData() {
        try {
            int teamsLoaded = fileManager.loadTeams(teamManager);
            int incidentsLoaded = fileManager.loadIncidents(incidentManager, teamManager);
            System.out.println("Loaded " + teamsLoaded + " team(s) and " + incidentsLoaded
                    + " incident(s).");
            return true;
        } catch (IOException e) {
            System.out.println("Error: " + e.getMessage());
            System.out.println("The program will now close so that your saved data is not overwritten.");
            System.out.println("Make sure the file is not open in another program, then try again.");
            return false;
        }
    }

    // Both files are saved together so team workloads always match the saved incidents
    private static boolean saveData() {
        try {
            fileManager.saveIncidents(incidentManager.getAllIncidents());
            fileManager.saveTeams(teamManager.getAllTeams());
            return true;
        } catch (IOException e) {
            System.out.println("Warning: the data could not be saved (" + e.getMessage() + ").");
            System.out.println("The change is kept in memory and will be written by the next");
            System.out.println("Successful save, but it is lost if the program closes before then.");
            return false;
        }
    }

    private static void printMenu() {
        System.out.println();
        System.out.println("---------------- MAIN MENU ----------------");
        System.out.println(" 1. Report Incident");
        System.out.println(" 2. View Incident");
        System.out.println(" 3. List All Incidents");
        System.out.println(" 4. List Pending Incidents by Priority");
        System.out.println(" 5. Register Rescue Team");
        System.out.println(" 6. List Rescue Teams");
        System.out.println(" 7. Search Suitable Teams");
        System.out.println(" 8. Assign Rescue Team");
        System.out.println(" 9. Update Incident Status");
        System.out.println("10. Generate Rescue Report");
        System.out.println("11. Process Incoming Reports");
        System.out.println(" 0. Exit");
        System.out.println("-------------------------------------------");
    }

    private static void reportIncident() {
        System.out.println("\n--- Report Incident ---");
        String animalType = readOption("Animal type", RescueIncident.ANIMAL_TYPES);
        String condition = readOption("Condition", RescueIncident.CONDITIONS);
        String location = readText("Location: ");
        int numberOfAnimals = readInt("Number of animals (1-1000): ", 1, 1000);
        boolean immediateDanger = readYesNo("Is the animal in immediate danger? (Y/N): ");

        System.out.println("Environmental risk examples:");
        System.out.println("  HIGH   - busy road, river, canal or drain, rooftop or high ledge");
        System.out.println("  MEDIUM - tree, building site, car park, inside a building");
        System.out.println("  LOW    - garden, park, backyard");
        String environmentalRisk = readOption("Environmental risk", RescueIncident.RISK_LEVELS);

        List<String> equipment = readOptionList("Special equipment needed", RescueTeam.EQUIPMENT_TYPES,
                true);
        String reporterName = readText("Reporter name: ");
        String reporterContact = readText("Reporter contact number: ");

        try {
            RescueIncident incident = incidentManager.createIncident(animalType, condition, location,
                    numberOfAnimals, immediateDanger, environmentalRisk, equipment, reporterName,
                    reporterContact);
            if (saveData()) {
                System.out.println("\nIncident reported successfully.");
            } else {
                System.out.println("\nIncident recorded in memory only. It was NOT saved to disk.");
            }
            System.out.println("Incident ID: " + incident.getId());
            System.out.println("Priority:    " + incident.getPriorityLevel()
                    + " (score " + incident.getPriorityScore() + ")");
        } catch (IllegalArgumentException e) {
            System.out.println("Incident not saved: " + e.getMessage());
        }
    }

    private static void viewIncident() {
        System.out.println("\n--- View Incident ---");
        RescueIncident incident = askForIncident();
        if (incident != null) {
            printIncidentDetails(incident);
        }
    }

    private static void listIncidents() {
        System.out.println("\n--- All Incidents (highest priority first) ---");
        List<RescueIncident> incidents = incidentManager.getIncidentsByPriority();

        if (incidents.isEmpty()) {
            System.out.println("No incidents have been reported yet.");
            return;
        }
        for (RescueIncident incident : incidents) {
            System.out.println(incident.getSummary());
        }
        System.out.println("Total incidents: " + incidents.size());
    }

    private static void listPendingIncidents() {
        System.out.println("\n--- Pending Incidents (most urgent first) ---");
        List<RescueIncident> pendingIncidents = incidentManager.getPendingIncidents();

        if (pendingIncidents.isEmpty()) {
            System.out.println("No incidents are waiting for a team.");
            return;
        }
        for (RescueIncident incident : pendingIncidents) {
            System.out.println(incident.getSummary());
        }
    }

    private static void registerTeam() {
        System.out.println("\n--- Register Rescue Team ---");
        String teamId = readText("Team ID (e.g. TEAM-A): ");
        if (teamManager.hasTeam(teamId)) {
            System.out.println("Team ID " + teamId.toUpperCase() + " already exists.");
            return;
        }

        List<String> members = readNames("Team members, separated by commas: ");
        List<String> animalTypes = readOptionList("Animal types handled", RescueIncident.ANIMAL_TYPES,
                false);
        List<String> skills = readOptionList("Rescue skills", RescueTeam.SKILLS, false);
        List<String> equipment = readOptionList("Equipment", RescueTeam.EQUIPMENT_TYPES, true);
        int maxIncidents = readInt("Maximum simultaneous incidents (1-10): ", 1, 10);

        TeamStatus status = TeamStatus.AVAILABLE;
        if (!readYesNo("Is the team available now? (Y/N): ")) {
            status = TeamStatus.UNAVAILABLE;
        }

        try {
            RescueTeam team = new RescueTeam(teamId, members, animalTypes, skills, equipment,
                    status, maxIncidents);
            teamManager.registerTeam(team);
            if (saveData()) {
                System.out.println("\nTeam registered successfully.");
            } else {
                System.out.println("\nTeam registered in memory only. It was NOT saved to disk.");
            }
            System.out.println(team.getSummary());
        } catch (IllegalArgumentException e) {
            System.out.println("Team not registered: " + e.getMessage());
        }
    }

    private static void listTeams() {
        System.out.println("\n--- Rescue Teams ---");
        List<RescueTeam> teams = teamManager.getAllTeams();

        if (teams.isEmpty()) {
            System.out.println("No rescue teams have been registered yet.");
            return;
        }
        for (RescueTeam team : teams) {
            System.out.println(team.getSummary());
        }
    }

    private static void searchSuitableTeams() {
        System.out.println("\n--- Search Suitable Teams ---");
        RescueIncident incident = askForIncident();
        if (incident == null) {
            return;
        }

        printRequirements(incident);
        List<RescueTeam> suitableTeams = teamManager.findSuitableTeams(incident);

        if (suitableTeams.isEmpty()) {
            System.out.println("No suitable team is available for " + incident.getId() + ".");
            return;
        }
        System.out.println("Suitable teams (least busy first):");
        for (RescueTeam team : suitableTeams) {
            System.out.println(team.getSummary());
        }
    }

    private static void assignRescueTeam() {
        System.out.println("\n--- Assign Rescue Team ---");
        List<RescueIncident> pendingIncidents = incidentManager.getPendingIncidents();

        if (pendingIncidents.isEmpty()) {
            System.out.println("No incidents are waiting for a team.");
            return;
        }
        System.out.println("Incidents waiting for a team (most urgent first):");
        for (RescueIncident incident : pendingIncidents) {
            System.out.println(incident.getSummary());
        }

        RescueIncident incident = askForIncident();
        if (incident == null) {
            return;
        }
        if (incident.getStatus() != IncidentStatus.PENDING_ASSIGNMENT) {
            System.out.println(incident.getId() + " is not waiting for a team. Its status is "
                    + incident.getStatus() + ".");
            return;
        }

        printRequirements(incident);
        List<RescueTeam> suitableTeams = teamManager.findSuitableTeams(incident);
        if (suitableTeams.isEmpty()) {
            System.out.println("No suitable team is available. " + incident.getId()
                    + " stays PENDING_ASSIGNMENT.");
            return;
        }

        System.out.println("Suitable teams (least busy first):");
        for (RescueTeam team : suitableTeams) {
            System.out.println(team.getSummary());
        }

        String teamId = readText("Team ID to assign: ");
        try {
            teamManager.assignTeam(incident, teamId);
            if (saveData()) {
                System.out.println("\n" + incident.getAssignedTeamId() + " assigned to "
                        + incident.getId() + ".");
            } else {
                System.out.println("\n" + incident.getAssignedTeamId() + " assigned to "
                        + incident.getId() + " in memory only. The assignment was NOT saved to disk.");
            }
            System.out.println(incident.getSummary());
            System.out.println(teamManager.getTeam(teamId).getSummary());
        } catch (IllegalArgumentException | IllegalStateException e) {
            System.out.println("Assignment failed: " + e.getMessage());
            System.out.println(incident.getId() + " stays PENDING_ASSIGNMENT.");
        }
    }

    private static void updateIncidentStatus() {
        System.out.println("\n--- Update Incident Status ---");
        RescueIncident incident = askForIncident();
        if (incident == null) {
            return;
        }
        printIncidentDetails(incident);

        if (incident.isCompleted()) {
            System.out.println(incident.getId() + " is already " + incident.getStatus()
                    + ". A completed incident cannot be changed.");
            return;
        }
        if (incident.getStatus() == IncidentStatus.PENDING_ASSIGNMENT) {
            System.out.println(incident.getId() + " has no team yet. Assign a team first (option 8).");
            return;
        }

        List<String> nextStatusNames = new ArrayList<>();
        for (IncidentStatus status : incident.getNextStatuses()) {
            nextStatusNames.add(status.name());
        }
        System.out.println("Allowed next status: " + String.join(" or ", nextStatusNames));

        String[] allStatusNames = new String[IncidentStatus.values().length];
        for (int i = 0; i < allStatusNames.length; i++) {
            allStatusNames[i] = IncidentStatus.values()[i].name();
        }
        String choice = readOption("New status", allStatusNames);

        try {
            teamManager.updateIncidentStatus(incident, IncidentStatus.valueOf(choice));
            if (saveData()) {
                System.out.println("\n" + incident.getId() + " is now " + incident.getStatus() + ".");
            } else {
                System.out.println("\n" + incident.getId() + " is now " + incident.getStatus()
                        + " in memory only. The change was NOT saved to disk.");
            }
            System.out.println(incident.getSummary());
            System.out.println(teamManager.getTeam(incident.getAssignedTeamId()).getSummary());
        } catch (IllegalArgumentException | IllegalStateException e) {
            System.out.println("Status not changed: " + e.getMessage());
        }
    }

    private static void generateRescueReport() {
        System.out.println("\n--- Generate Rescue Report ---");
        List<String> reportLines = reportGenerator.buildReport(incidentManager.getAllIncidents(),
                teamManager.getAllTeams(), LocalDateTime.now());
        for (String line : reportLines) {
            System.out.println(line);
        }

        try {
            reportGenerator.saveReport(reportLines);
            System.out.println("\nReport saved to " + reportGenerator.getReportPath());
        } catch (IOException e) {
            System.out.println("\nThe report was shown above but could not be saved.");
            System.out.println(e.getMessage());
        }
    }

    private static void processIncomingReports() {
        System.out.println("\n--- Process Incoming Reports ---");
        List<String> fileLines;
        try {
            fileLines = fileManager.readIncomingReports(INCOMING_FILE);
        } catch (FileNotFoundException e) {
            System.out.println(e.getMessage() + " No reports were processed.");
            return;
        } catch (IOException e) {
            System.out.println("Error: " + e.getMessage());
            System.out.println("No reports were processed.");
            return;
        }

        List<IncomingReportTask> tasks;
        try {
            tasks = IncomingReportTask.processAll(fileLines, fileManager, incidentManager,
                    WORKER_THREADS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.out.println("Processing was interrupted before it finished. Nothing was saved.");
            return;
        }

        int reportCount = 0;
        List<RescueIncident> added = new ArrayList<>();
        List<String> duplicates = new ArrayList<>();
        List<String> rejected = new ArrayList<>();
        for (IncomingReportTask task : tasks) {
            reportCount = reportCount + task.getReportCount();
            added.addAll(task.getAddedIncidents());
            duplicates.addAll(task.getDuplicateMessages());
            rejected.addAll(task.getRejectedMessages());
        }
        if (reportCount == 0) {
            System.out.println("There are no reports in " + INCOMING_FILE + ".");
            return;
        }

        System.out.println(reportCount + " report(s) processed by " + tasks.size() + " worker thread(s).");
        System.out.println("\nNew incidents (highest priority first): " + added.size());
        Collections.sort(added);
        for (RescueIncident incident : added) {
            System.out.println("  " + incident.getSummary());
        }
        System.out.println("Already in the system, so it is not added again: " + duplicates.size());
        for (String message : duplicates) {
            System.out.println("  " + message);
        }
        System.out.println("Rejected: " + rejected.size());
        for (String message : rejected) {
            System.out.println("  " + message);
        }

        // The new incidents are saved once, after every worker thread has finished
        if (added.isEmpty()) {
            System.out.println("\nNo new incidents were added, so nothing needed saving.");
        } else if (saveData()) {
            System.out.println("\n" + added.size() + " new incident(s) imported and saved.");
        } else {
            System.out.println("\n" + added.size() + " new incident(s) are in memory only. "
                    + "They were NOT saved to disk.");
        }
    }

    private static RescueIncident askForIncident() {
        System.out.print("Incident ID (e.g. INC-0001): ");
        String id = scanner.nextLine();

        try {
            return incidentManager.getIncident(id);
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
            return null;
        }
    }

    private static void printRequirements(RescueIncident incident) {
        System.out.println(incident.getSummary());
        System.out.println("Needs: animal type " + incident.getAnimalType()
                + ", skill " + incident.getRequiredSkill()
                + ", equipment " + listOrNone(incident.getSpecialEquipment()));
    }

    private static void printIncidentDetails(RescueIncident incident) {
        String danger = "NO";
        if (incident.isImmediateDanger()) {
            danger = "YES";
        }
        String team = incident.getAssignedTeamId();
        if (team.isEmpty()) {
            team = "NONE";
        }

        System.out.println("Incident ID:        " + incident.getId());
        System.out.println("Animal type:        " + incident.getAnimalType());
        System.out.println("Condition:          " + incident.getCondition());
        System.out.println("Number of animals:  " + incident.getNumberOfAnimals());
        System.out.println("Location:           " + incident.getLocation());
        System.out.println("Immediate danger:   " + danger);
        System.out.println("Environmental risk: " + incident.getEnvironmentalRisk());
        System.out.println("Special equipment:  " + listOrNone(incident.getSpecialEquipment()));
        System.out.println("Reporter:           " + incident.getReporterName()
                + " (" + incident.getReporterContact() + ")");
        System.out.println("Priority:           " + incident.getPriorityLevel()
                + " (score " + incident.getPriorityScore() + ")");
        System.out.println("Status:             " + incident.getStatus());
        System.out.println("Assigned team:      " + team);
    }

    private static String listOrNone(List<String> values) {
        if (values.isEmpty()) {
            return "NONE";
        }
        return String.join(", ", values);
    }

    private static int readInt(String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();

            try {
                int value = Integer.parseInt(input);
                if (value >= min && value <= max) {
                    return value;
                }
                System.out.println("Please enter a number between " + min + " and " + max + ".");
            } catch (NumberFormatException e) {
                System.out.println("\"" + input + "\" is not a whole number. Please try again.");
            }
        }
    }

    private static String readText(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();

            if (input.isEmpty()) {
                System.out.println("This field cannot be empty.");
            } else if (input.contains(",") || input.contains(";")) {
                System.out.println("Please do not use commas or semicolons.");
            } else {
                return input;
            }
        }
    }

    private static boolean readYesNo(String prompt) {
        while (true) {
            String input = readText(prompt).toUpperCase();
            if (input.equals("Y") || input.equals("YES")) {
                return true;
            }
            if (input.equals("N") || input.equals("NO")) {
                return false;
            }
            System.out.println("Please enter Y or N.");
        }
    }

    private static String readOption(String label, String[] allowedValues) {
        while (true) {
            String prompt = label + " (" + String.join(", ", allowedValues) + "): ";
            String input = readText(prompt).toUpperCase();
            if (isAllowed(input, allowedValues)) {
                return input;
            }
            System.out.println("\"" + input + "\" is not a valid choice.");
        }
    }

    private static List<String> readOptionList(String label, String[] allowedValues,
                                               boolean noneAllowed) {
        System.out.println(label + " options: " + String.join(", ", allowedValues));
        String prompt = label + ", separated by commas: ";
        if (noneAllowed) {
            prompt = label + ", separated by commas (or NONE): ";
        }

        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim().toUpperCase();
            List<String> values = new ArrayList<>();

            if (input.isEmpty() || input.equals("NONE")) {
                if (noneAllowed) {
                    return values;
                }
                System.out.println("Please enter at least one value.");
                continue;
            }

            boolean allValid = true;
            for (String item : input.split(",")) {
                String value = item.trim();
                if (!isAllowed(value, allowedValues)) {
                    System.out.println("\"" + value + "\" is not a valid choice.");
                    allValid = false;
                } else if (!values.contains(value)) {
                    values.add(value);
                }
            }
            if (allValid) {
                return values;
            }
        }
    }

    private static List<String> readNames(String prompt) {
        while (true) {
            System.out.print(prompt);
            List<String> names = new ArrayList<>();
            for (String part : scanner.nextLine().split(",")) {
                String name = part.trim();
                if (!name.isEmpty()) {
                    names.add(name);
                }
            }

            if (names.isEmpty()) {
                System.out.println("Please enter at least one name.");
            } else if (String.join("", names).contains(";")) {
                System.out.println("Please do not use semicolons.");
            } else {
                return names;
            }
        }
    }

    private static boolean isAllowed(String value, String[] allowedValues) {
        for (String allowed : allowedValues) {
            if (allowed.equals(value)) {
                return true;
            }
        }
        return false;
    }
}