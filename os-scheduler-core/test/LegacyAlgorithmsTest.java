import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Queue;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Runs the original time-unit simulators (default package) on hand-worked
 * examples and checks the completion times they log.
 */
class LegacyAlgorithmsTest {

	@BeforeEach
	void resetIds() {
		Process.counter = 0;
	}

	/** pIDs 0..3: arrival/burst/priority 0/8/3, 1/4/1, 2/9/4, 3/5/2 (CPU only). */
	static Queue<Process> mixedJobs() {
		int[][] d = { { 0, 8, 3 }, { 1, 4, 1 }, { 2, 9, 4 }, { 3, 5, 2 } };
		Queue<Process> q = new PriorityQueue<>(10, new SortByArraivalTime());
		for (int[] r : d)
			q.add(new Process(r[2], r[0], new Burst[] { new Burst(true, r[1], 0) }, 5));
		return q;
	}

	/** Captures stdout and returns "pid@completion" in the order processes finish. */
	static List<String> completions(Runnable run) {
		PrintStream old = System.out;
		ByteArrayOutputStream buf = new ByteArrayOutputStream();
		System.setOut(new PrintStream(buf));
		try {
			run.run();
		} finally {
			System.setOut(old);
		}
		List<String> done = new ArrayList<>();
		Matcher m = Pattern.compile("At time unit : (\\d+)\\s+\\|\\|\\s+process \\((\\d+)\\)\\s+CPU burst done\\s+End of process : \\2")
				.matcher(buf.toString());
		while (m.find())
			done.add(m.group(2) + "@" + m.group(1));
		return done;
	}

	@Test
	void fcfs() {
		assertEquals(List.of("0@8", "1@12", "2@21", "3@26"), completions(
				() -> new FirstComeFirstServed(mixedJobs(), new LinkedList<>(), new LinkedList<>(), 10, 0).applyFCFS()));
	}

	@Test
	void fcfsContextSwitchAdvancesTheClock() {
		// P0 0-8, switch 8-10, P1 10-14, switch, P2 16-25, switch, P3 27-32
		assertEquals(List.of("0@8", "1@14", "2@25", "3@32"), completions(
				() -> new FirstComeFirstServed(mixedJobs(), new LinkedList<>(), new LinkedList<>(), 10, 2).applyFCFS()));
	}

	@Test
	void sjf() {
		assertEquals(List.of("0@8", "1@12", "3@17", "2@26"),
				completions(() -> new ShortestJobFirst(mixedJobs(),
						new PriorityQueue<Process>(10, new SortByShortestCPUBurst()), new LinkedList<>(), 10)
						.applySJF()));
	}

	@Test
	void srtf() {
		assertEquals(List.of("1@5", "3@10", "0@17", "2@26"),
				completions(() -> new ShortestRemainingTimeFirst(mixedJobs(),
						new PriorityQueue<Process>(10, new SortByShortestCPUBurst()), new LinkedList<>(), 10)
						.applySRJF()));
	}

	@Test
	void preemptivePriority() {
		assertEquals(List.of("1@5", "3@10", "0@17", "2@26"), completions(() -> new Priority(mixedJobs(),
				new PriorityQueue<Process>(10, new SortByPriority()), new LinkedList<>(), 10).applyPriority()));
	}

	@Test
	void roundRobin() {
		assertEquals(List.of("1@8", "0@20", "3@25", "2@26"), completions(() -> new RoundRobin(mixedJobs(),
				new PriorityQueue<Process>(10, new SortByArraivalTime()), new LinkedList<>(), 10).applyRR(4)));
	}

	@Test
	void fcfsWithIoBurst() {
		// P0: CPU 2, IO 3, CPU 2 ; P1: CPU 4 ; both arrive at 0
		// P0 0-2, P1 2-6 (P0 in IO 2-5), P0 6-8
		Queue<Process> q = new PriorityQueue<>(10, new SortByArraivalTime());
		q.add(new Process(1, 0, new Burst[] { new Burst(true, 2, 0), new Burst(false, 3, 0), new Burst(true, 2, 0) }, 5));
		q.add(new Process(2, 0, new Burst[] { new Burst(true, 4, 0) }, 5));
		assertEquals(List.of("1@6", "0@8"), completions(
				() -> new FirstComeFirstServed(q, new LinkedList<>(), new LinkedList<>(), 10, 0).applyFCFS()));
	}

	@Test
	void exponentialAveragingUpdatesTauWithTheFinishedBurst() {
		Process p = new Process(1, 0, new Burst[] { new Burst(true, 6, 0), new Burst(false, 2, 0), new Burst(true, 4, 0) }, 10);
		p.alpha = 0.5;
		assertEquals(10.0, p.getExpAveraging(), 1e-9); // prediction before any history
		for (int i = 0; i < 6; i++)
			p.decrement();
		// tau1 = alpha * t0 + (1 - alpha) * tau0 = 0.5 * 6 + 0.5 * 10
		assertEquals(8.0, p.tau, 1e-9);
		assertEquals(1, p.currentBurst);
	}

	@Test
	void cliInputValidation() {
		assertNull(Main.validateInput(0, 5, 2, 5, 2, 6, 1, 4, 1, 3, 0, 6, 0.5));
		assertEquals("alpha must be between 0 and 1", Main.validateInput(0, 5, 2, 5, 2, 6, 1, 4, 1, 3, 0, 6, 1.5));
		assertEquals("the CPU burst range must satisfy 1 <= min <= max",
				Main.validateInput(0, 5, 2, 5, 7, 6, 1, 4, 1, 3, 0, 6, 0.5));
	}
}
