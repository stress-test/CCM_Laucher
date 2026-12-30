package vn.lamine.mobile;

import android.app.ActivityManager;
import android.content.Context;
import android.content.SharedPreferences;
import java.io.File;
import java.util.Arrays;
import net.kdt.pojavlaunch.Architecture;
import net.kdt.pojavlaunch.Tools;
import net.kdt.pojavlaunch.multirt.MultiRTUtils;

/** Thin JNI boundary. All sizing, version, runtime and launch policy lives in Rust. */
final class Core {
  static {
    System.loadLibrary("lamine");
  }

  static native String call(String message);

  static native int[] sky();

  static final String[] VERSIONS = call("list").split("[|]");
  static final String[] MODES = {"Tiết kiệm", "Cân bằng", "Sắc nét"};
  static final String[] DRIVERS = {"Tự động", "Krypton", "MobileGlues"};
  final String id, driver, url, hash, runtime, spec;
  final int total,
      mode,
      override,
      resolution,
      graphics,
      major,
      heap,
      scale,
      chunks,
      fps,
      cap,
      bytes;
  final SharedPreferences prefs;

  Core(Context context) {
    ActivityManager.MemoryInfo info = new ActivityManager.MemoryInfo();
    context.getSystemService(ActivityManager.class).getMemoryInfo(info);
    total = Math.max(1024, (int) (info.totalMem >> 20));
    prefs = context.getSharedPreferences("la", Context.MODE_PRIVATE);
    String last = prefs.getString("selected", total < 3500 ? "1.16.5" : "1.20.1");
    id = Arrays.asList(VERSIONS).contains(last) ? last : "1.16.5";
    mode = prefs.getInt(id + ".mode", total < 3500 ? 0 : 1);
    override = prefs.getInt(id + ".heap", 0);
    resolution = prefs.getInt(id + ".scale", 0);
    graphics = prefs.getInt(id + ".graphics", 0);
    spec =
        "|"
            + id
            + "|"
            + total
            + "|"
            + mode
            + "|"
            + override
            + "|"
            + resolution
            + "|"
            + graphics
            + "|"
            + Architecture.archAsString(Architecture.getDeviceArchitecture());
    String[] fields = call("plan" + spec).split("[|]");
    major = Integer.parseInt(fields[0]);
    heap = Integer.parseInt(fields[1]);
    scale = Integer.parseInt(fields[2]);
    chunks = Integer.parseInt(fields[3]);
    fps = Integer.parseInt(fields[4]);
    driver = fields[5];
    cap = Integer.parseInt(fields[6]);
    url = fields[7];
    hash = fields[8];
    bytes = Integer.parseInt(fields[9]);
    runtime = "La-" + major;
  }

  String driverName() {
    return driver.equals("opengles2") ? "Krypton" : "MobileGlues";
  }

  String options(String current) {
    return call("options" + spec + "\n" + current);
  }

  boolean hasJava() {
    return new File(Tools.MULTIRT_HOME, runtime + "/.la-" + hash).exists()
        && MultiRTUtils.read(runtime).javaVersion == major;
  }

  boolean installed() {
    return installed(id);
  }

  boolean installed(String id) {
    File dir = new File(Tools.DIR_HOME_VERSION, id);
    return new File(dir, id + ".jar").length() > 0
        && new File(dir, id + ".json").length() > 0
        && prefs.getBoolean("done:" + dir, false);
  }

  String step(boolean account, boolean valid, boolean downloaded, boolean local) {
    long space =
        new File(Tools.DIR_GAME_NEW).exists()
            ? new File(Tools.DIR_GAME_NEW).getUsableSpace()
            : new File(Tools.DIR_GAME_HOME).getUsableSpace();
    boolean room = space >= (installed() ? 160L : 1024L) * 1048576;
    return call(
        "next|"
            + ((account ? 1 : 0)
                | (valid ? 2 : 0)
                | (room ? 4 : 0)
                | (hasJava() ? 8 : 0)
                | (downloaded ? 16 : 0)
                | (local ? 32 : 0)
                | (installed() ? 64 : 0)));
  }
}
