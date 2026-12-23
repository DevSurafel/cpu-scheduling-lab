package scheduler;

import java.util.Locale;

/**
 * Scheduling policies supported by {@link Scheduler}.
 */
public enum Algorithm {
	FCFS("First-Come, First-Served", false),
	SJF("Shortest Job First (non-preemptive)", false),
	SRTF("Shortest Remaining Time First", true),
	PRIORITY("Priority (non-preemptive)", false),
	PRIORITY_PREEMPTIVE("Priority (preemptive)", true),
	RR("Round Robin", true);

	private final String displayName;
	private final boolean preemptive;

	Algorithm(String displayName, boolean preemptive) {
		this.displayName = displayName;
		this.preemptive = preemptive;
	}

	public String displayName() {
		return displayName;
	}

	public boolean isPreemptive() {
		return preemptive;
	}

	/** Parses names such as "fcfs", "srtf", "priority-preemptive", "pp" or "rr". */
	public static Algorithm parse(String text) {
		String t = text.trim().toUpperCase(Locale.ROOT).replace('-', '_');
		if (t.equals("PP") || t.equals("PRIORITY_P"))
			return PRIORITY_PREEMPTIVE;
		if (t.equals("ROUND_ROBIN"))
			return RR;
		try {
			return valueOf(t);
		} catch (IllegalArgumentException e) {
			throw new IllegalArgumentException("unknown algorithm: " + text
					+ " (expected fcfs, sjf, srtf, priority, priority-preemptive or rr)");
		}
	}
}
