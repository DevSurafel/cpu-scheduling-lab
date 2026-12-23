package application;

import com.jfoenix.controls.*;

public class listItems {
	public JFXProgressBar prog;
	public Process proc;
	
	public listItems(Process proc,JFXProgressBar prog) {
		this.prog = prog;
		this.proc = proc;
		Burst b = proc.getCurrentBurst();
		int total = b.timeWorked + b.timeNeeded; // timeNeeded is the remaining time
		prog.setProgress(total == 0 ? 1.0 : b.timeWorked / (double) total);
	}
}
