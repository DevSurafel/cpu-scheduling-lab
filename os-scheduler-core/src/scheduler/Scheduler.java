package scheduler;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Deterministic, CPU-only scheduler used for exact comparisons and unit tests.
 *
 * <p>
 * The simulation advances one time unit at a time. Rules:
 * <ul>
 * <li>Ties (equal burst, remaining time or priority) are broken by arrival time,
 * then by the order of the jobs in the input list.</li>
 * <li>Preemptive policies only preempt when a waiting job is strictly better
 * than the running one.</li>
 * <li>Round Robin: jobs that arrive at time t are queued before a job whose
 * quantum expires at time t.</li>
 * <li>A context switch of {@code contextSwitch} time units is charged whenever
 * the CPU goes directly from one job to a different job. It is not charged for
 * the very first dispatch or after the CPU was idle. During a switch the CPU
 * does no useful work, and the job being loaded is already chosen.</li>
 * </ul>
 */
public final class Scheduler {

	private Scheduler() {
	}

	public static ScheduleResult run(Algorithm algorithm, List<Job> jobs) {
		return run(algorithm, jobs, 1, 0);
	}

	/**
	 * @param quantum       time quantum, only used by {@link Algorithm#RR} (> 0)
	 * @param contextSwitch context switch cost in time units (>= 0)
	 */
	public static ScheduleResult run(Algorithm algorithm, List<Job> jobs, int quantum, int contextSwitch) {
		if (algorithm == null)
			throw new IllegalArgumentException("algorithm must not be null");
		if (jobs == null || jobs.isEmpty())
			throw new IllegalArgumentException("at least one job is required");
		if (quantum <= 0)
			throw new IllegalArgumentException("quantum must be > 0");
		if (contextSwitch < 0)
			throw new IllegalArgumentException("context switch must be >= 0");
		Set<String> ids = new HashSet<>();
		for (Job j : jobs) {
			if (!ids.add(j.id()))
				throw new IllegalArgumentException("duplicate job id: " + j.id());
		}
		return new Run(algorithm, jobs, quantum, contextSwitch).simulate();
	}

	private static final class Run {
		final Algorithm algorithm;
		final List<Job> jobs;
		final int quantum;
		final int contextSwitch;

		final Map<Job, Integer> order = new HashMap<>();
		final Map<Job, Integer> remaining = new HashMap<>();
		final Map<Job, Integer> firstStart = new HashMap<>();
		final Map<Job, Integer> completion = new LinkedHashMap<>();
		final Deque<Job> ready = new ArrayDeque<>();
		final List<Slice> timeline = new ArrayList<>();
		final List<Job> notArrived;

		int time = 0;
		Job running = null;
		int usedQuantum = 0;
		/** job that occupied the CPU in the previous time unit (null if idle) */
		Job lastOnCpu = null;

		Run(Algorithm algorithm, List<Job> jobs, int quantum, int contextSwitch) {
			this.algorithm = algorithm;
			this.jobs = jobs;
			this.quantum = quantum;
			this.contextSwitch = contextSwitch;
			for (int i = 0; i < jobs.size(); i++) {
				order.put(jobs.get(i), i);
				remaining.put(jobs.get(i), jobs.get(i).burst());
			}
			notArrived = new ArrayList<>(jobs);
			notArrived.sort(Comparator.comparingInt(Job::arrival).thenComparing(order::get));
		}

		ScheduleResult simulate() {
			while (completion.size() < jobs.size()) {
				admitArrivals();

				if (running != null && algorithm == Algorithm.RR && usedQuantum >= quantum) {
					if (!ready.isEmpty()) {
						ready.addLast(running);
						running = null;
					}
					usedQuantum = 0;
				}

				if (running != null && algorithm.isPreemptive() && algorithm != Algorithm.RR) {
					Job best = best();
					if (best != null && comparator().compare(best, running) < 0
							&& key(best) < key(running)) {
						ready.remove(best);
						ready.addLast(running);
						running = best;
					}
				}

				if (running == null && !ready.isEmpty()) {
					running = algorithm == Algorithm.FCFS || algorithm == Algorithm.RR ? ready.pollFirst() : best();
					ready.remove(running);
					usedQuantum = 0;
				}

				if (running == null) {
					append(Slice.Kind.IDLE, null, 1);
					time++;
					lastOnCpu = null;
					continue;
				}

				if (lastOnCpu != null && lastOnCpu != running && contextSwitch > 0) {
					for (int i = 0; i < contextSwitch; i++) {
						append(Slice.Kind.CONTEXT_SWITCH, null, 1);
						time++;
						admitArrivals();
					}
				}

				firstStart.putIfAbsent(running, time);
				append(Slice.Kind.RUN, running.id(), 1);
				time++;
				usedQuantum++;
				lastOnCpu = running;
				int left = remaining.merge(running, -1, Integer::sum);
				if (left == 0) {
					completion.put(running, time);
					running = null;
				}
			}

			List<JobStats> stats = new ArrayList<>();
			for (Job j : jobs)
				stats.add(new JobStats(j, firstStart.get(j), completion.get(j)));
			return new ScheduleResult(algorithm, quantum, contextSwitch, timeline, stats);
		}

		void admitArrivals() {
			while (!notArrived.isEmpty() && notArrived.get(0).arrival() <= time)
				ready.addLast(notArrived.remove(0));
		}

		/** Selection key: remaining time for SJF/SRTF, priority for the priority policies. */
		int key(Job j) {
			return switch (algorithm) {
			case SJF, SRTF -> remaining.get(j);
			case PRIORITY, PRIORITY_PREEMPTIVE -> j.priority();
			default -> 0;
			};
		}

		Comparator<Job> comparator() {
			return Comparator.<Job>comparingInt(this::key).thenComparingInt(Job::arrival).thenComparing(order::get);
		}

		Job best() {
			return ready.stream().min(comparator()).orElse(null);
		}

		void append(Slice.Kind kind, String id, int length) {
			if (!timeline.isEmpty()) {
				Slice last = timeline.get(timeline.size() - 1);
				if (last.kind() == kind && (kind != Slice.Kind.RUN || last.jobId().equals(id)) && last.end() == time) {
					timeline.set(timeline.size() - 1, new Slice(kind, id, last.start(), last.end() + length));
					return;
				}
			}
			timeline.add(new Slice(kind, id, time, time + length));
		}
	}
}
