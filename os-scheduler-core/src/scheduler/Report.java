package scheduler;

import java.util.List;
import java.util.Locale;

/**
 * Text and CSV rendering of {@link ScheduleResult}s.
 */
public final class Report {

	private Report() {
	}

	/** Gantt chart such as {@code | P1 | P2 | cs | P3 |} with the time axis below. */
	public static String gantt(ScheduleResult r) {
		StringBuilder bars = new StringBuilder("|");
		StringBuilder axis = new StringBuilder("0");
		for (Slice s : r.timeline()) {
			String label = " " + s.label() + " ";
			String end = String.valueOf(s.end());
			int width = Math.max(label.length(), end.length() + 1);
			bars.append(center(label, width)).append('|');
			axis.append(" ".repeat(width + 1 - end.length())).append(end);
		}
		return bars + "\n" + axis;
	}

	public static String jobTable(ScheduleResult r) {
		StringBuilder sb = new StringBuilder();
		sb.append(String.format(Locale.ROOT, "%-8s %7s %5s %8s %10s %10s %7s %8s%n", "Job", "Arrival", "Burst",
				"Priority", "Completion", "Turnaround", "Waiting", "Response"));
		for (JobStats s : r.stats()) {
			sb.append(String.format(Locale.ROOT, "%-8s %7d %5d %8d %10d %10d %7d %8d%n", s.job().id(),
					s.job().arrival(), s.job().burst(), s.job().priority(), s.completion(), s.turnaround(),
					s.waiting(), s.response()));
		}
		sb.append(String.format(Locale.ROOT, "Average turnaround %.2f | waiting %.2f | response %.2f%n",
				r.averageTurnaround(), r.averageWaiting(), r.averageResponse()));
		sb.append(String.format(Locale.ROOT, "CPU utilization %.1f%% | throughput %.3f jobs/unit | makespan %d | context switches %d%n",
				100 * r.cpuUtilization(), r.throughput(), r.makespan(), r.contextSwitches()));
		return sb.toString();
	}

	public static String comparisonTable(List<ScheduleResult> results) {
		StringBuilder sb = new StringBuilder();
		sb.append(String.format(Locale.ROOT, "%-38s %10s %8s %9s %7s %9s%n", "Algorithm", "Avg turn.", "Avg wait",
				"Avg resp.", "CPU %", "Makespan"));
		for (ScheduleResult r : results) {
			sb.append(String.format(Locale.ROOT, "%-38s %10.2f %8.2f %9.2f %7.1f %9d%n", name(r),
					r.averageTurnaround(), r.averageWaiting(), r.averageResponse(), 100 * r.cpuUtilization(),
					r.makespan()));
		}
		ScheduleResult best = results.stream()
				.min((a, b) -> Double.compare(a.averageWaiting(), b.averageWaiting())).orElse(null);
		if (best != null)
			sb.append("Lowest average waiting time: ").append(name(best)).append('\n');
		return sb.toString();
	}

	/** One CSV row per (algorithm, job), ready for a spreadsheet. */
	public static String csv(List<ScheduleResult> results) {
		StringBuilder sb = new StringBuilder(
				"algorithm,quantum,context_switch,job,arrival,burst,priority,completion,turnaround,waiting,response\n");
		for (ScheduleResult r : results) {
			for (JobStats s : r.stats()) {
				sb.append(r.algorithm().name().toLowerCase(Locale.ROOT)).append(',')
						.append(r.algorithm() == Algorithm.RR ? String.valueOf(r.quantum()) : "").append(',')
						.append(r.contextSwitch()).append(',').append(s.job().id()).append(',')
						.append(s.job().arrival()).append(',').append(s.job().burst()).append(',')
						.append(s.job().priority()).append(',').append(s.completion()).append(',')
						.append(s.turnaround()).append(',').append(s.waiting()).append(',').append(s.response())
						.append('\n');
			}
		}
		return sb.toString();
	}

	static String name(ScheduleResult r) {
		return r.algorithm().displayName() + (r.algorithm() == Algorithm.RR ? " (q=" + r.quantum() + ")" : "");
	}

	private static String center(String text, int width) {
		int pad = width - text.length();
		int left = pad / 2;
		return " ".repeat(left) + text + " ".repeat(pad - left);
	}
}
