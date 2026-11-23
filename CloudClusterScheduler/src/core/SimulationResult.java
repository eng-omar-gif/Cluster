/*
 * Class: SimulationResult
 * 
 *
 * Purpose:
 * Stores and organizes the results produced by a scheduling algorithm.
 *
 * Responsibilities:
 * - Store the execution timeline.
 * - Store process scheduling results.
 * - Store Gantt Chart information.
 * - Store ACS queue snapshots when available.
 * - Provide the results to the GUI and metrics calculator.
 */

package core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class SimulationResult {
    private final List<ScheduleEvent> timeline = new ArrayList<>();
    private final List<QueueSnapshot> snapshots = new ArrayList<>();
    private final Map<String, ProcessMetrics> processMetrics = new LinkedHashMap<>();

    public void addEvent(ScheduleEvent event)          { timeline.add(event); }
    public void addSnapshot(QueueSnapshot snapshot)    { snapshots.add(snapshot); }
    public void putMetrics(String processId, ProcessMetrics metrics) {
        processMetrics.put(processId, metrics);
    }
    public List<ScheduleEvent> getTimeline() {
        return Collections.unmodifiableList(timeline);
    }
    public List<QueueSnapshot> getSnapshots() {
        return Collections.unmodifiableList(snapshots);
    }
    public Map<String, ProcessMetrics> getProcessMetrics() {
        return Collections.unmodifiableMap(processMetrics);
    }
}

