/*
 * Class: ProcessInfo
 * 
 *
 * Purpose:
 * Represents a process that will be executed by the CPU scheduler.
 *
 * Responsibilities:
 * - Store the process ID.
 * - Store the arrival time.
 * - Store the burst time.
 * - Store the process priority.
 * - Track the remaining execution time.
 * - Store scheduling-related information when needed.
 */


package core;

public class Process {
    private final String processId;
    private final int arrivalTime;
    private final int burstTime;
    private int remainingTime;
    private int priority;

    public Process(String processId, int arrivalTime, int burstTime, int priority) {
        this.processId = processId;
        this.arrivalTime = arrivalTime;
        this.burstTime = burstTime;
        this.remainingTime = burstTime; // starts equal to burst
        this.priority = priority;
    }

    public String getProcessId()  { return processId; }
    public int getArrivalTime()   { return arrivalTime; }
    public int getBurstTime()     { return burstTime; }
    public int getRemainingTime() { return remainingTime; }
    public int getPriority()      { return priority; }

    public void setRemainingTime(int time) { this.remainingTime = time; }
    public void setPriority(int priority)  { this.priority = priority; } // for aging
}