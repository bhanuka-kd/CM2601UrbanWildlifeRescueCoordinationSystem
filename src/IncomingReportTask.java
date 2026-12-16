import java.util.ArrayList;
import java.util.List;

public class IncomingReportTask implements Runnable {

    private final FileManager fileManager;
    private final IncidentManager incidentManager;
    private final List<Integer> lineNumbers = new ArrayList<>();
    private final List<String> lines = new ArrayList<>();

    private final List<RescueIncident> addedIncidents = new ArrayList<>();
    private final List<String> duplicateMessages = new ArrayList<>();
    private final List<String> rejectedMessages = new ArrayList<>();
    private String threadName = "";

    public IncomingReportTask(FileManager fileManager, IncidentManager incidentManager) {
        this.fileManager = fileManager;
        this.incidentManager = incidentManager;
    }

    public void addReport(int lineNumber, String line) {
        lineNumbers.add(lineNumber);
        lines.add(line);
    }

    // Each task writes only to its own result lists so the threads never share a list
    @Override
    public void run() {
        threadName = Thread.currentThread().getName();
        for (int i = 0; i < lines.size(); i++) {
            String label = "Line " + lineNumbers.get(i) + ": ";
            try {
                RescueIncident incident = fileManager.importIncomingReport(lines.get(i),
                        incidentManager);
                if (incident == null) {
                    duplicateMessages.add(label + "this report is already in the system.");
                } else {
                    addedIncidents.add(incident);
                }
            } catch (IllegalArgumentException e) {
                rejectedMessages.add(label + e.getMessage());
            } catch (RuntimeException e) {
                rejectedMessages.add(label + "unexpected error (" + e + ").");
            }
        }
    }

    // The reports are split into at most threadCount batches
    public static List<IncomingReportTask> processAll(List<String> fileLines, FileManager fileManager,
                                                      IncidentManager incidentManager,
                                                      int threadCount) throws InterruptedException {
        if (threadCount < 1) {
            throw new IllegalArgumentException("At least one thread is needed.");
        }

        List<Integer> reportLineNumbers = new ArrayList<>();
        List<String> reports = new ArrayList<>();
        for (int i = 0; i < fileLines.size(); i++) {
            String line = fileLines.get(i);
            boolean isHeader = i == 0
                    && line.replace("\uFEFF", "").trim().equalsIgnoreCase(FileManager.INCOMING_HEADER);
            if (!isHeader && !line.trim().isEmpty()) {
                reportLineNumbers.add(i + 1);
                reports.add(line);
            }
        }

        List<IncomingReportTask> tasks = new ArrayList<>();
        int batchSize = (reports.size() + threadCount - 1) / threadCount;
        for (int i = 0; i < reports.size(); i++) {
            if (i % batchSize == 0) {
                tasks.add(new IncomingReportTask(fileManager, incidentManager));
            }
            tasks.get(tasks.size() - 1).addReport(reportLineNumbers.get(i), reports.get(i));
        }

        List<Thread> threads = new ArrayList<>();
        for (int i = 0; i < tasks.size(); i++) {
            Thread thread = new Thread(tasks.get(i), "ReportWorker-" + (i + 1));
            threads.add(thread);
            thread.start();
        }
        for (Thread thread : threads) {
            thread.join();
        }
        return tasks;
    }

    public int getReportCount() {
        return lines.size();
    }

    public List<RescueIncident> getAddedIncidents() {
        return new ArrayList<>(addedIncidents);
    }

    public List<String> getDuplicateMessages() {
        return new ArrayList<>(duplicateMessages);
    }

    public List<String> getRejectedMessages() {
        return new ArrayList<>(rejectedMessages);
    }

    public String getThreadName() {
        return threadName;
    }
}