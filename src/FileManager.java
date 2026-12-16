import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class FileManager {

    public static final String INCIDENT_HEADER = "incidentId,animalType,condition,location,"
            + "numberOfAnimals,immediateDanger,environmentalRisk,specialEquipment,"
            + "reporterName,reporterContact,priorityScore,priorityLevel,status,assignedTeamId";
    public static final String TEAM_HEADER =
            "teamId,members,animalTypes,skills,equipment,status,maxIncidents";
    public static final String INCOMING_HEADER = "animalType,condition,location,numberOfAnimals,"
            + "immediateDanger,environmentalRisk,specialEquipment,reporterName,reporterContact";

    private final String incidentFilePath;
    private final String teamFilePath;

    public FileManager(String incidentFilePath, String teamFilePath) {
        this.incidentFilePath = incidentFilePath;
        this.teamFilePath = teamFilePath;
    }

    public int loadTeams(TeamManager teamManager) throws IOException {
        List<String> lines = readLines(teamFilePath);
        int loaded = 0;
        int skipped = 0;

        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (isHeaderOrBlank(line, TEAM_HEADER, i)) {
                continue;
            }
            try {
                teamManager.registerTeam(parseTeam(line));
                loaded++;
            } catch (IllegalArgumentException e) {
                System.out.println("Skipped line " + (i + 1) + " of " + teamFilePath + ": "
                        + e.getMessage());
                skipped++;
            }
        }
        if (skipped > 0) {
            backupFile(teamFilePath, lines);
        }
        return loaded;
    }

    // Teams must be loaded first because each active incident is added back to its team's workload
    public int loadIncidents(IncidentManager incidentManager, TeamManager teamManager)
            throws IOException {
        List<String> lines = readLines(incidentFilePath);
        int loaded = 0;
        int skipped = 0;

        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (isHeaderOrBlank(line, INCIDENT_HEADER, i)) {
                continue;
            }
            try {
                RescueIncident incident = parseIncident(line);
                RescueTeam team = null;
                if (isActive(incident.getStatus())) {
                    team = teamManager.getTeam(incident.getAssignedTeamId());
                    if (!team.canAcceptIncident()) {
                        throw new IllegalArgumentException("team " + team.getId()
                                + " cannot take another incident.");
                    }
                }

                incidentManager.addIncident(incident);
                if (team != null) {
                    team.addIncident();
                }
                loaded++;
            } catch (IllegalArgumentException e) {
                System.out.println("Skipped line " + (i + 1) + " of " + incidentFilePath + ": "
                        + e.getMessage());
                skipped++;
            }
        }
        if (skipped > 0) {
            backupFile(incidentFilePath, lines);
        }
        return loaded;
    }

    public List<String> readIncomingReports(String filePath) throws IOException {
        if (!new File(filePath).exists()) {
            throw new FileNotFoundException(filePath + " was not found.");
        }
        return readLines(filePath);
    }

    public RescueIncident importIncomingReport(String line, IncidentManager incidentManager) {
        String[] fields = splitLine(line, 9);
        return incidentManager.createIncidentIfNew(fields[0], fields[1], fields[2],
                parseNumber(fields[3], "numberOfAnimals"), parseYesNo(fields[4]), fields[5],
                parseList(fields[6]), fields[7], fields[8]);
    }

    public void saveIncidents(List<RescueIncident> incidents) throws IOException {
        writeRecords(incidentFilePath, INCIDENT_HEADER, new ArrayList<RescueRecord>(incidents));
    }

    public void saveTeams(List<RescueTeam> teams) throws IOException {
        writeRecords(teamFilePath, TEAM_HEADER, new ArrayList<RescueRecord>(teams));
    }

    private void writeRecords(String filePath, String header, List<RescueRecord> records)
            throws IOException {
        File file = new File(filePath);
        if (file.getParentFile() != null) {
            file.getParentFile().mkdirs();
        }

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
            writer.write(header);
            writer.newLine();
            for (RescueRecord record : records) {
                writer.write(record.toCsvRow());
                writer.newLine();
            }
        }
    }

    // The next save rewrites the file without the skipped rows so the original must be copied first
    private void backupFile(String filePath, List<String> lines) throws IOException {
        String backupPath = filePath.replace(".csv", "_backup.csv");
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(backupPath))) {
            for (String line : lines) {
                writer.write(line);
                writer.newLine();
            }
            System.out.println("The original file was copied to " + backupPath
                    + " so the skipped rows are not lost.");
        } catch (IOException e) {
            throw new IOException("Could not create the backup " + backupPath + ": "
                    + e.getMessage(), e);
        }
    }

    private List<String> readLines(String filePath) throws IOException {
        List<String> lines = new ArrayList<>();
        File file = new File(filePath);

        if (!file.exists()) {
            System.out.println(filePath + " was not found. Starting with no saved data; "
                    + "the file will be created when data is saved.");
            return lines;
        }

        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line = reader.readLine();
            while (line != null) {
                lines.add(line);
                line = reader.readLine();
            }
        } catch (IOException e) {
            throw new IOException("Could not read " + filePath + ": " + e.getMessage(), e);
        }
        return lines;
    }

    private boolean isHeaderOrBlank(String line, String header, int index) {
        return line.trim().isEmpty() || (index == 0 && line.trim().equals(header));
    }

    private RescueTeam parseTeam(String line) {
        String[] fields = splitLine(line, 7);
        return new RescueTeam(fields[0], parseList(fields[1]), parseList(fields[2]),
                parseList(fields[3]), parseList(fields[4]), parseTeamStatus(fields[5]),
                parseNumber(fields[6], "maxIncidents"));
    }

    private RescueIncident parseIncident(String line) {
        String[] fields = splitLine(line, 14);

        int priorityScore = parseNumber(fields[10], "priorityScore");
        if (priorityScore < 0 || priorityScore > 100) {
            throw new IllegalArgumentException("priorityScore must be between 0 and 100.");
        }

        IncidentStatus status = parseIncidentStatus(fields[12]);
        String teamId = fields[13].trim();
        if (status == IncidentStatus.PENDING_ASSIGNMENT && !teamId.isEmpty()) {
            throw new IllegalArgumentException("a PENDING_ASSIGNMENT incident cannot have a team ID.");
        }
        if (status != IncidentStatus.PENDING_ASSIGNMENT && teamId.isEmpty()) {
            throw new IllegalArgumentException("an incident with status " + status
                    + " must have a team ID.");
        }

        return new RescueIncident(fields[0], fields[1], fields[2], fields[3],
                parseNumber(fields[4], "numberOfAnimals"), parseYesNo(fields[5]), fields[6],
                parseList(fields[7]), fields[8], fields[9], priorityScore,
                parsePriorityLevel(fields[11]), status, teamId);
    }

    // The -1 keeps empty fields at the end of the line such as a missing assignedTeamId
    private String[] splitLine(String line, int expectedFields) {
        String[] fields = line.split(",", -1);
        if (fields.length != expectedFields) {
            throw new IllegalArgumentException("expected " + expectedFields + " values but found "
                    + fields.length + ".");
        }
        return fields;
    }

    private List<String> parseList(String cell) {
        List<String> values = new ArrayList<>();
        if (cell.trim().equalsIgnoreCase("NONE") || cell.trim().isEmpty()) {
            return values;
        }
        for (String value : cell.split(";")) {
            values.add(value.trim());
        }
        return values;
    }

    private int parseNumber(String value, String fieldName) {
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(fieldName + " '" + value + "' is not a whole number.");
        }
    }

    private boolean parseYesNo(String value) {
        if (value.trim().equalsIgnoreCase("YES")) {
            return true;
        }
        if (value.trim().equalsIgnoreCase("NO")) {
            return false;
        }
        throw new IllegalArgumentException("immediateDanger must be YES or NO, not '" + value + "'.");
    }

    private PriorityLevel parsePriorityLevel(String value) {
        for (PriorityLevel level : PriorityLevel.values()) {
            if (level.name().equals(value.trim())) {
                return level;
            }
        }
        throw new IllegalArgumentException("'" + value + "' is not a valid priority level.");
    }

    private IncidentStatus parseIncidentStatus(String value) {
        for (IncidentStatus status : IncidentStatus.values()) {
            if (status.name().equals(value.trim())) {
                return status;
            }
        }
        throw new IllegalArgumentException("'" + value + "' is not a valid incident status.");
    }

    private TeamStatus parseTeamStatus(String value) {
        for (TeamStatus status : TeamStatus.values()) {
            if (status.name().equals(value.trim())) {
                return status;
            }
        }
        throw new IllegalArgumentException("'" + value + "' is not a valid team status.");
    }

    private boolean isActive(IncidentStatus status) {
        return status == IncidentStatus.ASSIGNED || status == IncidentStatus.IN_PROGRESS;
    }
}