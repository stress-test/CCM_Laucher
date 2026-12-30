import java.io.*;

public final class Probe {
  public static void main(String[] args) throws Exception {
    try (PrintWriter f = new PrintWriter(new File(args[0]), "UTF-8")) {
      f.println("OpenJDK invoked: " + System.getProperty("java.version"));
      f.println("Java VM: " + System.getProperty("java.vm.name"));
      f.println("Architecture: " + System.getProperty("os.arch"));
      f.println("Max: " + Runtime.getRuntime().maxMemory());
    }
  }
}
