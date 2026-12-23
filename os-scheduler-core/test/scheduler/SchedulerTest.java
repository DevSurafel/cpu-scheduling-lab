package scheduler;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

/**
 * Every expected value below was worked out by hand (most are the classic
 * examples from Silberschatz, Operating System Concepts, chapter 5).
 */
class SchedulerTest {

	/** P1 0/8/3, P2 1/4/1, P3 2/9/4, P4 3/5/2 (arrival/burst/priority) */
	static final List<Job> MIXED = List.of(new Job("P1", 0, 8, 3), new Job("P2", 1, 4, 1), new Job("P3", 2, 9, 4),
			new Job("P4", 3, 5, 2));

	static String gantt(ScheduleResult r) {
		return r.timeline().stream().map(s -> s.label() + "@" + s.start() + "-" + s.end())
				.collect(Collectors.joining(" "));
	}

	static void assertCompletion(ScheduleResult r, int... expected) {
		for (int i = 0; i < expected.length; i++)
			assertEquals(expected[i], r.stats().get(i).completion(), "completion of " + r.stats().get(i).job().id());
	}

	@Test
	void fcfsConvoyEffect() {
		List<Job> jobs = List.of(new Job("P1", 0, 24), new Job("P2", 0, 3), new Job("P3", 0, 3));
		ScheduleResult r = Scheduler.run(Algorithm.FCFS, jobs);
		assertEquals("P1@0-24 P2@24-27 P3@27-30", gantt(r));
		assertEquals(17.0, r.averageWaiting(), 1e-9); // (0 + 24 + 27) / 3
		assertEquals(27.0, r.averageTurnaround(), 1e-9); // (24 + 27 + 30) / 3
	}

	@Test
	void fcfsWithArrivals() {
		ScheduleResult r = Scheduler.run(Algorithm.FCFS, MIXED);
		assertCompletion(r, 8, 12, 21, 26);
		assertEquals(8.75, r.averageWaiting(), 1e-9); // (0 + 7 + 10 + 18) / 4
	}

	@Test
	void sjfAllArriveAtZero() {
		List<Job> jobs = List.of(new Job("P1", 0, 6), new Job("P2", 0, 8), new Job("P3", 0, 7), new Job("P4", 0, 3));
		ScheduleResult r = Scheduler.run(Algorithm.SJF, jobs);
		assertEquals("P4@0-3 P1@3-9 P3@9-16 P2@16-24", gantt(r));
		assertEquals(7.0, r.averageWaiting(), 1e-9); // (3 + 16 + 9 + 0) / 4
	}

	@Test
	void sjfIsNonPreemptive() {
		ScheduleResult r = Scheduler.run(Algorithm.SJF, MIXED);
		assertEquals("P1@0-8 P2@8-12 P4@12-17 P3@17-26", gantt(r));
		assertEquals(7.75, r.averageWaiting(), 1e-9);
	}

	@Test
	void srtfTextbookExample() {
		ScheduleResult r = Scheduler.run(Algorithm.SRTF, MIXED);
		assertEquals("P1@0-1 P2@1-5 P4@5-10 P1@10-17 P3@17-26", gantt(r));
		assertCompletion(r, 17, 5, 26, 10);
		assertEquals(6.5, r.averageWaiting(), 1e-9); // (9 + 0 + 15 + 2) / 4
		assertEquals(0, r.statsFor("P1").response());
	}

	@Test
	void srtfDoesNotPreemptOnTie() {
		// at t=2 P2 arrives with burst 3 and P1 has 3 left: P1 keeps the CPU
		List<Job> jobs = List.of(new Job("P1", 0, 5), new Job("P2", 2, 3));
		assertEquals("P1@0-5 P2@5-8", gantt(Scheduler.run(Algorithm.SRTF, jobs)));
	}

	@Test
	void priorityNonPreemptiveTextbookExample() {
		List<Job> jobs = List.of(new Job("P1", 0, 10, 3), new Job("P2", 0, 1, 1), new Job("P3", 0, 2, 4),
				new Job("P4", 0, 1, 5), new Job("P5", 0, 5, 2));
		ScheduleResult r = Scheduler.run(Algorithm.PRIORITY, jobs);
		assertEquals("P2@0-1 P5@1-6 P1@6-16 P3@16-18 P4@18-19", gantt(r));
		assertEquals(8.2, r.averageWaiting(), 1e-9); // (6 + 0 + 16 + 18 + 1) / 5
	}

	@Test
	void priorityPreemptive() {
		ScheduleResult r = Scheduler.run(Algorithm.PRIORITY_PREEMPTIVE, MIXED);
		assertEquals("P1@0-1 P2@1-5 P4@5-10 P1@10-17 P3@17-26", gantt(r));
	}

	@Test
	void priorityNonPreemptiveWithArrivals() {
		ScheduleResult r = Scheduler.run(Algorithm.PRIORITY, MIXED);
		assertEquals("P1@0-8 P2@8-12 P4@12-17 P3@17-26", gantt(r));
	}

	@Test
	void roundRobinTextbookExample() {
		List<Job> jobs = List.of(new Job("P1", 0, 24), new Job("P2", 0, 3), new Job("P3", 0, 3));
		ScheduleResult r = Scheduler.run(Algorithm.RR, jobs, 4, 0);
		assertEquals("P1@0-4 P2@4-7 P3@7-10 P1@10-30", gantt(r));
		assertEquals(17.0 / 3, r.averageWaiting(), 1e-9); // (6 + 4 + 7) / 3
	}

	@Test
	void roundRobinNewArrivalsQueueBeforePreemptedJob() {
		ScheduleResult r = Scheduler.run(Algorithm.RR, MIXED, 4, 0);
		assertEquals("P1@0-4 P2@4-8 P3@8-12 P4@12-16 P1@16-20 P3@20-24 P4@24-25 P3@25-26", gantt(r));
		assertCompletion(r, 20, 8, 26, 25);
	}

	@Test
	void roundRobinWithHugeQuantumEqualsFcfs() {
		assertEquals(gantt(Scheduler.run(Algorithm.FCFS, MIXED)), gantt(Scheduler.run(Algorithm.RR, MIXED, 100, 0)));
	}

	@Test
	void idleCpuIsReported() {
		List<Job> jobs = List.of(new Job("P1", 0, 3), new Job("P2", 5, 2));
		ScheduleResult r = Scheduler.run(Algorithm.FCFS, jobs, 1, 2);
		// no context switch is charged after the CPU was idle
		assertEquals("P1@0-3 idle@3-5 P2@5-7", gantt(r));
		assertEquals(5.0 / 7, r.cpuUtilization(), 1e-9);
		assertEquals(2.0 / 7, r.throughput(), 1e-9);
	}

	@Test
	void contextSwitchFcfs() {
		ScheduleResult r = Scheduler.run(Algorithm.FCFS, MIXED, 1, 2);
		assertEquals("P1@0-8 cs@8-10 P2@10-14 cs@14-16 P3@16-25 cs@25-27 P4@27-32", gantt(r));
		assertEquals(3, r.contextSwitches());
		assertEquals(26.0 / 32, r.cpuUtilization(), 1e-9);
	}

	@Test
	void contextSwitchRoundRobin() {
		List<Job> jobs = List.of(new Job("P1", 0, 5), new Job("P2", 0, 3));
		ScheduleResult r = Scheduler.run(Algorithm.RR, jobs, 2, 1);
		assertEquals("P1@0-2 cs@2-3 P2@3-5 cs@5-6 P1@6-8 cs@8-9 P2@9-10 cs@10-11 P1@11-12", gantt(r));
		assertCompletion(r, 12, 10);
	}

	@Test
	void roundRobinKeepsJobWhenAloneWithoutSwitch() {
		ScheduleResult r = Scheduler.run(Algorithm.RR, List.of(new Job("P1", 0, 7)), 2, 3);
		assertEquals("P1@0-7", gantt(r));
		assertEquals(0, r.contextSwitches());
	}

	@Test
	void rejectsInvalidInput() {
		assertThrows(IllegalArgumentException.class, () -> new Job("P1", -1, 3));
		assertThrows(IllegalArgumentException.class, () -> new Job("P1", 0, 0));
		assertThrows(IllegalArgumentException.class, () -> Scheduler.run(Algorithm.RR, MIXED, 0, 0));
		assertThrows(IllegalArgumentException.class, () -> Scheduler.run(Algorithm.FCFS, MIXED, 1, -1));
		assertThrows(IllegalArgumentException.class, () -> Scheduler.run(Algorithm.FCFS, List.of()));
		assertThrows(IllegalArgumentException.class,
				() -> Scheduler.run(Algorithm.FCFS, List.of(new Job("P1", 0, 1), new Job("P1", 1, 1))));
	}

	@Test
	void parsesAlgorithmNames() {
		assertEquals(Algorithm.PRIORITY_PREEMPTIVE, Algorithm.parse("priority-preemptive"));
		assertEquals(Algorithm.PRIORITY_PREEMPTIVE, Algorithm.parse("pp"));
		assertEquals(Algorithm.RR, Algorithm.parse("round-robin"));
		assertEquals(Algorithm.SRTF, Algorithm.parse(" srtf "));
		assertThrows(IllegalArgumentException.class, () -> Algorithm.parse("lottery"));
	}
}
