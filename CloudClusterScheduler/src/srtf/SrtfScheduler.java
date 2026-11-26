/*
 * Class: SrtfScheduler
 * 
 *
 * Purpose:
 * Implements the Preemptive SJF (SRTF) scheduling algorithm.
 *
 * Responsibilities:
 * - Select the process with the shortest remaining time.
 * - Handle process arrivals and preemption.
 * - Handle context switching.
 * - Generate the scheduling result.
 */

package srtf;

import core.Process;
import core.QueueSnapshot;
import core.ScheduleEvent;
import core.SimulationResult;
import shared.MetricsCalculator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class SrtfScheduler {

    private static final class ProcessEntry {
        final Process process;
        final int order;

        ProcessEntry(Process process, int order) {
            this.process = process;
            this.order = order;
        }
    }

    private static final class EventAccumulator {
        final SimulationResult result;
        String activePid;
        String activeType;
        int activeStart;

        EventAccumulator(SimulationResult result) {
            this.result = result;
        }

        void recordTick(int time, String pid, String eventType) {
            if (!eventType.equals(activeType) || !pid.equals(activePid)) {
                flush(time);
                activePid = pid;
                activeType = eventType;
                activeStart = time;
            }
        }

        void flush(int endTime) {
            if (activeType != null && endTime > activeStart) {
                result.addEvent(new ScheduleEvent(activePid, activeStart, endTime, activeType));
            }
        }
    }

    public SimulationResult schedule(List<Process> processes, int cs) {
        if (cs < 0) {
            throw new IllegalArgumentException("Context switch time cannot be negative: " + cs);
        }

        SimulationResult result = new SimulationResult();
        if (processes == null || processes.isEmpty()) {
            return result;
        }

        List<ProcessEntry> allEntries = cloneAndOrderProcesses(processes);
        Map<String, Process> clonedOriginals = new LinkedHashMap<>();
        for (ProcessEntry entry : allEntries) {
            Process p = entry.process;
            clonedOriginals.put(p.getProcessId(), p);
        }

        List<ProcessEntry> unarrived = new ArrayList<>(allEntries);
        List<ProcessEntry> readyQueue = new ArrayList<>();
        EventAccumulator accumulator = new EventAccumulator(result);

        int currentTime = 0;
        int completedCount = 0;
        int totalProcesses = allEntries.size();

        ProcessEntry current = null;
        ProcessEntry lastExecuted = null;
        ProcessEntry pendingSwitchTarget = null;
        int csRemaining = 0;

        while (completedCount < totalProcesses) {
            admitArrivals(unarrived, readyQueue, currentTime);

            // If a context switch finished right at currentTime, load the target process.
            if (csRemaining == 0 && pendingSwitchTarget != null) {
                current = pendingSwitchTarget;
                lastExecuted = current;
                pendingSwitchTarget = null;
            }

            if (csRemaining > 0) {
                recordContextSwitchTick(result, accumulator, currentTime, readyQueue, pendingSwitchTarget);
                csRemaining--;
                currentTime++;
                continue;
            }

            ProcessEntry best = selectShortestRemaining(readyQueue);

            if (best == null) {
                lastExecuted = null;
                current = null;
                result.addSnapshot(new QueueSnapshot(
                        currentTime,
                        "IDLE",
                        Collections.emptyList(),
                        Collections.emptyList()
                ));
                accumulator.recordTick(currentTime, "IDLE", "IDLE");
                currentTime++;
                continue;
            }

            // Preempt only when a ready process has strictly shorter remaining time than current.
            if (current == null || best.process.getRemainingTime() < current.process.getRemainingTime()) {
                boolean needsContextSwitch = (cs > 0) && (lastExecuted != null) && (lastExecuted != best);
                if (needsContextSwitch) {
                    current = null;
                    pendingSwitchTarget = best;
                    csRemaining = cs;
                    recordContextSwitchTick(result, accumulator, currentTime, readyQueue, pendingSwitchTarget);
                    csRemaining--;
                    currentTime++;
                    continue;
                }
                current = best;
            }

            lastExecuted = current;
            result.addSnapshot(new QueueSnapshot(
                    currentTime,
                    current.process.getProcessId(),
                    formatReadyQueue(readyQueue, current),
                    Collections.emptyList()
            ));
            accumulator.recordTick(currentTime, current.process.getProcessId(), "RUN");

            int remaining = current.process.getRemainingTime() - 1;
            current.process.setRemainingTime(remaining);
            currentTime++;

            if (remaining == 0) {
                readyQueue.remove(current);
                completedCount++;
                current = null;
            }
        }

        accumulator.flush(currentTime);
        result.addSnapshot(new QueueSnapshot(
                currentTime,
                "DONE",
                Collections.emptyList(),
                Collections.emptyList()
        ));

        MetricsCalculator calculator = new MetricsCalculator(new ArrayList<>(clonedOriginals.values()), result);
        calculator.calculateAll();

        return result;
    }

    private void recordContextSwitchTick(SimulationResult result,
                                         EventAccumulator accumulator,
                                         int currentTime,
                                         List<ProcessEntry> readyQueue,
                                         ProcessEntry target) {
        String targetPid = target.process.getProcessId();
        result.addSnapshot(new QueueSnapshot(
                currentTime,
                "CS -> " + targetPid,
                formatReadyQueue(readyQueue, null),
                Collections.emptyList()
        ));
        accumulator.recordTick(currentTime, targetPid, "CS");
    }

    private List<ProcessEntry> cloneAndOrderProcesses(List<Process> processes) {
        List<ProcessEntry> entries = new ArrayList<>(processes.size());
        for (int i = 0; i < processes.size(); i++) {
            Process p = processes.get(i);
            if (p.getArrivalTime() < 0) {
                throw new IllegalArgumentException("Arrival time cannot be negative for " + p.getProcessId());
            }
            if (p.getBurstTime() <= 0) {
                throw new IllegalArgumentException("Burst time must be positive for " + p.getProcessId());
            }
            Process copy = new Process(p.getProcessId(), p.getArrivalTime(), p.getBurstTime(), p.getPriority());
            entries.add(new ProcessEntry(copy, i));
        }
        entries.sort(Comparator.comparingInt((ProcessEntry e) -> e.process.getArrivalTime())
                .thenComparingInt(e -> e.order));
        return entries;
    }

    private void admitArrivals(List<ProcessEntry> unarrived, List<ProcessEntry> readyQueue, int time) {
        while (!unarrived.isEmpty() && unarrived.get(0).process.getArrivalTime() <= time) {
            readyQueue.add(unarrived.remove(0));
        }
    }

    private ProcessEntry selectShortestRemaining(List<ProcessEntry> readyQueue) {
        if (readyQueue.isEmpty()) {
            return null;
        }
        ProcessEntry best = readyQueue.get(0);
        for (int i = 1; i < readyQueue.size(); i++) {
            ProcessEntry candidate = readyQueue.get(i);
            int remCmp = Integer.compare(candidate.process.getRemainingTime(), best.process.getRemainingTime());
            if (remCmp < 0) {
                best = candidate;
            } else if (remCmp == 0) {
                int arrCmp = Integer.compare(candidate.process.getArrivalTime(), best.process.getArrivalTime());
                if (arrCmp < 0 || (arrCmp == 0 && candidate.order < best.order)) {
                    best = candidate;
                }
            }
        }
        return best;
    }

    private List<String> formatReadyQueue(List<ProcessEntry> readyQueue, ProcessEntry running) {
        List<ProcessEntry> sorted = new ArrayList<>();
        for (ProcessEntry entry : readyQueue) {
            if (entry != running) {
                sorted.add(entry);
            }
        }
        sorted.sort(Comparator.comparingInt((ProcessEntry e) -> e.process.getRemainingTime())
                .thenComparingInt(e -> e.process.getArrivalTime())
                .thenComparingInt(e -> e.order));

        List<String> labels = new ArrayList<>(sorted.size());
        for (ProcessEntry entry : sorted) {
            labels.add(entry.process.getProcessId() + " (remaining: " + entry.process.getRemainingTime() + ")");
        }
        return labels;
    }
}
