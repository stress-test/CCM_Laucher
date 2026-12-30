package vn.lamine.mobile;

import android.app.*;
import android.content.*;
import android.content.res.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.Bundle;
import android.view.*;
import android.webkit.CookieManager;
import android.widget.*;
import com.kdt.mcgui.ProgressLayout;
import java.io.File;
import java.util.Locale;
import java.util.concurrent.*;
import net.kdt.pojavlaunch.*;
import net.kdt.pojavlaunch.R;
import net.kdt.pojavlaunch.authenticator.microsoft.MicrosoftBackgroundLogin;
import net.kdt.pojavlaunch.lifecycle.ContextExecutor;
import net.kdt.pojavlaunch.prefs.LauncherPreferences;
import net.kdt.pojavlaunch.progresskeeper.*;
import net.kdt.pojavlaunch.tasks.*;
import net.kdt.pojavlaunch.value.MinecraftAccount;

public final class Home extends Activity implements ProgressListener {
  static final int BG = 0xff0d1416,
      CARD = 0xff182225,
      EDGE = 0xff293537,
      SOFT = 0xff9eb2b2,
      WHITE = 0xfff2f7f2,
      LIME = 0xffb9f781,
      INK = 0xff172719;
  private Core p;
  private MinecraftAccount account;
  private Bitmap art;
  private final ExecutorService worker = Executors.newSingleThreadExecutor();
  private boolean busy, visible, pendingPlay;
  private String status = "";
  private int percent = -1;
  private TextView msg;
  private ProgressBar progress;
  private Dialog sheet;
  private float density;

  private int dp(int n) {
    return Math.round(n * density);
  }

  private LinearLayout col(boolean vertical) {
    LinearLayout l = new LinearLayout(this);
    l.setOrientation(vertical ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
    if (!vertical) l.setGravity(Gravity.CENTER_VERTICAL);
    return l;
  }

  private LinearLayout.LayoutParams box(int w, int h, int top) {
    LinearLayout.LayoutParams lp =
        new LinearLayout.LayoutParams(w < 0 ? w : dp(w), h < 0 ? h : dp(h));
    lp.topMargin = dp(top);
    return lp;
  }

  private LinearLayout.LayoutParams weight(int h, int left) {
    LinearLayout.LayoutParams lp = box(0, h, 0);
    lp.weight = 1;
    lp.leftMargin = dp(left);
    return lp;
  }

  private GradientDrawable fill(int color, int radius, int stroke) {
    GradientDrawable g = new GradientDrawable();
    g.setColor(color);
    g.setCornerRadius(dp(radius));
    if (stroke != 0) g.setStroke(dp(1), stroke);
    return g;
  }

  private void action(View v, int color, int r, int stroke, Runnable run) {
    v.setBackground(
        new RippleDrawable(
            ColorStateList.valueOf(0x32ffffff), fill(color, r, stroke), fill(WHITE, r, 0)));
    v.setOnClickListener(
        x -> {
          if (!busy) run.run();
        });
    v.setFocusable(!busy);
    v.setClickable(!busy);
  }

  private TextView text(String s, int size, int color, boolean strong) {
    TextView t = new TextView(this);
    t.setText(s);
    t.setTextSize(size);
    t.setTextColor(color);
    t.setTypeface(Typeface.create(strong ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
    t.setIncludeFontPadding(false);
    t.setGravity(Gravity.CENTER_VERTICAL);
    return t;
  }

  private TextView center(String s, int size, int color, boolean strong) {
    TextView v = text(s, size, color, strong);
    v.setGravity(Gravity.CENTER);
    return v;
  }

  private TextView label(String s) {
    TextView t = text(s, 11, SOFT, true);
    t.setLetterSpacing(.12f);
    return t;
  }

  private View glyph(int kind, int color) {
    return new View(this) {
      @Override
      protected void onDraw(Canvas c) {
        float f = Math.min(getWidth(), getHeight()) / 24f;
        c.translate((getWidth() - 24 * f) / 2, (getHeight() - 24 * f) / 2);
        c.scale(f, f);
        Paint pen = new Paint(Paint.ANTI_ALIAS_FLAG);
        pen.setColor(color);
        pen.setStrokeWidth(1.85f);
        pen.setStyle(Paint.Style.STROKE);
        pen.setStrokeCap(Paint.Cap.ROUND);
        pen.setStrokeJoin(Paint.Join.ROUND);
        Path path = new Path();
        if (kind == 0) {
          for (int i = 0; i < 2; i++) {
            int y = 7 + 10 * i, x = 15 - 7 * i;
            c.drawLine(3, y, x - 3, y, pen);
            c.drawLine(x + 3, y, 21, y, pen);
            c.drawCircle(x, y, 2.6f, pen);
          }
        } else if (kind == 1) {
          path.moveTo(3, 7);
          path.lineTo(12, 2.5f);
          path.lineTo(21, 7);
          path.lineTo(21, 17);
          path.lineTo(12, 21.5f);
          path.lineTo(3, 17);
          path.close();
          path.moveTo(3, 7);
          path.lineTo(12, 11.7f);
          path.lineTo(21, 7);
          path.moveTo(12, 11.7f);
          path.lineTo(12, 21);
          c.drawPath(path, pen);
        } else if (kind == 2) {
          pen.setStyle(Paint.Style.FILL);
          for (int i = 0; i < 4; i++) {
            int x = 3 + i % 2 * 10, y = 3 + i / 2 * 10;
            c.drawRect(x, y, x + 8, y + 8, pen);
          }
        } else if (kind == 3) {
          path.moveTo(9, 6);
          path.lineTo(15, 12);
          path.lineTo(9, 18);
          c.drawPath(path, pen);
        } else if (kind == 5) {
          c.drawCircle(12, 7, 4, pen);
          path.moveTo(3, 21);
          path.cubicTo(3, 11, 21, 11, 21, 21);
          c.drawPath(path, pen);
        } else {
          pen.setStyle(Paint.Style.FILL);
          path.moveTo(6, 3);
          path.lineTo(21, 12);
          path.lineTo(6, 21);
          path.close();
          c.drawPath(path, pen);
        }
      }
    };
  }

  @Override
  protected void onCreate(Bundle b) {
    super.onCreate(b);
    if (!Tools.checkStorageInteractive(this)) return;
    getWindow().setStatusBarColor(BG);
    getWindow().setNavigationBarColor(BG);
    art = Bitmap.createBitmap(Core.sky(), 320, 160, Bitmap.Config.ARGB_8888);
    ProgressKeeper.addListener(ProgressLayout.DOWNLOAD_MINECRAFT, this);
    render();
  }

  @Override
  public void onConfigurationChanged(Configuration c) {
    super.onConfigurationChanged(c);
    if (sheet != null) sheet.dismiss();
    if (art != null) render();
  }

  @Override
  protected void onResume() {
    super.onResume();
    visible = true;
    ContextExecutor.setActivity(this);
    if (pendingPlay) {
      pendingPlay = false;
      launch();
    }
  }

  @Override
  protected void onPause() {
    visible = false;
    ContextExecutor.clearActivity();
    super.onPause();
  }

  @Override
  protected void onDestroy() {
    if (sheet != null) sheet.dismiss();
    ProgressKeeper.removeListener(ProgressLayout.DOWNLOAD_MINECRAFT, this);
    worker.shutdown();
    super.onDestroy();
  }

  @Override
  public void onBackPressed() {
    if (busy) {
      moveTaskToBack(true);
      return;
    }
    super.onBackPressed();
  }

  private void render() {
    density = getResources().getDisplayMetrics().density;
    p = new Core(this);
    account = Accounts.current(this);
    Configuration cf = getResources().getConfiguration();
    boolean wide = cf.screenWidthDp >= 620 && cf.screenWidthDp > cf.screenHeightDp;
    int width = Math.min(wide ? 920 : 490, cf.screenWidthDp);
    int side = width < 360 ? 15 : 20;
    ScrollView scroll = new ScrollView(this);
    scroll.setBackgroundColor(BG);
    scroll.setVerticalScrollBarEnabled(false);
    FrameLayout frame = new FrameLayout(this);
    scroll.addView(frame);
    LinearLayout root = col(!wide), front = col(true), body = col(true);
    frame.addView(root, new FrameLayout.LayoutParams(dp(width), -2, Gravity.CENTER_HORIZONTAL));
    root.setPadding(dp(side), dp(10), dp(side), dp(18));
    root.addView(front, wide ? weight(-2, 0) : box(-1, -2, 0));
    root.addView(body, wide ? weight(-2, 22) : box(-1, -2, 0));
    LinearLayout header = col(false);
    front.addView(header, box(-1, 48, 0));
    ImageView icon = new ImageView(this);
    icon.setImageResource(R.drawable.la_icon);
    icon.setBackground(fill(0xff102821, 12, 0));
    icon.setClipToOutline(true);
    header.addView(icon, box(36, 36, 0));
    TextView title = text("Lá Launcher", 21, WHITE, true);
    title.setTypeface(Typeface.DEFAULT_BOLD);
    title.setLetterSpacing(-.025f);
    header.addView(title, weight(-1, 10));
    FrameLayout setting = new FrameLayout(this);
    action(setting, CARD, 22, EDGE, this::settings);
    setting.setContentDescription("Cài đặt");
    setting.addView(glyph(0, WHITE), new FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER));
    header.addView(setting, box(44, 44, 0));
    FrameLayout panorama = new FrameLayout(this);
    panorama.setBackground(fill(CARD, 20, 0));
    panorama.setClipToOutline(true);
    ImageView sky = new ImageView(this);
    sky.setScaleType(ImageView.ScaleType.CENTER_CROP);
    sky.setImageBitmap(art);
    sky.getDrawable().setFilterBitmap(false);
    panorama.addView(sky, new FrameLayout.LayoutParams(-1, -1));
    View shade = new View(this);
    shade.setBackground(
        new GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM, new int[] {0, 0, 0x38091a17, 0xe6091616}));
    panorama.addView(shade);
    LinearLayout caption = col(true);
    caption.setPadding(dp(19), 0, 0, dp(18));
    TextView brand = text("Minecraft", 31, WHITE, true);
    brand.setTypeface(Typeface.DEFAULT_BOLD);
    brand.setLetterSpacing(-.045f);
    brand.setShadowLayer(dp(4), 0, dp(1), 0x88000000);
    caption.addView(brand);
    TextView sub = label("JAVA EDITION");
    sub.setTextColor(LIME);
    sub.setLetterSpacing(.21f);
    caption.addView(sub, box(-2, -2, 4));
    panorama.addView(caption, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
    int h = wide ? (width - side * 2 - 22) / 4 : (width - side * 2) / 2;
    front.addView(panorama, box(-1, h, 14));
    body.addView(label("PHIÊN BẢN"), box(-1, -2, wide ? 8 : 21));
    body.addView(
        row(
            1,
            "Vanilla  " + p.id,
            "Java " + p.major + "   ·   " + (p.installed() ? "Đã cài game" : "Chưa cài game"),
            this::versions),
        box(-1, -2, 9));
    LinearLayout modeLabel = col(false);
    modeLabel.addView(label("HIỆU NĂNG"), weight(-2, 0));
    TextView edit = text("Tùy chỉnh", 13, LIME, true);
    edit.setPadding(dp(9), dp(8), 0, dp(8));
    action(edit, 0, 8, 0, this::settings);
    modeLabel.addView(edit);
    body.addView(modeLabel, box(-1, -2, 9));
    LinearLayout modes = col(false);
    modes.setPadding(dp(4), dp(4), dp(4), dp(4));
    modes.setBackground(fill(CARD, 15, EDGE));
    for (int i = 0; i < 3; i++) {
      final int idx = i;
      boolean on = p.mode == i;
      TextView t = center(Core.MODES[i], 13, on ? LIME : SOFT, true);
      t.setSelected(on);
      action(
          t,
          on ? 0xff2d4734 : 0,
          11,
          on ? 0xff456143 : 0,
          () -> {
            p.prefs
                .edit()
                .putInt(p.id + ".mode", idx)
                .remove(p.id + ".scale")
                .remove(p.id + ".heap")
                .apply();
            render();
          });
      modes.addView(t, weight(39, 0));
    }
    body.addView(modes, box(-1, -2, 1));
    TextView stats =
        center(
            p.heap
                + " MB RAM    ·    "
                + p.scale
                + "%    ·    "
                + p.chunks
                + " chunks    ·    "
                + p.fps
                + " FPS",
            12,
            SOFT,
            false);
    stats.setContentDescription("Cấu hình mục tiêu. " + stats.getText());
    body.addView(stats, box(-1, -2, 10));
    boolean local = Accounts.local(account);
    String user = account == null ? "Chọn tài khoản" : account.username;
    body.addView(
        row(
            account == null || local ? 5 : 2,
            user,
            account == null
                ? "Microsoft hoặc Offline"
                : local
                    ? "Offline   ·   Trên máy này"
                    : account.isDemo()
                        ? "Microsoft   ·   Chơi thử"
                        : "Microsoft   ·   Đã đăng nhập",
            this::accountMenu),
        box(-1, -2, 19));
    if (busy) {
      msg = center(status, 14, LIME, true);
      body.addView(msg, box(-1, -2, 17));
      progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
      progress.setMax(100);
      progress.setProgressTintList(ColorStateList.valueOf(LIME));
      progress.setIndeterminateTintList(ColorStateList.valueOf(LIME));
      body.addView(progress, box(-1, 12, 7));
      report(status, percent);
    } else {
      LinearLayout play = col(false);
      play.setGravity(Gravity.CENTER);
      play.addView(glyph(4, INK), box(22, 22, 0));
      TextView btn =
          center(
              account == null
                  ? "Chọn tài khoản để chơi"
                  : local ? "Chơi offline" : p.installed() ? "Chơi ngay" : "Tải và chơi",
              17,
              INK,
              true);
      btn.setPadding(dp(10), 0, 0, 0);
      play.addView(btn);
      action(
          play,
          LIME,
          17,
          0,
          () -> {
            if (account == null) accountMenu();
            else if (local) advance(false);
            else confirm();
          });
      body.addView(play, box(-1, 57, 15));
      TextView info =
          center(
              p.hasJava()
                  ? "Java " + p.major + " đã cài   ·   " + p.driverName()
                  : "Tải trước Java " + p.major + "  ·  " + Math.round(p.bytes / 1048576f) + " MB",
              13,
              SOFT,
              false);
      if (!p.hasJava()) action(info, 0, 11, 0, () -> getRuntime(false));
      body.addView(info, box(-1, 44, 2));
    }
    setContentView(scroll);
  }

  private LinearLayout row(int type, String top, String bottom, Runnable run) {
    LinearLayout row = col(false);
    row.setPadding(dp(14), dp(13), dp(14), dp(13));
    action(row, CARD, 16, EDGE, run);
    FrameLayout tile = new FrameLayout(this);
    tile.setBackground(fill(type == 1 ? 0xff2c4334 : 0xff273639, 12, 0));
    tile.addView(
        glyph(type, type == 1 ? LIME : 0xffc1d5d4),
        new FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER));
    row.addView(tile, box(40, 40, 0));
    LinearLayout main = col(true);
    main.addView(text(top, 16, WHITE, true));
    main.addView(text(bottom, 12, SOFT, false), box(-1, -2, 4));
    row.addView(main, weight(-2, 13));
    row.addView(glyph(3, SOFT), box(19, 19, 0));
    return row;
  }

  private LinearLayout panel(String title) {
    if (sheet != null) sheet.dismiss();
    sheet = new Dialog(this, android.R.style.Theme_Material_Dialog_NoActionBar);
    LinearLayout pane = col(true);
    pane.setPadding(dp(20), dp(10), dp(20), dp(24));
    pane.setBackground(fill(0xff141e20, 23, EDGE));
    LinearLayout bar = col(false);
    bar.addView(text(title, 21, WHITE, true), weight(-2, 0));
    TextView close = center("×", 26, SOFT, false);
    close.setContentDescription("Đóng");
    action(close, 0, 22, 0, () -> sheet.dismiss());
    bar.addView(close, box(42, 42, 0));
    pane.addView(bar);
    ScrollView sc = new ScrollView(this);
    sc.addView(pane);
    sheet.setContentView(sc);
    Window w = sheet.getWindow();
    w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
    w.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
    sheet.show();
    w.setLayout(Math.min(dp(490), getResources().getDisplayMetrics().widthPixels), -2);
    return pane;
  }

  private void option(LinearLayout pane, String title, boolean selected, Runnable run) {
    TextView v = text(title, 15, selected ? LIME : WHITE, true);
    v.setPadding(dp(13), dp(13), dp(8), dp(13));
    v.setMinHeight(dp(49));
    action(v, selected ? 0xff253e2f : CARD, 12, selected ? 0xff416340 : EDGE, run);
    pane.addView(v, box(-1, -2, 7));
  }

  private void versions() {
    LinearLayout pane = panel("Phiên bản Vanilla");
    pane.addView(
        text("Mỗi phiên bản lưu thế giới và cấu hình riêng.", 14, SOFT, false), box(-1, -2, 4));
    for (int n = Core.VERSIONS.length - 1; n >= 0; n--) {
      final String id = Core.VERSIONS[n];
      boolean current = p.id.equals(id);
      boolean installed = p.installed(id);
      String desc =
          (current ? "    ✓" : "")
              + (installed ? "    ·    Đã cài" : current ? "    Đang chọn" : "");
      option(
          pane,
          id + desc,
          current,
          () -> {
            p.prefs.edit().putString("selected", id).apply();
            sheet.dismiss();
            render();
          });
    }
  }

  private SeekBar slider(
      LinearLayout pane, String name, int initial, int min, int max, int delta, String unit) {
    TextView t = text(name + "    " + (initial == 0 ? "Tự động" : initial + unit), 15, WHITE, true);
    pane.addView(t, box(-1, -2, 17));
    SeekBar bar = new SeekBar(this);
    bar.setMax(1 + (max - min) / delta);
    bar.setProgress(initial == 0 ? 0 : 1 + (initial - min) / delta);
    bar.setThumbTintList(ColorStateList.valueOf(LIME));
    bar.setProgressTintList(ColorStateList.valueOf(LIME));
    bar.setOnSeekBarChangeListener(
        new SeekBar.OnSeekBarChangeListener() {
          public void onStartTrackingTouch(SeekBar b) {}

          public void onStopTrackingTouch(SeekBar b) {}

          public void onProgressChanged(SeekBar b, int value, boolean user) {
            t.setText(
                name + "    " + (value == 0 ? "Tự động" : (min + (value - 1) * delta) + unit));
          }
        });
    pane.addView(bar, box(-1, 42, 3));
    return bar;
  }

  private void settings() {
    LinearLayout pane = panel("Cài đặt   ·   " + p.id);
    pane.addView(
        text(
            "Máy có " + p.total + " MB RAM. Kéo hết sang trái để launcher tự chọn theo chế độ.",
            14,
            SOFT,
            false),
        box(-1, -2, 7));
    SeekBar heap = slider(pane, "RAM cho Java", p.override, 512, p.cap, 128, " MB");
    SeekBar scale = slider(pane, "Độ phân giải", p.resolution, 40, 100, 5, "%");
    pane.addView(label("TRÌNH KẾT XUẤT"), box(-1, -2, 11));
    int[] driver = {p.graphics};
    TextView choice = text(Core.DRIVERS[driver[0]] + "    ›", 16, LIME, true);
    action(
        choice,
        CARD,
        12,
        EDGE,
        () ->
            new AlertDialog.Builder(this)
                .setTitle("Trình kết xuất")
                .setSingleChoiceItems(
                    Core.DRIVERS,
                    driver[0],
                    (d, i) -> {
                      driver[0] = i;
                      choice.setText(Core.DRIVERS[i] + "    ›");
                      d.dismiss();
                    })
                .show());
    choice.setPadding(dp(14), 0, dp(14), 0);
    pane.addView(choice, box(-1, 48, 8));
    pane.addView(
        text(
            "Chế độ đặt giới hạn FPS và tầm nhìn mỗi lần mở game. Đổi chế độ sẽ đặt lại RAM và độ"
                + " phân giải.",
            13,
            SOFT,
            false),
        box(-1, -2, 14));
    TextView save = center("Lưu cấu hình", 16, INK, true);
    action(
        save,
        LIME,
        14,
        0,
        () -> {
          int h = heap.getProgress(), s = scale.getProgress();
          p.prefs
              .edit()
              .putInt(p.id + ".heap", h == 0 ? 0 : 512 + (h - 1) * 128)
              .putInt(p.id + ".scale", s == 0 ? 0 : 40 + (s - 1) * 5)
              .putInt(p.id + ".graphics", driver[0])
              .apply();
          sheet.dismiss();
          render();
        });
    pane.addView(save, box(-1, 52, 18));
    option(pane, "Thông tin và giấy phép", false, this::about);
  }

  private void about() {
    LinearLayout pane = panel("Lá Launcher  0.1.1");
    pane.addView(
        text(
            "Launcher độc lập cho Minecraft Java Edition. Không liên kết với Mojang hay"
                + " Microsoft.\n\n"
                + "Lõi Rust kết hợp Amethyst Android 1.1.7 và PojavLauncher theo LGPL v3. Java được"
                + " tải từ AngelAuraMC. Tài nguyên trò chơi được tải từ máy chủ của Mojang.\n\n"
                + "Dữ liệu thế giới lưu trong Android/data/"
                + getPackageName()
                + "/files/instances. Hãy sao lưu trước khi gỡ ứng dụng.",
            15,
            WHITE,
            false),
        box(-1, -2, 13));
    option(
        pane,
        "Giấy phép và tác giả",
        false,
        () -> {
          LinearLayout q = panel("Giấy phép");
          for (String file : new String[] {"NOTICE.md", "LICENSE", "COPYING"})
            try {
              q.addView(
                  text(Tools.read(getAssets().open("licenses/" + file)), 13, SOFT, false),
                  box(-1, -2, 12));
            } catch (Exception ignored) {
            }
        });
  }

  private void accountMenu() {
    LinearLayout pane = panel("Tài khoản");
    java.util.List<MinecraftAccount> all = Accounts.list();
    pane.addView(label("OFFLINE"), box(-1, -2, 10));
    option(pane, "＋  Thêm tài khoản offline", false, () -> offlineEditor(null));
    for (MinecraftAccount a : all) if (Accounts.local(a)) accountOption(pane, a);
    if (Accounts.local(account)) {
      LinearLayout edit = col(false);
      TextView rename = center("Đổi tên", 14, LIME, true);
      TextView remove = center("Xóa hồ sơ", 14, 0xffffb5ad, true);
      action(rename, 0, 12, 0, () -> offlineEditor(account));
      action(remove, 0, 12, 0, () -> forget(account));
      edit.addView(rename, weight(46, 0));
      edit.addView(remove, weight(46, 4));
      pane.addView(edit, box(-1, -2, 1));
    }
    pane.addView(
        text(
            "Chơi các bản đã cài trên máy. Mỗi tài khoản offline có thế giới riêng.",
            13,
            SOFT,
            false),
        box(-1, -2, 9));
    pane.addView(label("MICROSOFT"), box(-1, -2, 21));
    for (MinecraftAccount a : all) if (a.isMicrosoft) accountOption(pane, a);
    option(
        pane,
        "Đăng nhập Microsoft",
        false,
        () -> {
          sheet.dismiss();
          login();
        });
    if (account != null && account.isMicrosoft)
      option(pane, "Đăng xuất " + account.username, false, () -> forget(account));
  }

  private void accountOption(LinearLayout pane, MinecraftAccount a) {
    boolean selected = account != null && Accounts.key(a).equals(Accounts.key(account));
    option(pane, a.username + (selected ? "    ✓" : ""), selected, () -> choose(a));
  }

  private void choose(MinecraftAccount a) {
    Accounts.select(this, a);
    sheet.dismiss();
    render();
  }

  private void offlineEditor(MinecraftAccount previous) {
    LinearLayout pane = panel(previous == null ? "Tài khoản offline" : "Đổi tên offline");
    pane.addView(label("TÊN NGƯỜI CHƠI"), box(-1, -2, 12));
    EditText name = new EditText(this);
    name.setSingleLine(true);
    name.setHint("Ví dụ  CCM_01");
    name.setContentDescription("Tên người chơi");
    name.setHintTextColor(SOFT);
    name.setTextColor(WHITE);
    name.setTextSize(18);
    name.setInputType(
        android.text.InputType.TYPE_CLASS_TEXT
            | android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
    name.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
    name.setBackground(fill(CARD, 14, EDGE));
    name.setPadding(dp(15), 0, dp(15), 0);
    if (previous != null) {
      name.setText(previous.username);
      name.selectAll();
    }
    pane.addView(name, box(-1, 53, 9));
    TextView hint = text("3–16 ký tự gồm chữ cái A–Z, chữ số hoặc dấu gạch dưới.", 13, SOFT, false);
    pane.addView(hint, box(-1, -2, 9));
    pane.addView(
        text(
            previous == null
                ? "Tên được lưu trên máy. Để chơi offline, hãy tải game bằng tài khoản Microsoft"
                      + " trước."
                : "Đổi tên vẫn giữ nguyên thế giới của hồ sơ này.",
            14,
            WHITE,
            false),
        box(-1, -2, 16));
    TextView save = center(previous == null ? "Tạo và sử dụng" : "Lưu tên", 16, INK, true);
    Runnable apply =
        () -> {
          try {
            choose(Accounts.saveLocal(name.getText().toString().trim(), previous));
          } catch (java.io.IOException e) {
            hint.setText(e.getMessage());
            hint.setTextColor(0xffffb5ad);
            name.requestFocus();
          }
        };
    action(save, LIME, 14, 0, apply);
    pane.addView(save, box(-1, 52, 18));
    name.setOnEditorActionListener(
        (v, action, event) -> {
          if (action != android.view.inputmethod.EditorInfo.IME_ACTION_DONE) return false;
          apply.run();
          return true;
        });
    sheet
        .getWindow()
        .setSoftInputMode(
            WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                | WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
    name.requestFocus();
  }

  private void forget(MinecraftAccount a) {
    boolean local = Accounts.local(a);
    new AlertDialog.Builder(this)
        .setTitle((local ? "Xóa hồ sơ " : "Đăng xuất ") + a.username + "?")
        .setMessage(
            local
                ? "Thế giới vẫn nằm trong instances/offline/"
                    + a.profileId
                    + "/. Tạo lại tên cũ sẽ mở một thư mục mới."
                : "Xóa phiên Microsoft đã lưu trên máy. Các thế giới và hồ sơ offline vẫn được giữ"
                      + " lại.")
        .setPositiveButton(
            local ? "Xóa hồ sơ" : "Đăng xuất",
            (d, i) -> {
              if (!Accounts.remove(this, a)) {
                error("Không thể xóa hồ sơ đã lưu.");
                return;
              }
              if (!local) CookieManager.getInstance().removeAllCookies(null);
              sheet.dismiss();
              render();
            })
        .setNegativeButton("Hủy", null)
        .show();
  }

  private void missingGame() {
    LinearLayout pane = panel("Chưa cài " + p.id);
    pane.addView(
        text(
            "Tài khoản offline chỉ mở được bản đã cài. Chọn bản khác hoặc dùng Microsoft có quyền"
                + " chơi để tải bản này trước.",
            15,
            WHITE,
            false),
        box(-1, -2, 10));
    option(pane, "Chọn phiên bản", false, this::versions);
    option(pane, "Đổi tài khoản", false, this::accountMenu);
  }

  private void login() {
    if (!Tools.isOnline(this)) {
      error("Cần kết nối Internet để đăng nhập Microsoft.");
      return;
    }
    startActivityForResult(new Intent(this, Login.class), 41);
  }

  @Override
  protected void onActivityResult(int key, int result, Intent data) {
    super.onActivityResult(key, result, data);
    if (key != 41) return;
    LauncherPreferences.loadPreferences(this);
    render();
    if (result == RESULT_FIRST_USER)
      error("Microsoft chưa xác nhận đăng nhập. Kiểm tra kết nối, tài khoản Xbox và thử lại.");
    if (result == RESULT_OK)
      Toast.makeText(this, "Đã đăng nhập Microsoft", Toast.LENGTH_SHORT).show();
  }

  private void confirm() {
    if (p.installed() && p.hasJava()) {
      advance(false);
      return;
    }
    new AlertDialog.Builder(this)
        .setTitle("Tải Minecraft " + p.id + "?")
        .setMessage(
            (p.hasJava() ? "" : "Java " + p.major + " sẽ được cài trước. ")
                + "Nên dùng Wi-Fi và để trống ít nhất 1 GB. Giữ ứng dụng mở trong lúc tải.")
        .setNegativeButton("Để sau", null)
        .setPositiveButton("Tiếp tục", (d, i) -> advance(false))
        .show();
  }

  private void advance(boolean downloaded) {
    boolean valid = account != null && account.expiresAt > System.currentTimeMillis() + 60000;
    switch (p.step(account != null, valid, downloaded, Accounts.local(account))) {
      case "missing-game":
        if (busy) stop();
        missingGame();
        break;
      case "missing-java":
        if (busy) stop();
        new AlertDialog.Builder(this)
            .setTitle("Chưa cài Java " + p.major)
            .setMessage("Bạn cần kết nối mạng để tải Java một lần trước khi chơi offline.")
            .setPositiveButton("Tải Java", (d, i) -> getRuntime(false))
            .setNegativeButton("Để sau", null)
            .show();
        break;
      case "local-files":
        files(true);
        break;
      case "login":
        login();
        break;
      case "refresh":
        start("Đang làm mới phiên Microsoft…");
        new MicrosoftBackgroundLogin(true, account.msaRefreshToken)
            .performLogin(
                null,
                a -> {
                  PojavProfile.setCurrentProfile(this, a.username);
                  account = a;
                  LauncherPreferences.loadPreferences(this);
                  advance(downloaded);
                },
                e ->
                    error(
                        "Không thể làm mới phiên. Kiểm tra mạng hoặc đăng xuất và đăng nhập lại."));
        break;
      case "space":
        error("Dung lượng trống không đủ. Hãy dọn thêm bộ nhớ rồi thử lại.");
        break;
      case "runtime":
        getRuntime(true);
        break;
      case "files":
        files(false);
        break;
      case "play":
        launch();
        break;
    }
  }

  private void start(String label) {
    busy = true;
    status = label;
    percent = -1;
    getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    render();
  }

  private void stop() {
    busy = false;
    getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    if (!isFinishing() && !isDestroyed()) render();
  }

  private void getRuntime(boolean play) {
    start("Đang chuẩn bị Java…");
    Core current = p;
    worker.execute(
        () -> {
          try {
            Engine.runtime(this, current, this::report);
            runOnUiThread(
                () -> {
                  if (isDestroyed()) return;
                  if (play) advance(false);
                  else {
                    stop();
                    Toast.makeText(this, "Đã cài Java " + p.major, Toast.LENGTH_SHORT).show();
                  }
                });
          } catch (Exception e) {
            failure("Chưa cài được Java", e);
          }
        });
  }

  private void files(boolean offline) {
    start(offline ? "Đang mở bản đã cài…" : "Đang chuẩn bị thư viện…");
    Core current = p;
    worker.execute(
        () -> {
          try {
            JMinecraftVersionList.Version version = Engine.prepare(this, current);
            if (offline) {
              Engine.checkLocal(this, current);
              runOnUiThread(() -> advance(true));
              return;
            }
            if (!Tools.isOnline(this) && !current.installed())
              throw new java.io.IOException("Cần có Internet trong lần tải đầu tiên.");
            new MinecraftDownloader()
                .start(
                    this,
                    version,
                    current.id,
                    new AsyncMinecraftDownloader.DoneListener() {
                      public void onDownloadDone() {
                        File dir = new File(Tools.DIR_HOME_VERSION, current.id);
                        if (new File(dir, current.id + ".jar").length() == 0) {
                          error("Chưa có tệp game. Hãy kiểm tra kết nối.");
                          return;
                        }
                        if (Tools.isOnline(Home.this) && account != null && account.isMicrosoft)
                          current.prefs.edit().putBoolean("done:" + dir, true).apply();
                        runOnUiThread(() -> advance(true));
                      }

                      public void onDownloadFailed(Throwable problem) {
                        failure("Không tải được dữ liệu game", problem);
                      }
                    });
          } catch (Exception e) {
            failure("Chưa chuẩn bị được phiên bản", e);
          }
        });
  }

  private void launch() {
    if (!visible) {
      pendingPlay = true;
      report("Sẵn sàng mở Minecraft", 100);
      return;
    }
    Intent game = new Intent(this, MainActivity.class);
    game.putExtra(MainActivity.INTENT_MINECRAFT_VERSION, p.id);
    startActivity(game);
    finish();
  }

  private void failure(String prefix, Throwable e) {
    String detail = e.getMessage();
    if (detail == null || detail.length() > 155 || detail.contains("://"))
      detail = e.getClass().getSimpleName() + ". Kiểm tra mạng và thử lại.";
    error(prefix + ".\n" + detail);
  }

  private void error(String detail) {
    runOnUiThread(
        () -> {
          if (isDestroyed() || isFinishing()) return;
          if (busy) stop();
          new AlertDialog.Builder(this)
              .setTitle("Lá Launcher")
              .setMessage(detail)
              .setPositiveButton("Đóng", null)
              .show();
        });
  }

  private void report(String label, int n) {
    runOnUiThread(
        () -> {
          if (!busy || isDestroyed() || msg == null) return;
          percent = n;
          status = label;
          msg.setText(label);
          progress.setIndeterminate(n < 0);
          if (n >= 0) progress.setProgress(n);
        });
  }

  public void onProgressStarted() {}

  public void onProgressEnded() {}

  public void onProgressUpdated(int n, int res, Object... a) {
    String label = "Đang kiểm tra và tải game  ·  " + n + "%";
    if (a != null && a.length == 3 && a[0] instanceof Double)
      label = String.format(Locale.US, "%.1f / %.1f MB   ·   %.1f MB/s", a);
    report(label, n);
  }
}
