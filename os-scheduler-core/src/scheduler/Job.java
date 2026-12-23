package scheduler;

/**
 * A CPU-only job used by the analytic scheduler engine.
 *
 * @param id       unique name shown in the Gantt chart (for example "P1")
 * @param arrival  time unit at which the job enters the ready queue (>= 0)
 * @param burst    CPU time the job needs (> 0)
 * @param priority priority value, a lower number means a higher priority
 */
public record Job(String id, int arrival, int burst, int priority) {

	public Job {
		if (id == null || id.isBlank())
			throw new IllegalArgumentException("job id must not be empty");
		if (arrival < 0)
			throw new IllegalArgumentException("arrival time of " + id + " must be >= 0");
		if (burst <= 0)
			throw new IllegalArgumentException("burst time of " + id + " must be > 0");
	}

	public Job(String id, int arrival, int burst) {
		this(id, arrival, burst, 0);
	}
}
