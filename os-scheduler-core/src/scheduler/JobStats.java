package scheduler;

/**
 * Per-job results of a simulation run.
 */
public record JobStats(Job job, int firstStart, int completion) {

	/** completion - arrival */
	public int turnaround() {
		return completion - job.arrival();
	}

	/** turnaround - burst: time spent in the ready queue (and in context switches) */
	public int waiting() {
		return turnaround() - job.burst();
	}

	/** first time on the CPU - arrival */
	public int response() {
		return firstStart - job.arrival();
	}
}
