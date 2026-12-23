package application;

/**
 * Plain entry point for running the JavaFX app from the class path on JDK 11+.
 * (Starting a class that extends Application directly fails with "JavaFX runtime
 * components are missing" when JavaFX is not on the module path.)
 */
public class Launcher {

	public static void main(String[] args) {
		Main.main(args);
	}
}
