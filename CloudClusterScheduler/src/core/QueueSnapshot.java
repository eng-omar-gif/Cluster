package core;

import java.util.ArrayList;
import java.util.List;

/* State of the queues at one time step
   Queue entries are ready-to-print strings
   ex-> "P2 (remaining: 7, Priority: 3)" 
 */
public class QueueSnapshot {
    private final int time;
    private final String runningProcess;
    private final List<String> tier1Queue;
    private final List<String> tier2Queue;

    public QueueSnapshot(int time, String runningProcess,
                         List<String> tier1Queue, List<String> tier2Queue) {
        this.time = time;
        this.runningProcess = runningProcess;
        this.tier1Queue = new ArrayList<>(tier1Queue); // defensive copy
        this.tier2Queue = new ArrayList<>(tier2Queue);
    }

    public int getTime()                 { return time; }
    public String getRunningProcess()    { return runningProcess; }
    public List<String> getTier1Queue()  { return tier1Queue; }
    public List<String> getTier2Queue()  { return tier2Queue; }
}
