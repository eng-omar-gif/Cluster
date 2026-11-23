package core;

/* One execution interval on the timeline
 eventType: RUN || CS || IDLE 
 */
public class ScheduleEvent {
    private final String processId;
    private final int startTime;
    private final int endTime;
    private final String eventType;

    public ScheduleEvent(String processId, int startTime, int endTime, String eventType) {
        this.processId = processId;
        this.startTime = startTime;
        this.endTime = endTime;
        this.eventType = eventType;
    }

    public String getProcessId() { return processId; }
    public int getStartTime()    { return startTime; }
    public int getEndTime()      { return endTime; }
    public String getEventType() { return eventType; }

    @Override
    public String toString() {
        return eventType + " " + processId + " [" + startTime + " -> " + endTime + "]";
    }
}
