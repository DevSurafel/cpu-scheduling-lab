package scheduler;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Command line entry point: run one or more algorithms on a job file and print
 * Gantt charts, per-job statistics and a comparison table.
 *
 * <pre>
 * java -cp target/classes scheduler.CompareCli --input examples/jobs.csv --algo all --quantum 4
 * </pre>
 */
public final class CompareCli {

	private static final String USAGE = String.join("\n",
			"Usage: CompareCli --input <jobs.csv> [options]",
			"  --input, -i <file>          CSV with id,arrival,burst[,priority]",
			"  --algo, -a <list>           all (default) or a comma list of:",
			"                              fcfs, sjf, srtf, priority, priority-preemptive (pp), rr",
			"  --quantum, -q <n>           Round Robin time quantum (default 4)",
			"  --context-switch, -c <n>    context switch cost in time units (default 0)",
			"  --csv <file>                also write per-job results to a CSV file",
			"  --summary                   print only the comparison table",
			"  --help, -h                  show this help");

	private CompareCli() {
	}

	public static void main(String[] args) {
		try {
			System.out.print(execute(args));
		} catch (IllegalArgumentException | IOException e) {
			System.err.println("Error: " + e.getMessage());
			System.err.println(USAGE);
			System.exit(2);
		}
	}

	/** Runs the CLI and returns everything it would print (used by the tests). */
	static String execute(String[] args) throws IOException {
		Path input = null;
		Path csvOut = null;
		Set<Algorithm> algorithms = EnumSet.allOf(Algorithm.class);
		int quantum = 4;
		int contextSwitch = 0;
		boolean summaryOnly = false;

		for (int i = 0; i < args.length; i++) {
			String a = args[i];
			switch (a) {
			case "--help", "-h" -> {
				return USAGE + "\n";
			}
			case "--input", "-i" -> input = Path.of(value(args, ++i, a));
			case "--csv" -> csvOut = Path.of(value(args, ++i, a));
			case "--quantum", "-q" -> quantum = intValue(args, ++i, a);
			case "--context-switch", "-c" -> contextSwitch = intValue(args, ++i, a);
			case "--summary" -> summaryOnly = true;
			case "--algo", "-a" -> {
				String v = value(args, ++i, a);
				if (!v.equalsIgnoreCase("all")) {
					algorithms = EnumSet.noneOf(Algorithm.class);
					for (String name : v.split(","))
						algorithms.add(Algorithm.parse(name));
				}
			}
			default -> throw new IllegalArgumentException("unknown option: " + a);
			}
		}
		if (input == null)
			throw new IllegalArgumentException("--input is required");

		List<Job> jobs = JobFile.read(input);
		List<ScheduleResult> results = new ArrayList<>();
		StringBuilder out = new StringBuilder();
		for (Algorithm algorithm : algorithms) {
			ScheduleResult r = Scheduler.run(algorithm, jobs, quantum, contextSwitch);
			results.add(r);
			if (!summaryOnly) {
				out.append("=== ").append(Report.name(r)).append(" ===\n");
				out.append(Report.gantt(r)).append("\n\n");
				out.append(Report.jobTable(r)).append('\n');
			}
		}
		if (results.size() > 1 || summaryOnly)
			out.append(Report.comparisonTable(results));
		if (csvOut != null) {
			Files.writeString(csvOut, Report.csv(results));
			out.append("Wrote ").append(csvOut).append('\n');
		}
		return out.toString();
	}

	private static String value(String[] args, int i, String option) {
		if (i >= args.length)
			throw new IllegalArgumentException(option + " needs a value");
		return args[i];
	}

	private static int intValue(String[] args, int i, String option) {
		try {
			return Integer.parseInt(value(args, i, option));
		} catch (NumberFormatException e) {
			throw new IllegalArgumentException(option + " needs an integer");
		}
	}
}
