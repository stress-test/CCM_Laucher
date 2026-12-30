package vn.lamine.mobile;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import java.io.File;
import java.util.Arrays;
import net.kdt.pojavlaunch.*;
import net.kdt.pojavlaunch.multirt.MultiRTUtils;
import net.kdt.pojavlaunch.utils.JREUtils;
import net.kdt.pojavlaunch.value.MinecraftAccount;
import net.kdt.pojavlaunch.value.launcherprofiles.LauncherProfiles;

/** Debug-only JVM integration test. Never passes any Microsoft credentials to the probe. */
public final class ProbeActivity extends AppCompatActivity {
  public void onCreate(Bundle b) {
    super.onCreate(b);
    Tools.currentDisplayMetrics = getResources().getDisplayMetrics();
    new Thread(
            () -> {
              try {
                Core c = new Core(this);
                if (!c.hasJava())
                  throw new IllegalStateException("Install the selected Java first.");
                if (!Engine.prepare(this, c).id.equals(c.id))
                  throw new IllegalStateException("Manifest");
                File dir = Tools.getGameDirPath(LauncherProfiles.getCurrentProfile());
                MinecraftAccount a = Accounts.current(this);
                boolean offline = Accounts.local(a);
                if (offline
                    && (!Tools.isLocalProfile(this)
                        || !dir.getPath().endsWith("/instances/offline/" + a.profileId + "/" + c.id)
                        || !"0".equals(a.msaRefreshToken)))
                  throw new IllegalStateException("Local profile isolation");
                Tools.copyAssetFile(this, "probe.jar", getCacheDir().toString(), true);
                Tools.LOCAL_RENDERER = c.driver;
                Tools.sLwjglVersion = "3.3.3";
                Tools.lwjglNativesDir =
                    Tools.DIR_DATA
                        + "/lwjgl-3.3.3-natives/"
                        + Architecture.archAsStringAndroid(Architecture.getDeviceArchitecture());
                new File(getCacheDir(), "probe.log").createNewFile();
                Logger.begin(new File(getCacheDir(), "probe.log").toString());
                android.util.Log.i("LaTest", "Starting JVM for " + c.id);
                JREUtils.launchJavaVM(
                    this,
                    MultiRTUtils.read(c.runtime),
                    dir,
                    Arrays.asList(
                        "-cp",
                        new File(getCacheDir(), "probe.jar").toString(),
                        "Probe",
                        new File(getCacheDir(), "test.txt").toString(),
                        offline ? a.username : "-",
                        offline ? a.profileId : "-"),
                    "");
              } catch (Throwable e) {
                android.util.Log.e("LaTest", "Failed", e);
                finish();
              }
            })
        .start();
  }
}
