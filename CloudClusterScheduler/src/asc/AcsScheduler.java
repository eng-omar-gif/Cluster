
package asc;

import core.Process;
import core.QueueSnapshot;
import core.ScheduleEvent;
import core.SimulationResult;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Class: AcsScheduler
 *
 * Purpose:
 * Simulates the Adaptive Container Scheduler (ACS).
 *
 * Responsibilities:
 * - Schedule new processes using Tier 1 Round Robin.
 * - Demote unfinished processes from Tier 1 to Tier 2.
 * - Schedule Tier 2 processes using non-preemptive priority.
 * - Apply aging to processes waiting in Tier 2.
 * - Account for context switching.
 * - Record execution events and queue snapshots.
 * - Return the simulation result.
 *
 * Metrics calculation is handled separately by MetricsCalculator.
 */
public class AcsScheduler {

    

    private final int quantum;
    private final int contextSwitchTime;
    private final int agingInterval;

    private List<RuntimeProcess> allProcesses;
    private List<RuntimeProcess> tier1Queue;
    private List<RuntimeProcess> tier2Queue;

    private SimulationResult result;

    private int currentTime;
    private String previousProcessId;

    /**
     * Stores the scheduling information of a process
     * without modifying the original Process object.
     */
    private static class RuntimeProcess {

        private final Process process;
        private final int originalPriority;

        private int remainingTime;
        private int tier2EntryTime;
        private boolean completed;

        private RuntimeProcess(Process process) {
            this.process = process;
            this.originalPriority = process.getPriority();

            this.remainingTime = process.getBurstTime();
            this.tier2EntryTime = -1;
            this.completed = false;
        }

        private String getId() {
            return process.getProcessId();
        }

        private int getArrivalTime() {
            return process.getArrivalTime();
        }

        /**
         * Calculates the effective priority using aging.
         * A smaller priority value means a higher priority.
         */
        private int getEffectivePriority(int time, int agingInterval) {

            int waitingTime = time - tier2EntryTime;
            int agingSteps = waitingTime / agingInterval;

            return originalPriority - agingSteps;
        }
    }



    public AcsScheduler(
            int quantum,
            int contextSwitchTime,
            int agingInterval) {

        if (quantum <= 0) {
            throw new IllegalArgumentException(
                    "Quantum must be greater than zero."
            );
        }

        if (contextSwitchTime < 0) {
            throw new IllegalArgumentException(
                    "Context switch time cannot be negative."
            );
        }

        if (agingInterval <= 0) {
            throw new IllegalArgumentException(
                    "Aging interval must be greater than zero."
            );
        }

        this.quantum = quantum;
        this.contextSwitchTime = contextSwitchTime;
        this.agingInterval = agingInterval;
    }

    /**
     * Starts the ACS simulation.
     *
     * @param processes input processes
     * @return SimulationResult containing the timeline and snapshots
     */
    public SimulationResult run(List<Process> processes) {

        if (processes == null) {
            throw new IllegalArgumentException(
                    "Process list cannot be null."
            );
        }

        initialize(processes);

        while (!allProcessesCompleted()) {

            addArrivedProcesses();

            // If both queues are empty, the CPU is idle.
            if (tier1Queue.isEmpty() && tier2Queue.isEmpty()) {
                handleIdleTime();
                continue;
            }

            RuntimeProcess selectedProcess = selectNextProcess();

            // Account for context switching before running the next process.
            if (needsContextSwitch(selectedProcess)) {
                performContextSwitch();

                // New processes may have arrived during context switching.
                addArrivedProcesses();

                // Re-select after the context switch.
                selectedProcess = selectNextProcess();
            }

            if (selectedProcess == null) {
                continue;
            }

            if (tier1Queue.contains(selectedProcess)) {
                runTier1(selectedProcess);
            } else {
                runTier2(selectedProcess);
            }

            previousProcessId = selectedProcess.getId();
        }

        return result;
    }

    /**
     * Initializes all simulation data.
     */
    private void initialize(List<Process> processes) {

        allProcesses = new ArrayList<>();
        tier1Queue = new ArrayList<>();
        tier2Queue = new ArrayList<>();

        result = new SimulationResult();

        currentTime = 0;
        previousProcessId = null;

        Set<String> processIds = new HashSet<>();

        for (Process process : processes) {

            if (process == null) {
                throw new IllegalArgumentException(
                        "Process list cannot contain null."
                );
            }

            if (process.getArrivalTime() < 0
                    || process.getBurstTime() <= 0) {
                throw new IllegalArgumentException(
                        "Invalid arrival time or burst time for "
                                + process.getProcessId()
                );
            }

            if (!processIds.add(process.getProcessId())) {
                throw new IllegalArgumentException(
                        "Duplicate process ID: " + process.getProcessId()
                );
            }

            allProcesses.add(new RuntimeProcess(process));
        }

        // Processes are checked in arrival-time order.
        allProcesses.sort(
                Comparator.comparingInt(RuntimeProcess::getArrivalTime)
        );
    }

    /**
     * Checks whether all processes have completed.
     */
    private boolean allProcessesCompleted() {

        for (RuntimeProcess process : allProcesses) {

            if (!process.completed) {
                return false;
            }
        }

        return true;
    }

    /**
     * Adds newly arrived processes to Tier 1.
     */
    private void addArrivedProcesses() {

        for (RuntimeProcess process : allProcesses) {

            if (!process.completed
                    && process.getArrivalTime() <= currentTime
                    && process.tier2EntryTime == -1
                    && !tier1Queue.contains(process)) {

                tier1Queue.add(process);
            }
        }
    }

    /**
     * Tier 1 always has priority over Tier 2.
     * If Tier 1 is empty, select the Tier 2 process
     * with the highest effective priority.
     */
    private RuntimeProcess selectNextProcess() {

        if (!tier1Queue.isEmpty()) {
            return tier1Queue.get(0);
        }

        if (tier2Queue.isEmpty()) {
            return null;
        }

        return tier2Queue.stream()
                .min(
                        Comparator
                                .comparingInt(
                                        (RuntimeProcess p) ->
                                                p.getEffectivePriority(
                                                        currentTime,
                                                        agingInterval
                                                )
                                )
                                .thenComparingInt(
                                        RuntimeProcess::getArrivalTime
                                )
                )
                .orElse(null);
    }

    /**
     * Checks whether a context switch is required.
     */
    private boolean needsContextSwitch(RuntimeProcess nextProcess) {

        return contextSwitchTime > 0
                && previousProcessId != null
                && !previousProcessId.equals(nextProcess.getId());
    }

    /**
     * Performs context switching.
     * New processes can arrive while the CPU is switching.
     */
    private void performContextSwitch() {

        int startTime = currentTime;

        int endTime = currentTime + contextSwitchTime;

        while (currentTime < endTime) {

            addArrivedProcesses();

            recordSnapshot(null);

            currentTime++;
        }

        addArrivedProcesses();

        RuntimeProcess nextProcess = selectNextProcess();

        if (nextProcess != null) {

            result.addEvent(
                    new ScheduleEvent(
                            previousProcessId + " -> "
                                    + nextProcess.getId(),
                            startTime,
                            currentTime,
                            "CS"
                    )
            );
        }
    }

    /**
     * Executes a process in Tier 1 using Round Robin.
     *
     * If the process consumes its entire quantum
     * without completing, it is demoted to Tier 2.
     */
    private void runTier1(RuntimeProcess process) {

        int startTime = currentTime;
        int executedTime = 0;

        while (executedTime < quantum
                && process.remainingTime > 0) {

            addArrivedProcesses();

            recordSnapshot(process.getId());

            process.remainingTime--;

            currentTime++;
            executedTime++;
        }

        // Record the complete execution interval.
        result.addEvent(
                new ScheduleEvent(
                        process.getId(),
                        startTime,
                        currentTime,
                        "RUN"
                )
        );

        // Remove the process from Tier 1 after its time slice.
        tier1Queue.remove(process);

        if (process.remainingTime == 0) {

            process.completed = true;

        } else {

            // The process used its full quantum and is demoted.
            process.tier2EntryTime = currentTime;

            tier2Queue.add(process);
        }
    }

    /**
     * Executes a Tier 2 process until completion.
     *
     * Tier 2 is non-preemptive, so newly arrived
     * Tier 1 processes must wait until this process finishes.
     */
    private void runTier2(RuntimeProcess process) {

        int startTime = currentTime;

        while (process.remainingTime > 0) {

            addArrivedProcesses();

            recordSnapshot(process.getId());

            process.remainingTime--;

            currentTime++;
        }

        result.addEvent(
                new ScheduleEvent(
                        process.getId(),
                        startTime,
                        currentTime,
                        "RUN"
                )
        );

        tier2Queue.remove(process);

        process.completed = true;
    }

    /**
     * Handles periods when no process is ready.
     */
    private void handleIdleTime() {

        int startTime = currentTime;
        int nextArrivalTime = Integer.MAX_VALUE;

        for (RuntimeProcess process : allProcesses) {

            if (!process.completed
                    && process.getArrivalTime() > currentTime) {

                nextArrivalTime = Math.min(
                        nextArrivalTime,
                        process.getArrivalTime()
                );
            }
        }

        if (nextArrivalTime == Integer.MAX_VALUE) {
            return;
        }

        while (currentTime < nextArrivalTime) {

            recordSnapshot(null);

            currentTime++;
        }

        result.addEvent(
                new ScheduleEvent(
                        "IDLE",
                        startTime,
                        currentTime,
                        "IDLE"
                )
        );

        // The CPU was idle, so the next process starts without
        // a context switch from the previously completed process.
        previousProcessId = null;
    }

    /**
     * Records the state of both queues at the current time.
     */
    private void recordSnapshot(String runningProcessId) {

        List<String> tier1Entries = new ArrayList<>();
        List<String> tier2Entries = new ArrayList<>();

        for (RuntimeProcess process : tier1Queue) {

            tier1Entries.add(
                    formatQueueEntry(process, false)
            );
        }

        for (RuntimeProcess process : tier2Queue) {

            tier2Entries.add(
                    formatQueueEntry(process, true)
            );
        }

        result.addSnapshot(
                new QueueSnapshot(
                        currentTime,
                        runningProcessId,
                        tier1Entries,
                        tier2Entries
                )
        );
    }

    /**
     * Formats a process entry for the queue snapshot.
     */
    private String formatQueueEntry(
            RuntimeProcess process,
            boolean inTier2) {

        int priority;

        if (inTier2) {

            priority = process.getEffectivePriority(
                    currentTime,
                    agingInterval
            );

        } else {

            priority = process.originalPriority;
        }

        return process.getId()
                + " (remaining: " + process.remainingTime
                + ", Priority: " + priority + ")";
    }
}
