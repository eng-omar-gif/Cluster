# CPU Scheduling Simulator

A Java Swing application developed for **CS241: Operating System – 1** at the Faculty of Computers and Artificial Intelligence, Cairo University.

The simulator demonstrates CPU scheduling algorithms and provides a graphical interface for configuring processes, running simulations, and analyzing scheduling performance.

## Features

- **Preemptive Shortest Job First (SJF)** scheduling.
- **Adaptive Container Scheduler (ACS)** with three tiers:
  - Tier 1: Round Robin scheduling.
  - Tier 2: Non-preemptive priority scheduling.
  - Aging to improve the priority of waiting processes.
- Configurable time quantum, context-switching time, and aging interval for ACS.
- Process execution timeline and Gantt chart visualization.
- Queue snapshots for observing ACS scheduling decisions.
- Per-process and average performance metrics:
  - Waiting Time
  - Turnaround Time
  - Response Time
- Test-case simulation and performance analysis.

## ACS Overview

ACS schedules newly arrived processes in Tier 1 using Round Robin.

If a process uses its full time quantum and is not finished, it is demoted to Tier 2. Tier 2 uses non-preemptive priority scheduling, with aging to reduce the risk of starvation.

Context-switching time is included in the simulation when switching between different processes.

## Performance Metrics

The simulator calculates the following metrics:

| Metric | Definition |
|---|---|
| Waiting Time | Turnaround Time − Burst Time |
| Turnaround Time | Finish Time − Arrival Time |
| Response Time | First CPU Start Time − Arrival Time |

Average values are calculated across all processes in a simulation.

## Technologies

- Java
- Java Swing
- Object-Oriented Programming

## Getting Started

### Requirements

- Java Development Kit (JDK)
- A Java IDE, such as Visual Studio Code, IntelliJ IDEA, or NetBeans

### Run the Application

1. Clone or download this repository.
2. Open the project in your Java IDE.
3. Locate the application's main class.
4. Run the main class to launch the simulator.

> The exact run configuration may depend on the project structure and IDE.

## Project Context

This project was developed as part of the CS241 Operating System – 1 course at Cairo University.

The goal is to understand CPU scheduling behavior, compare scheduling algorithms, and study how scheduling parameters affect process performance.

## License

This project is intended for educational use.
