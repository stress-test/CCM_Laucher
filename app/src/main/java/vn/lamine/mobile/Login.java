package vn.lamine.mobile;

import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.TextView;
import androidx.fragment.app.FragmentActivity;
import net.kdt.pojavlaunch.PojavProfile;
import net.kdt.pojavlaunch.R;
import net.kdt.pojavlaunch.authenticator.microsoft.MicrosoftBackgroundLogin;
import net.kdt.pojavlaunch.extra.*;
import net.kdt.pojavlaunch.fragments.MicrosoftLoginFragment;

/** Hosts the upstream Microsoft sign-in page only upon explicit request. */
public final class Login extends FragmentActivity {
  private TextView status;
  private boolean busy;
  private final ExtraListener<Uri> listener =
      (key, uri) -> {
        ExtraCore.removeValue(key);
        if (busy) return false;
        String code = uri == null ? null : uri.getQueryParameter("code");
        if (code == null || code.isEmpty()) {
          finish();
          return false;
        }
        busy = true;
        status.setVisibility(android.view.View.VISIBLE);
        status.setText("Đang xác nhận tài khoản…");
        new MicrosoftBackgroundLogin(false, code)
            .performLogin(
                n -> status.setText("Đang xác nhận tài khoản  ·  " + n + "/5"),
                account -> {
                  if (isDestroyed() || isFinishing()) return;
                  PojavProfile.setCurrentProfile(this, account.username);
                  setResult(RESULT_OK);
                  finish();
                },
                error -> {
                  if (isDestroyed() || isFinishing()) return;
                  setResult(RESULT_FIRST_USER);
                  finish();
                });
        return true;
      };

  @Override
  public void onCreate(Bundle b) {
    super.onCreate(b);
    FrameLayout root = new FrameLayout(this), page = new FrameLayout(this);
    page.setId(R.id.container_fragment);
    root.addView(page);
    status = new TextView(this);
    status.setTextSize(17);
    status.setGravity(Gravity.CENTER);
    status.setBackgroundColor(0xff101a1c);
    status.setTextColor(0xffeff9e9);
    status.setVisibility(android.view.View.GONE);
    root.addView(status, new FrameLayout.LayoutParams(-1, -1));
    setContentView(root);
    ExtraCore.addExtraListener(ExtraConstants.MICROSOFT_LOGIN_TODO, listener);
    if (b == null)
      getSupportFragmentManager()
          .beginTransaction()
          .replace(
              R.id.container_fragment, new MicrosoftLoginFragment(), MicrosoftLoginFragment.TAG)
          .commit();
  }

  @Override
  public void onDestroy() {
    ExtraCore.removeExtraListenerFromValue(ExtraConstants.MICROSOFT_LOGIN_TODO, listener);
    super.onDestroy();
  }
}
