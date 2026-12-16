import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class IncomingReportTaskTest {

    private final FileManager fileManager = new FileManager("unused_incidents.csv", "unused_teams.csv");

    private List<String> sampleFile() {
        List<String> lines = new ArrayList<>();
        lines.add(FileManager.INCOMING_HEADER);
        for (int i = 1; i <= 5; i++) {
            lines.add("BIRD,INJURED,Street " + i + ",1,NO,LOW,NONE,Reporter " + i + ",077000000" + i);
        }
        lines.add("");
        lines.add("FISH,INJURED,Beira Lake,1,NO,LOW,NONE,Test Reporter,0700000000");
        lines.add("BIRD,INJURED,Beira Lake,1,NO,LOW");
        return lines;
    }

    private int countAdded(List<IncomingReportTask> tasks) {
        int added = 0;
        for (IncomingReportTask task : tasks) {
            added = added + task.getAddedIncidents().size();
        }
        return added;
    }

    @Test
    void validReportsAreAddedAndInvalidOnesRejected() throws InterruptedException {
        IncidentManager incidents = new IncidentManager();

        List<IncomingReportTask> tasks = IncomingReportTask.processAll(sampleFile(), fileManager,
                incidents, 3);

        int reports = 0;
        int rejected = 0;
        for (IncomingReportTask task : tasks) {
            reports = reports + task.getReportCount();
            rejected = rejected + task.getRejectedMessages().size();
        }
        assertEquals(7, reports);
        assertEquals(5, countAdded(tasks));
        assertEquals(2, rejected);
        assertEquals(5, incidents.getAllIncidents().size());
    }

    @Test
    void everyNewIncidentGetsADifferentId() throws InterruptedException {
        IncidentManager incidents = new IncidentManager();

        IncomingReportTask.processAll(sampleFile(), fileManager, incidents, 3);

        Set<String> ids = new HashSet<>();
        for (RescueIncident incident : incidents.getAllIncidents()) {
            ids.add(incident.getId());
        }
        assertEquals(Set.of("INC-0001", "INC-0002", "INC-0003", "INC-0004", "INC-0005"), ids);
    }

    @Test
    void processingTheSameFileTwiceAddsNothingNew() throws InterruptedException {
        IncidentManager incidents = new IncidentManager();
        IncomingReportTask.processAll(sampleFile(), fileManager, incidents, 3);

        List<IncomingReportTask> secondRun = IncomingReportTask.processAll(sampleFile(), fileManager,
                incidents, 3);

        int duplicates = 0;
        for (IncomingReportTask task : secondRun) {
            duplicates = duplicates + task.getDuplicateMessages().size();
        }
        assertEquals(0, countAdded(secondRun));
        assertEquals(5, duplicates);
        assertEquals(5, incidents.getAllIncidents().size());
    }
}
