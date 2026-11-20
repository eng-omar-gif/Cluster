/*
 * Class: AcsScheduler
 *
 * Purpose:
 * Implements the Adaptive Container Scheduler (ACS) algorithm.
 *
 * Responsibilities:
 * - Tier 1: Execute new processes using Round Robin scheduling.
 * - Tier 1: Demote processes to Tier 2 when they use their full quantum
 *   without completing execution.
 *
 * - Tier 2: Execute processes using Non-Preemptive Priority Scheduling.
 * - Tier 2: Select the process with the highest effective priority.
 *
 * - Tier 3: Apply the Aging mechanism to waiting processes in Tier 2.
 * - Tier 3: Increase the priority of waiting processes over time
 *   to prevent starvation.
 * - Tier 3: Update and track effective priorities at each time step.
 *
 * - Track process movement between scheduling tiers.
 * - Record queue snapshots and scheduling matrices at every time step.
 * - Handle context switching.
 * - Generate and return the simulation result.
 */