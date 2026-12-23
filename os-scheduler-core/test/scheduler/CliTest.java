package scheduler;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CliTest {

	@TempDir
	Path dir;

	@Test
	void parsesCsvWithHeaderCommentsAndOptionalPriority() {
		List<Job> jobs = JobFile.parse(List.of("# demo", "id,arrival,burst,priority", "P1, 0, 5, 2", "", "P2,1,3"));
		assertEquals(List.of(new Job("P1", 0, 5, 2), new Job("P2", 1, 3, 0)), jobs);
	}

	@Test
	void reportsTheBadLine() {
		IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
				() -> JobFile.parse(List.of("P1,0,5", "P2,x,3")));
		assertTrue(e.getMessage().startsWith("line 2"), e.getMessage());
		assertThrows(IllegalArgumentException.class, () -> JobFile.parse(List.of("P1,0,-5")));
		assertThrows(IllegalArgumentException.class, () -> JobFile.parse(List.of("# empty")));
	}

	@Test
	void ganttChartLinesUp() {
		ScheduleResult r = Scheduler.run(Algorithm.FCFS, List.of(new Job("P1", 0, 8), new Job("P2", 0, 12)));
		assertEquals("| P1 | P2 |\n0    8   20", Report.gantt(r));
	}

	@Test
	void runsAllAlgorithmsAndWritesCsv() throws Exception {
		Path input = dir.resolve("jobs.csv");
		Files.writeString(input, "P1,0,8,3\nP2,1,4,1\nP3,2,9,4\nP4,3,5,2\n");
		Path csv = dir.resolve("out.csv");
		String out = CompareCli.execute(new String[] { "-i", input.toString(), "-q", "4", "--csv", csv.toString() });
		assertTrue(out.contains("Round Robin (q=4)"));
		assertTrue(out.contains("Lowest average waiting time: Shortest Remaining Time First"), out);
		List<String> rows = Files.readAllLines(csv);
		assertEquals(1 + 6 * 4, rows.size());
		assertTrue(rows.contains("srtf,,0,P1,0,8,3,17,17,9,0"), rows.toString());
	}

	@Test
	void singleAlgorithmHasNoComparisonTable() throws Exception {
		Path input = dir.resolve("jobs.csv");
		Files.writeString(input, "P1,0,3\nP2,0,2\n");
		String out = CompareCli.execute(new String[] { "--input", input.toString(), "--algo", "sjf" });
		assertTrue(out.contains("| P2 | P1 |"), out);
		assertTrue(!out.contains("Lowest average waiting time"));
	}

	@Test
	void rejectsBadOptions() {
		assertThrows(IllegalArgumentException.class, () -> CompareCli.execute(new String[] {}));
		assertThrows(IllegalArgumentException.class, () -> CompareCli.execute(new String[] { "--bogus" }));
		assertThrows(IllegalArgumentException.class,
				() -> CompareCli.execute(new String[] { "-i", "x.csv", "-q", "four" }));
	}
}
