package application;

import java.awt.Toolkit;
import java.util.ArrayList;

public class Process implements Cloneable {

	int pID;
	static int counter = 0;
	int priority;
	int arrivalTime;
	Burst[] content;
	int currentBurst;
	int timeInTheSystem;
	int timeInTheReadyQueue;
	int timeOfCurrentCPUBurst;
	int temp;
	double tau;
	double alpha;
	int holder;
	int overallTime;
	int spentTime;

	public Process(int priority, int arrivalTime, Burst[] content, int tau) {
		this.priority = priority;
		this.arrivalTime = arrivalTime;
		this.content = content;
		pID = counter++;
		this.tau = tau;

		for (int i = 0; i < content.length; i++) {
			if (content[i].type)
				overallTime += content[i].timeNeeded;
		}
	}

	public double getBurstPercentage() {
		if (currentBurst < content.length && content[currentBurst].type)
			return this.getCurrentBurst().timeWorked
					/ ((this.getCurrentBurst().timeNeeded + this.getCurrentBurst().timeWorked) * 1.0);
		else
			return 1.0;
	}

	public double getBurstPercentage2() {
		if (currentBurst < content.length)
			return this.getCurrentBurst().timeWorked
					/ ((this.getCurrentBurst().timeNeeded + this.getCurrentBurst().timeWorked) * 1.0);
		else
			return 1.0;
	}

	public double getTotalProcessPercentage() {
		return (this.spentTime / (this.overallTime * 1.0));
	}

	public Burst getCurrentBurst() {
		return content[currentBurst];
	}

	public void decrementFCFS() {
		content[currentBurst].applyWork(1);

	}

	public void decrement() {
		// while (currentBurst != content.length && content[currentBurst].type) {
		if (content[currentBurst].timeNeeded != 0 && content[currentBurst].type) {
			content[currentBurst].applyWork(1);
			if (content[currentBurst].timeNeeded == 0) {
				// length of the CPU burst that just finished (t_n)
				int finishedBurst = content[currentBurst].timeWorked;
				currentBurst++;
				if (currentBurst < content.length && !content[currentBurst].type) {
					updateTau(finishedBurst);
				}
			}
		}
		// }

	}

	public boolean isCPU() {
		if (currentBurst != content.length)
			return content[currentBurst].type;
		else
			return false;

	}

	public int getTimeOfCurrentCPUBurst() {
		// System.out.println("Accessed ! " + pID);

		// check it later for changes

		int sum = 0;
		temp = currentBurst;
		// System.out.println("temp calculated");
		while (temp < content.length && content[temp].type) {
			sum += content[temp].timeNeeded;
			temp++;
		}
		// System.out.println(pID);
		// System.out.println("sum = " + sum);
		holder = sum;
		return sum;
	}

	/**
	 * Predicted length of the next CPU burst (tau). The ready queue of the
	 * exponential-averaging scheduler is ordered by this prediction, not by the
	 * real (unknown in practice) burst length.
	 */
	public double getExpAveraging() {
		return tau;
	}

	/**
	 * Exponential averaging: tau(n+1) = alpha * t(n) + (1 - alpha) * tau(n).
	 */
	public void updateTau(int lastBurst) {
		tau = alpha * lastBurst + (1 - alpha) * tau;
	}

	public void incrementBurst() {
		currentBurst = temp;
	}

	public String toString() {
		return arrivalTime + " :: " + arrivalTime;
	}

	public int getTA() {
		return timeInTheSystem;
	}

	public int getW8ing() {
		return timeInTheReadyQueue;
	}

	protected Object clone() throws CloneNotSupportedException {

		Process var = (Process) super.clone();

		var.content = new Burst[content.length];

		for (int i = 0; i < content.length; i++) {
			var.content[i] = (Burst) content[i].clone();
		}

		return var;
	}
}