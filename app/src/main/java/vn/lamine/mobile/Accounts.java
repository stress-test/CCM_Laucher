package vn.lamine.mobile;

import android.content.Context;
import android.util.AtomicFile;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import net.kdt.pojavlaunch.PojavProfile;
import net.kdt.pojavlaunch.Tools;
import net.kdt.pojavlaunch.prefs.LauncherPreferences;
import net.kdt.pojavlaunch.value.MinecraftAccount;

/** Local keys live outside the Microsoft username namespace. Never copy session fields. */
final class Accounts {
  private Accounts() {}

  static String key(MinecraftAccount a) {
    return a.isMicrosoft ? a.username : "offline-" + a.profileId;
  }

  static boolean local(MinecraftAccount a) {
    return a != null && !a.isMicrosoft && a.isLocal();
  }

  private static MinecraftAccount read(String key) {
    if (!key.matches("[a-zA-Z0-9_]{1,16}|Demo[.]Player|offline-[a-f0-9-]{36}")) return null;
    MinecraftAccount a = MinecraftAccount.load(key);
    if (a == null || !key.equals(key(a))) return null;
    if (a.isMicrosoft) return a.isLocal() ? null : a;
    if (!local(a) || Core.call("offline-name|" + a.username) == null) return null;
    try {
      if (!UUID.fromString(a.profileId).toString().equals(a.profileId)) return null;
    } catch (IllegalArgumentException e) {
      return null;
    }
    return a;
  }

  static MinecraftAccount current(Context ctx) {
    return read(PojavProfile.getCurrentProfileName(ctx));
  }

  static List<MinecraftAccount> list() {
    List<MinecraftAccount> all = new ArrayList<>();
    String[] files = new File(Tools.DIR_ACCOUNT_NEW).list();
    if (files == null) return all;
    Arrays.sort(files);
    for (String file : files) {
      if (!file.endsWith(".json")) continue;
      MinecraftAccount a = read(file.substring(0, file.length() - 5));
      if (a != null) all.add(a);
    }
    all.sort((a, b) -> a.username.compareToIgnoreCase(b.username));
    return all;
  }

  static void select(Context ctx, MinecraftAccount a) {
    PojavProfile.setCurrentProfile(ctx, a == null ? null : key(a));
    LauncherPreferences.loadPreferences(ctx);
  }

  static MinecraftAccount saveLocal(String name, MinecraftAccount previous) throws IOException {
    if (Core.call("offline-name|" + name) == null)
      throw new IOException("Dùng 3–16 ký tự A–Z, a–z, 0–9 hoặc dấu gạch dưới.");
    if (previous != null && !local(previous)) throw new IOException("Hồ sơ không hợp lệ.");
    for (MinecraftAccount other : list()) {
      if (local(other)
          && other.username.equalsIgnoreCase(name)
          && (previous == null || !key(previous).equals(key(other))))
        throw new IOException("Tên này đã có trong danh sách offline.");
    }
    MinecraftAccount a = new MinecraftAccount();
    a.username = name;
    a.profileId = previous == null ? UUID.randomUUID().toString() : previous.profileId;
    a.xuid = "0";
    File dir = new File(Tools.DIR_ACCOUNT_NEW);
    if (!dir.isDirectory() && !dir.mkdirs())
      throw new IOException("Không tạo được thư mục tài khoản.");
    AtomicFile target = new AtomicFile(new File(dir, key(a) + ".json"));
    FileOutputStream out = target.startWrite();
    try {
      out.write(Tools.GLOBAL_GSON.toJson(a).getBytes(StandardCharsets.UTF_8));
      target.finishWrite(out);
    } catch (IOException e) {
      target.failWrite(out);
      throw new IOException("Không lưu được tài khoản offline.", e);
    }
    if (read(key(a)) == null) throw new IOException("Không đọc được tài khoản đã lưu.");
    return a;
  }

  static boolean remove(Context ctx, MinecraftAccount a) {
    if (a == null || read(key(a)) == null) return false;
    File file = new File(Tools.DIR_ACCOUNT_NEW, key(a) + ".json");
    if (!file.delete()) return false;
    if (key(a).equals(PojavProfile.getCurrentProfileName(ctx))) select(ctx, null);
    return true;
  }

  static String instancePrefix(Context context) {
    MinecraftAccount a = current(context);
    if (local(a)) return "offline/" + a.profileId + "/";
    return a != null && a.isDemo() ? "demo/" : "";
  }
}
