package scheduler;

/**
 * One bar of the Gantt chart: what the CPU did during [start, end).
 */
public record Slice(Kind kind, String jobId, int start, int end) {

	public enum Kind {
		RUN, IDLE, CONTEXT_SWITCH
	}

	public int length() {
		return end - start;
	}

	public String label() {
		return switch (kind) {
		case RUN -> jobId;
		case IDLE -> "idle";
		case CONTEXT_SWITCH -> "cs";
		};
	}
}
