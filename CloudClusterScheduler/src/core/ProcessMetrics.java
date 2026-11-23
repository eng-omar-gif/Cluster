package core;

/* Final metrics of one process */
public class ProcessMetrics {
    private final int finishTime;
    private final int waitingTime;
    private final int turnaroundTime;
    private final int responseTime;

    public ProcessMetrics(int finishTime, int waitingTime, int turnaroundTime, int responseTime) {
        this.finishTime = finishTime;
        this.waitingTime = waitingTime;
        this.turnaroundTime = turnaroundTime;
        this.responseTime = responseTime;
    }

    public int getFinishTime()     { return finishTime; }
    public int getWaitingTime()    { return waitingTime; }
    public int getTurnaroundTime() { return turnaroundTime; }
    public int getResponseTime()   { return responseTime; }
}
