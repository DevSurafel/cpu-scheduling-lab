package scheduler;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads jobs from a small CSV file.
 *
 * <pre>
 * # id,arrival,burst,priority   (priority is optional, lines starting with # are comments)
 * P1,0,8,3
 * P2,1,4,1
 * </pre>
 *
 * A first line whose second column is not a number is treated as a header.
 */
public final class JobFile {

	private JobFile() {
	}

	public static List<Job> read(Path path) throws IOException {
		return parse(Files.readAllLines(path));
	}

	public static List<Job> parse(List<String> lines) {
		List<Job> jobs = new ArrayList<>();
		for (int n = 0; n < lines.size(); n++) {
			String line = lines.get(n).trim();
			if (line.isEmpty() || line.startsWith("#"))
				continue;
			String[] cols = line.split("\\s*,\\s*");
			if (jobs.isEmpty() && cols.length > 1 && !cols[1].matches("-?\\d+"))
				continue; // header row
			if (cols.length < 3 || cols.length > 4)
				throw new IllegalArgumentException(
						"line " + (n + 1) + ": expected id,arrival,burst[,priority] but got \"" + line + "\"");
			try {
				int arrival = Integer.parseInt(cols[1]);
				int burst = Integer.parseInt(cols[2]);
				int priority = cols.length == 4 ? Integer.parseInt(cols[3]) : 0;
				jobs.add(new Job(cols[0], arrival, burst, priority));
			} catch (NumberFormatException e) {
				throw new IllegalArgumentException("line " + (n + 1) + ": arrival, burst and priority must be integers");
			} catch (IllegalArgumentException e) {
				throw new IllegalArgumentException("line " + (n + 1) + ": " + e.getMessage());
			}
		}
		if (jobs.isEmpty())
			throw new IllegalArgumentException("the job file contains no jobs");
		return jobs;
	}
}
