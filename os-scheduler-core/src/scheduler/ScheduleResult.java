package scheduler;

import java.util.List;

/**
 * Output of one simulation: the Gantt chart, per-job statistics and averages.
 */
public record ScheduleResult(Algorithm algorithm, int quantum, int contextSwitch, List<Slice> timeline,
		List<JobStats> stats) {

	public ScheduleResult {
		timeline = List.copyOf(timeline);
		stats = List.copyOf(stats);
	}

	/** Time at which the last job completes. */
	public int makespan() {
		return timeline.isEmpty() ? 0 : timeline.get(timeline.size() - 1).end();
	}

	public double averageTurnaround() {
		return stats.stream().mapToInt(JobStats::turnaround).average().orElse(0);
	}

	public double averageWaiting() {
		return stats.stream().mapToInt(JobStats::waiting).average().orElse(0);
	}

	public double averageResponse() {
		return stats.stream().mapToInt(JobStats::response).average().orElse(0);
	}

	/** Time units the CPU spent running jobs (excludes idle time and context switches). */
	public int busyTime() {
		return timeline.stream().filter(s -> s.kind() == Slice.Kind.RUN).mapToInt(Slice::length).sum();
	}

	/** busy time / makespan, between 0 and 1. */
	public double cpuUtilization() {
		int span = makespan();
		return span == 0 ? 0 : busyTime() / (double) span;
	}

	/** Completed jobs per time unit. */
	public double throughput() {
		int span = makespan();
		return span == 0 ? 0 : stats.size() / (double) span;
	}

	/** Number of context switches performed. */
	public long contextSwitches() {
		return timeline.stream().filter(s -> s.kind() == Slice.Kind.CONTEXT_SWITCH).count();
	}

	public JobStats statsFor(String jobId) {
		return stats.stream().filter(s -> s.job().id().equals(jobId)).findFirst()
				.orElseThrow(() -> new IllegalArgumentException("no job " + jobId));
	}
}
