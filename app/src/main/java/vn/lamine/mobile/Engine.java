package vn.lamine.mobile;

import android.content.Context;
import android.util.AtomicFile;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.UUID;
import net.kdt.pojavlaunch.*;
import net.kdt.pojavlaunch.multirt.MultiRTUtils;
import net.kdt.pojavlaunch.prefs.LauncherPreferences;
import net.kdt.pojavlaunch.tasks.AsyncAssetManager;
import net.kdt.pojavlaunch.value.launcherprofiles.*;

final class Engine {
  interface Status {
    void report(String text, int percent);
  }

  static void runtime(Context ctx, Core p, Status status) throws Exception {
    if (p.hasJava()) return;
    if (ctx.getFilesDir().getUsableSpace() < 320L * 1048576)
      throw new IOException("Cần trống ít nhất 320 MB để cài Java.");
    File cached = new File(ctx.getCacheDir(), p.runtime + ".tar.xz");
    try {
      if (!cached.exists() || cached.length() != p.bytes) {
        status.report("Đang kết nối máy chủ Java…", -1);
        HttpURLConnection conn = (HttpURLConnection) new URL(p.url).openConnection();
        conn.setRequestProperty("User-Agent", "LaLauncher/0.1 Android");
        conn.setConnectTimeout(18000);
        conn.setReadTimeout(30000);
        try {
          if (conn.getResponseCode() != 200)
            throw new IOException("Máy chủ Java trả về HTTP " + conn.getResponseCode() + ".");
          try (InputStream in = conn.getInputStream();
              OutputStream out = new FileOutputStream(cached)) {
            byte[] buf = new byte[65536];
            int n, sum = 0, last = -1;
            while ((n = in.read(buf)) != -1) {
              sum += n;
              if (sum > p.bytes) throw new IOException("Gói Java đã thay đổi kích thước.");
              out.write(buf, 0, n);
              int progress = (int) (sum * 100L / p.bytes);
              if (last != progress) {
                last = progress;
                status.report("Đang tải Java " + p.major + "  ·  " + progress + "%", progress);
              }
            }
          }
        } finally {
          conn.disconnect();
        }
      }
      status.report("Đang kiểm tra Java " + p.major + "…", -1);
      MessageDigest digest = MessageDigest.getInstance("SHA-256");
      try (InputStream in = new FileInputStream(cached)) {
        int n;
        byte[] buf = new byte[65536];
        while ((n = in.read(buf)) != -1) digest.update(buf, 0, n);
      }
      StringBuilder hash = new StringBuilder();
      for (byte b : digest.digest())
        hash.append(String.format(java.util.Locale.ROOT, "%02x", b & 255));
      if (!p.hash.equals(hash.toString()))
        throw new IOException("Gói Java không khớp SHA-256. Đã hủy cài đặt.");
      status.report("Đang cài Java " + p.major + "…", -1);
      try (InputStream in = new FileInputStream(cached)) {
        MultiRTUtils.installRuntimeNamed(Tools.NATIVE_LIB_DIR, in, p.runtime);
      }
      if (MultiRTUtils.forceReread(p.runtime).javaVersion != p.major)
        throw new IOException("Không đọc được phiên bản Java.");
      MultiRTUtils.postPrepare(p.runtime);
      File marker = new File(Tools.MULTIRT_HOME, p.runtime + "/.la-" + p.hash);
      if (!marker.createNewFile() && !marker.isFile())
        throw new IOException("Không thể lưu trạng thái cài đặt.");
    } finally {
      cached.delete();
    }
  }

  // Use the existing installation only. Never mark a partial install complete from a local session.
  static void checkLocal(Context ctx, Core p) throws IOException {
    if (!Accounts.local(Accounts.current(ctx)) || !p.installed() || !p.hasJava())
      throw new IOException("Thiếu hồ sơ, Java hoặc tệp game đã cài.");
    File dir = new File(Tools.DIR_HOME_VERSION, p.id);
    File metadata = new File(dir, p.id + ".json");
    try (InputStream in = new FileInputStream(metadata)) {
      JMinecraftVersionList.Version v =
          Tools.GLOBAL_GSON.fromJson(Tools.read(in), JMinecraftVersionList.Version.class);
      if (v == null || !p.id.equals(v.id) || v.mainClass == null)
        throw new IOException("Thông tin bản game không hợp lệ. Hãy tải lại bằng Microsoft.");
    } catch (com.google.gson.JsonParseException e) {
      throw new IOException("Tệp thông tin bản game bị lỗi. Hãy tải lại bằng Microsoft.", e);
    }
    try (java.util.zip.ZipFile jar = new java.util.zip.ZipFile(new File(dir, p.id + ".jar"))) {
      if (jar.size() == 0) throw new IOException("Tệp game trống.");
    }
    // The game runs in a different process and reads this preference at startup.
    if (!PojavProfile.getPrefs(ctx).edit().commit())
      throw new IOException("Không lưu được tài khoản đã chọn.");
  }

  static JMinecraftVersionList.Version prepare(Context ctx, Core p) throws Exception {
    LauncherPreferences.loadPreferences(ctx);
    AsyncAssetManager.prepareLa(ctx);
    LauncherProfiles.load();
    String prefix = Accounts.instancePrefix(ctx);
    String key =
        UUID.nameUUIDFromBytes(("la-" + prefix + p.id).getBytes(StandardCharsets.UTF_8)).toString();
    MinecraftProfile m = MinecraftProfile.createTemplate();
    m.name = "Lá " + p.id;
    m.lastVersionId = p.id;
    m.javaDir = Tools.LAUNCHERPROFILES_RTPREFIX + p.runtime;
    m.pojavRendererName = p.driver;
    m.gameDir = Tools.LAUNCHERPROFILES_RTPREFIX + "instances/" + prefix + p.id;
    File dir = Tools.getGameDirPath(m);
    if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("Không tạo được thư mục game.");
    File options = new File(dir, "options.txt");
    String old =
        options.isFile()
            ? new String(Files.readAllBytes(options.toPath()), StandardCharsets.UTF_8)
            : "";
    String updated = p.options(old);
    if (updated == null) throw new IOException("Tệp cài đặt quá lớn.");
    AtomicFile atomic = new AtomicFile(options);
    FileOutputStream out = atomic.startWrite();
    try {
      out.write(updated.getBytes(StandardCharsets.UTF_8));
      atomic.finishWrite(out);
    } catch (Exception e) {
      atomic.failWrite(out);
      throw e;
    }
    LauncherProfiles.mainProfileJson.profiles.put(key, m);
    LauncherProfiles.write();
    if (!LauncherPreferences.DEFAULT_PREF
        .edit()
        .putString(LauncherPreferences.PREF_KEY_CURRENT_PROFILE, key)
        .putInt("allocation", p.heap)
        .putInt("resolutionRatio", p.scale)
        .putString("defaultRuntime", p.runtime)
        .putBoolean("checkLibraries", true)
        .putBoolean("verifyManifest", true)
        .putBoolean("force_vsync", false)
        .putBoolean("sustainedPerformance", false)
        .commit()) throw new IOException("Không lưu được cấu hình.");
    LauncherPreferences.loadPreferences(ctx);
    try (InputStream in = ctx.getAssets().open("versions.json")) {
      JMinecraftVersionList versions =
          Tools.GLOBAL_GSON.fromJson(Tools.read(in), JMinecraftVersionList.class);
      for (JMinecraftVersionList.Version v : versions.versions) if (p.id.equals(v.id)) return v;
    }
    throw new IOException("Phiên bản chưa có thông tin tải.");
  }
}
