# CPU Scheduling Lab

**Watch CPU scheduling algorithms run step by step, then compare them with exact, tested numbers.**

[![CI](https://github.com/DevSurafel/cpu-scheduling-lab/actions/workflows/ci.yml/badge.svg)](https://github.com/DevSurafel/cpu-scheduling-lab/actions/workflows/ci.yml)
![Java](https://img.shields.io/badge/Java-17-orange?logo=openjdk&logoColor=white)
![JavaFX](https://img.shields.io/badge/JavaFX-11-blue)
![JFoenix](https://img.shields.io/badge/UI-JFoenix-4a90e2)
![Maven](https://img.shields.io/badge/build-Maven-C71A36?logo=apachemaven&logoColor=white)
![JUnit 5](https://img.shields.io/badge/tests-JUnit%205-25A162?logo=junit5&logoColor=white)

An educational Operating Systems project with two parts:

- **`os-scheduler-ui`**: a JavaFX desktop app that generates a random job stream (CPU and I/O bursts) and animates the job queue, ready queue and device queue one time unit at a time.
- **`os-scheduler-core`**: the same simulators as a console program, plus a new deterministic comparison engine and CLI that prints Gantt charts and metrics for a job list you provide, backed by JUnit tests built from hand-worked textbook examples.

> This repository is based on [OperatingSystemScheduling](https://github.com/AhmadYahya97/OperatingSystemScheduling) by Ahmad Yahya and Hamed Hijazi. See [Acknowledgements](#acknowledgements) and [What's new in this version](#whats-new-in-this-version).

---

## Table of contents

- [Features](#features)
- [Algorithms](#algorithms)
- [How it works](#how-it-works)
- [Tech stack](#tech-stack)
- [Getting started](#getting-started)
- [Usage](#usage)
- [Project structure](#project-structure)
- [Tests](#tests)
- [What's new in this version](#whats-new-in-this-version)
- [Roadmap](#roadmap)
- [Acknowledgements](#acknowledgements)
- [License](#license)
- [Author](#author)

## Features

**Visual simulator (JavaFX)**
- Job stream generator: number of jobs, degree of multiprogramming, bursts per job, CPU and I/O burst ranges, priority range, arrival range, context switch time, and τ / α for exponential averaging
- Live job, ready and device queues, with **Next step**, **Next change** and **Animate** (speed slider) controls
- Log and Changes windows that record every event
- Running totals for CPU utilization, throughput, turnaround and waiting time, plus per-job values and progress bars

**Comparison engine and CLI (new)**
- Runs FCFS, SJF, SRTF, Priority (non-preemptive and preemptive) and Round Robin on a CSV job list
- Optional context switch cost and configurable time quantum
- ASCII Gantt chart, per-job completion / turnaround / waiting / response times, CPU utilization, throughput and context switch count
- Side-by-side comparison table that names the algorithm with the lowest average waiting time
- CSV export of every result for spreadsheets or plots

## Algorithms

| Algorithm | Preemptive | Visual simulator | Comparison engine |
|---|:---:|:---:|:---:|
| First-Come, First-Served (FCFS) | No | Yes | Yes |
| Shortest Job First (SJF) | No | Yes | Yes |
| Shortest Remaining Time First (SRTF) | Yes | Yes | Yes |
| Priority (lower number = higher priority) | Yes in the simulator, both modes in the engine | Yes | Yes |
| Round Robin (RR) | Yes | Yes | Yes |
| Exponential averaging (predicted SJF) | Yes | Yes | No |

Exponential averaging orders the ready queue by the predicted next CPU burst and updates the prediction after every CPU burst with

```
τ(n+1) = α · t(n) + (1 − α) · τ(n)
```

where `t(n)` is the length of the burst that just finished.

## How it works

```mermaid
flowchart LR
    subgraph UI["os-scheduler-ui (JavaFX)"]
        G[Generate job stream] --> P[Pick algorithm]
        P --> S[Time-unit simulator<br/>job / ready / device queues]
        S --> V[Queues, logs, metrics,<br/>progress bars]
    end
    subgraph Core["os-scheduler-core"]
        M[Main: interactive console] --> L[Original simulators<br/>with I/O bursts]
        C[CSV job file] --> E[scheduler.Scheduler<br/>deterministic engine]
        E --> R[Report: Gantt, tables, CSV]
        CLI[scheduler.CompareCli] --> E
    end
```

**Visual simulator.** Each algorithm class keeps a job queue (sorted by arrival), a ready queue (ordered by the policy) and a device list (unlimited I/O devices). Every time unit it admits arrivals up to the degree of multiprogramming, picks or preempts the running job, advances CPU and I/O bursts, and records statistics.

**Comparison engine.** `scheduler.Scheduler` simulates CPU-only jobs one time unit at a time with documented, deterministic rules:

- ties are broken by arrival time, then by input order
- preemptive policies only preempt for a strictly better job
- in Round Robin, jobs arriving at time `t` join the queue before a job whose quantum expires at `t`
- a context switch is charged when the CPU goes straight from one job to a different job (not on the first dispatch and not after idle time)

## Tech stack

- Java 17 for the core (the UI compiles for Java 11+)
- JavaFX 11 with [JFoenix](https://github.com/sshahine/JFoenix) 9.0.10 material components
- Maven builds, JUnit 5 tests, GitHub Actions CI

## Getting started

Requirements: JDK 17 or newer and Maven 3.8+. No environment variables or secrets are needed.

```bash
git clone https://github.com/DevSurafel/cpu-scheduling-lab.git
cd cpu-scheduling-lab
```

### Run the visual simulator

```bash
cd os-scheduler-ui
mvn compile exec:exec
```

Maven downloads JavaFX and JFoenix for your platform. The run configuration adds `--add-opens java.base/java.lang.reflect=ALL-UNNAMED`, which JFoenix needs on modern JDKs. To run from an IDE, use `application.Launcher` as the main class with the same VM option.

### Build the core and run the tests

```bash
cd os-scheduler-core
mvn verify
```

## Usage

### Compare algorithms on your own jobs

Write a CSV file (`priority` is optional, `#` starts a comment):

```csv
id,arrival,burst,priority
P1,0,8,3
P2,1,4,1
P3,2,9,4
P4,3,5,2
```

Then run:

```bash
cd os-scheduler-core
mvn -q package -DskipTests
java -jar target/os-scheduler-core-1.1.0.jar --input examples/jobs.csv --quantum 4
```

Output for SRTF (taken from a real run on `examples/jobs.csv`):

```
=== Shortest Remaining Time First ===
| P1 | P2 | P4 | P1 | P3 |
0    1    5   10   17   26

Job      Arrival Burst Priority Completion Turnaround Waiting Response
P1             0     8        3         17         17       9        0
P2             1     4        1          5          4       0        0
P3             2     9        4         26         24      15       15
P4             3     5        2         10          7       2        2
Average turnaround 13.00 | waiting 6.50 | response 4.25
CPU utilization 100.0% | throughput 0.154 jobs/unit | makespan 26 | context switches 0
```

And the comparison table with `--summary`:

```
Algorithm                               Avg turn. Avg wait Avg resp.   CPU %  Makespan
First-Come, First-Served                    15.25     8.75      8.75   100.0        26
Shortest Job First (non-preemptive)         14.25     7.75      7.75   100.0        26
Shortest Remaining Time First               13.00     6.50      4.25   100.0        26
Priority (non-preemptive)                   14.25     7.75      7.75   100.0        26
Priority (preemptive)                       13.00     6.50      4.25   100.0        26
Round Robin (q=4)                           18.25    11.75      4.50   100.0        26
Lowest average waiting time: Shortest Remaining Time First
```

| Option | Meaning |
|---|---|
| `--input, -i <file>` | CSV with `id,arrival,burst[,priority]` (required) |
| `--algo, -a <list>` | `all` (default) or a comma list of `fcfs, sjf, srtf, priority, priority-preemptive (pp), rr` |
| `--quantum, -q <n>` | Round Robin time quantum (default 4) |
| `--context-switch, -c <n>` | context switch cost in time units (default 0) |
| `--csv <file>` | also write per-job results as CSV |
| `--summary` | print only the comparison table |

### Interactive console simulator

```bash
cd os-scheduler-core
mvn -q compile
java -cp target/classes Main
```

It asks for the generator parameters (validated), prints the generated jobs, then lets you pick the algorithm to run and logs every burst completion.

## Project structure

```
cpu-scheduling-lab/
├── os-scheduler-ui/                 JavaFX visual simulator
│   ├── pom.xml
│   └── src/application/
│       ├── Launcher.java            entry point for JDK 11+ (new)
│       ├── Main.java                JavaFX application
│       ├── *Controller.java         scene controllers
│       ├── FirstComeFirstServed.java, ShortestJobFirst.java, ShortestRemainingTimeFirst.java,
│       │   Priority.java, RoundRobin.java, ExponentialAveraging.java
│       ├── Process.java, Burst.java, SortBy*.java
│       └── *.fxml, application.css
├── os-scheduler-core/               console version and comparison engine
│   ├── pom.xml
│   ├── examples/jobs.csv
│   ├── src/                         original console simulators (default package)
│   ├── src/scheduler/               Job, Scheduler, ScheduleResult, Report, JobFile, CompareCli (new)
│   └── test/                        JUnit 5 tests (new)
├── screenshots/                     screenshots of the visual simulator
├── docs/project-report.pdf          original project report
└── .github/workflows/ci.yml         build and test on every push
```

## Tests

`mvn verify` in `os-scheduler-core` runs 33 JUnit 5 tests:

- **`SchedulerTest`**: hand-worked examples, including the classic textbook cases (FCFS convoy effect, average wait 17; SJF, 7; SRTF, 6.5; non-preemptive priority, 8.2; RR with q = 4, 17/3), idle CPU time, context switches in FCFS and RR, tie handling and input validation
- **`CliTest`**: CSV parsing and error messages, Gantt chart alignment, comparison output and CSV export
- **`LegacyAlgorithmsTest`**: runs the original time-unit simulators on the same examples and checks the completion times they log, including I/O bursts, the context switch fix and the τ update

## Screenshots

### Initial screen
![Initial screen](screenshots/initialScreen.PNG)

### Generating a job stream
![Generating jobs](screenshots/generatingJobs.PNG)

### Picking an algorithm
![Picking an algorithm](screenshots/pickingAnAlgo.PNG)

### Animation mode
![Animation mode](screenshots/screenshotInAnimatingMode.PNG)

## What's new in this version

Compared with the [original project](https://github.com/AhmadYahya97/OperatingSystemScheduling):

- **New comparison engine** (`os-scheduler-core/src/scheduler`): deterministic FCFS, SJF, SRTF, non-preemptive and preemptive Priority, and Round Robin with context switch cost, Gantt charts, response time and CSV export
- **New CLI** `scheduler.CompareCli` for comparing algorithms on any job file
- **33 unit tests** and a GitHub Actions workflow
- **Maven builds** for both modules, and the UI now runs on current JDKs (JavaFX 11 + JFoenix 9.0.10 with a `Launcher` class) instead of needing Eclipse with local JAR paths
- **Bug fixes**
  - console FCFS: the context switch time did not advance the clock, so it had no effect; it now costs real time and counts as idle CPU
  - exponential averaging (console and UI): the ready queue was ordered using the real remaining burst and the weights of α were swapped; it now orders by the prediction τ and updates it with the textbook formula
  - UI `listItems`: integer division kept the progress value at 0 or 1
- **Console `Main`**: validates input and lets you choose the algorithm (before, it always ran exponential averaging)
- Removed debug output and committed `.class` files, added `.gitignore`

## Roadmap

- Multilevel queue and multilevel feedback queue
- Show the engine's Gantt chart inside the JavaFX app
- I/O bursts in the comparison engine

## Acknowledgements

- The visual simulator, the console simulators, the screenshots and `docs/project-report.pdf` come from **[OperatingSystemScheduling](https://github.com/AhmadYahya97/OperatingSystemScheduling)** by **[Ahmad Yahya](https://github.com/AhmadYahya97)** and **[Hamed Hijazi](https://github.com/hamed3)**, written for the Operating Systems course of Prof. Adnan Yahya at Birzeit University (2019).
- [JFoenix](https://github.com/sshahine/JFoenix) for the material design JavaFX components.
- Silberschatz, Galvin and Gagne, *Operating System Concepts*, for the textbook examples used in the tests.

## License

The original project does not include a license file, so its code is under the default copyright of its authors. No license is granted for that code here. The additions in this version are by Surafel Diriba.

## Author

**Surafel Diriba** (maintainer of this version)
- GitHub: [DevSurafel](https://github.com/DevSurafel)
- Portfolio: [devsurafel.github.io](https://devsurafel.github.io/?utm_source=cpu-scheduling-lab)
