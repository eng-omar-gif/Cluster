/*
 * Class: MetricsCalculator
 * Shared Component
 *
 * Purpose:
 * Calculates scheduling performance metrics for completed simulations.
 *
 * Responsibilities:
 * - Calculate Waiting Time for each process.
 * - Calculate Turnaround Time for each process.
 * - Calculate Response Time for each process.
 * - Calculate Average Waiting Time.
 * - Calculate Average Turnaround Time.
 * - Provide calculated metrics to the GUI.
 */

package shared;

import core.Process;
import core.ProcessMetrics;
import core.ScheduleEvent;
import core.SimulationResult;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class MetricsCalculator {
    private List<Process> processes;
    private SimulationResult result;

    private final Map<String, Integer> finishTimes = new LinkedHashMap<>();
    private final Map<String, Integer> firstRunTimes = new LinkedHashMap<>();
    private final Map<String, Integer> turnaroundTimes = new LinkedHashMap<>();
    private final Map<String, Integer> waitingTimes = new LinkedHashMap<>();
    private final Map<String, Integer> responseTimes = new LinkedHashMap<>();

    private double averageWaitingTime;
    private double averageTurnaroundTime;
    private double averageResponseTime;

    public MetricsCalculator() {
    }

    public MetricsCalculator(List<Process> processes, SimulationResult result) {
        setSimulationData(processes, result);
    }

    public void setSimulationData(List<Process> processes, SimulationResult result) {
        this.processes = processes;
        this.result = result;
        resetCalculatedValues();
        extractTimelineBounds();
    }

    public void calculateAll() {
        calculateTurnaroundTime();
        calculateWaitingTime();
        calculateResponseTime();
        calculateAverages();
    }

    public void calculateAll(List<Process> processes, SimulationResult result) {
        setSimulationData(processes, result);
        calculateAll();
    }

    public void calculateWaitingTime() {
        if (processes == null || result == null) {
            return;
        }
        if (turnaroundTimes.isEmpty()) {
            calculateTurnaroundTime();
        }
        for (Process p : processes) {
            String pid = p.getProcessId();
            int tat = turnaroundTimes.getOrDefault(pid, 0);
            int wt = Math.max(0, tat - p.getBurstTime());
            waitingTimes.put(pid, wt);
        }
        syncProcessMetrics();
    }

    public void calculateTurnaroundTime() {
        if (processes == null || result == null) {
            return;
        }
        if (finishTimes.isEmpty() && !result.getTimeline().isEmpty()) {
            extractTimelineBounds();
        }
        for (Process p : processes) {
            String pid = p.getProcessId();
            Integer finish = finishTimes.get(pid);
            int tat = (finish != null) ? (finish - p.getArrivalTime()) : 0;
            turnaroundTimes.put(pid, tat);
        }
        syncProcessMetrics();
    }

    public void calculateResponseTime() {
        if (processes == null || result == null) {
            return;
        }
        if (firstRunTimes.isEmpty() && !result.getTimeline().isEmpty()) {
            extractTimelineBounds();
        }
        for (Process p : processes) {
            String pid = p.getProcessId();
            Integer firstRun = firstRunTimes.get(pid);
            int rt = (firstRun != null) ? (firstRun - p.getArrivalTime()) : 0;
            responseTimes.put(pid, rt);
        }
        syncProcessMetrics();
    }

    public void calculateAverages() {
        if (processes == null || processes.isEmpty()) {
            averageWaitingTime = 0.0;
            averageTurnaroundTime = 0.0;
            averageResponseTime = 0.0;
            return;
        }
        if (turnaroundTimes.isEmpty() || waitingTimes.isEmpty() || responseTimes.isEmpty()) {
            calculateTurnaroundTime();
            calculateWaitingTime();
            calculateResponseTime();
        }

        double totalWait = 0.0;
        double totalTurnaround = 0.0;
        double totalResponse = 0.0;

        for (Process p : processes) {
            String pid = p.getProcessId();
            totalWait += waitingTimes.getOrDefault(pid, 0);
            totalTurnaround += turnaroundTimes.getOrDefault(pid, 0);
            totalResponse += responseTimes.getOrDefault(pid, 0);
        }

        int count = processes.size();
        averageWaitingTime = totalWait / count;
        averageTurnaroundTime = totalTurnaround / count;
        averageResponseTime = totalResponse / count;
    }

    public double getAverageWaitingTime() {
        return averageWaitingTime;
    }

    public double getAverageTurnaroundTime() {
        return averageTurnaroundTime;
    }

    public double getAverageResponseTime() {
        return averageResponseTime;
    }

    public Map<String, Integer> getWaitingTimes() {
        return Collections.unmodifiableMap(waitingTimes);
    }

    public Map<String, Integer> getTurnaroundTimes() {
        return Collections.unmodifiableMap(turnaroundTimes);
    }

    public Map<String, Integer> getResponseTimes() {
        return Collections.unmodifiableMap(responseTimes);
    }

    private void resetCalculatedValues() {
        finishTimes.clear();
        firstRunTimes.clear();
        turnaroundTimes.clear();
        waitingTimes.clear();
        responseTimes.clear();
        averageWaitingTime = 0.0;
        averageTurnaroundTime = 0.0;
        averageResponseTime = 0.0;
    }

    private void extractTimelineBounds() {
        if (result == null) {
            return;
        }
        for (ScheduleEvent event : result.getTimeline()) {
            if (!"RUN".equals(event.getEventType())) {
                continue;
            }
            String pid = event.getProcessId();
            firstRunTimes.merge(pid, event.getStartTime(), Math::min);
            finishTimes.merge(pid, event.getEndTime(), Math::max);
        }
    }

    private void syncProcessMetrics() {
        if (processes == null || result == null) {
            return;
        }
        for (Process p : processes) {
            String pid = p.getProcessId();
            int finish = finishTimes.getOrDefault(pid, 0);
            int wt = waitingTimes.getOrDefault(pid, 0);
            int tat = turnaroundTimes.getOrDefault(pid, 0);
            int rt = responseTimes.getOrDefault(pid, 0);
            result.putMetrics(pid, new ProcessMetrics(finish, wt, tat, rt));
        }
    }
}
