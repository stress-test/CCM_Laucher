import java.io.*;

public final class Probe {
  public static void main(String[] args) throws Exception {
    try (PrintWriter f = new PrintWriter(new File(args[0]), "UTF-8")) {
      f.println("OpenJDK invoked: " + System.getProperty("java.version"));
      f.println("Java VM: " + System.getProperty("java.vm.name"));
      f.println("Architecture: " + System.getProperty("os.arch"));
      f.println("Max: " + Runtime.getRuntime().maxMemory());
      if (args.length == 3 && !args[1].equals("-")) {
        if (!args[1].matches("[A-Za-z0-9_]{3,16}")) throw new IllegalArgumentException("Name");
        java.util.UUID.fromString(args[2]);
        f.println("Offline profile and isolated directory: OK");
      }
    }
  }
}
