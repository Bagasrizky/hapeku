package com.smartphonemod.client;

import com.smartphonemod.client.app.*;
import com.smartphonemod.client.compat.PhotoTextures;
import com.smartphonemod.client.compat.ScreenCompat;
import com.smartphonemod.client.app.CameraApp;
import com.smartphonemod.client.ui.Draw;
import com.smartphonemod.client.ui.PhoneButton;
import com.smartphonemod.client.ui.Theme;
import com.smartphonemod.client.ui.Ui;
import com.smartphonemod.data.PhoneLook;
import com.smartphonemod.data.PhoneSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.nio.file.Path;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Layar smartphone: badan (frame/bezel mengikuti kustomisasi), status bar, navigasi,
 * animasi buka/tutup dan transisi antar aplikasi. Semua interaksi memakai widget Button (sentuh = klik).
 */
public class PhoneScreen extends Screen {
    public static PhoneScreen current;

    private static final long OPEN_MS = 240, CLOSE_MS = 170, TRANS_MS = 230;
    public static final int STATUS_H = 12, NAV_H = 16;
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");

    public String appId;
    private PhoneApp app;
    private final PhoneContext ctx = new PhoneContext(this);
    private final List<AbstractWidget> widgets = new ArrayList<>();
    private final List<AbstractWidget> navWidgets = new ArrayList<>();

    private int px, py, pw, ph, sx, sy, sw, sh;
    private long openedAt, closingAt, transStart;
    private boolean closing, fade, wasDead;
    private int[] transFrom;
    private boolean unlocked;
    private static long keepUnlockedUntil;
    private String wpName = "";
    private Path wpPath;

    public PhoneScreen(String start) {
        super(Component.literal("Smartphone"));
        this.appId = start;
        this.unlocked = System.currentTimeMillis() < keepUnlockedUntil;
    }

    // ------------------------------------------------------------------ static entry points
    public static void open(String id) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (!HandController.firstPerson(mc)) {
            ClientState.toast(Lang.t("Phone"), Lang.t("Switch to first person to use the screen"));
            return;
        }
        if (!ClientState.synced) ClientState.send("sync");
        ClientState.send("request_players");
        ClientState.send("bank_sync");
        String start = ClientState.call != null ? "call" : id;
        if (!ClientState.profile.settings.setupDone) start = "setup";
        else if (ClientState.call == null && System.currentTimeMillis() >= keepUnlockedUntil) start = "lock";
        ScreenCompat.open(new PhoneScreen(start));
    }

    /** Tetap terbuka (tanpa layar kunci) untuk waktu singkat, mis. saat kamera menutup layar untuk memotret. */
    public static void keepUnlocked(long ms) {
        keepUnlockedUntil = System.currentTimeMillis() + ms;
    }

    public static void dataChanged() {
        PhoneScreen s = current;
        if (s == null) return;
        s.gate();
        if (s.app != null) s.app.onData(s.ctx);
    }

    /** Data akun berubah (login/reset): arahkan ke setup bila perangkat belum diatur, atau keluar dari setup bila sudah. */
    private void gate() {
        var st = ClientState.profile.settings;
        if (!st.setupDone && !appId.equals("setup")) {
            if (app != null) app.onClose(ctx);
            appId = "setup";
            app = createApp("setup");
            transStart = System.currentTimeMillis();
            fade = true;
            rebuild();
        } else if (st.setupDone && appId.equals("setup")) {
            unlock();
        }
    }

    public void unlock() {
        unlocked = true;
        openApp("home", null);
    }

    public static void showCall() {
        PhoneScreen s = current;
        if (s != null) s.openApp("call", null);
    }

    public void closeNow() {
        ScreenCompat.close();
    }

    // ------------------------------------------------------------------ lifecycle
    private static PhoneApp createApp(String id) {
        return switch (id) {
            case "phone" -> new DialerApp();
            case "messages" -> new MessagesApp();
            case "camera" -> new CameraApp();
            case "gallery" -> new GalleryApp();
            case "browser" -> new BrowserApp();
            case "music" -> new MusicApp();
            case "maps" -> new MapsApp();
            case "notes" -> new NotesApp();
            case "calculator" -> new CalculatorApp();
            case "settings" -> new SettingsApp();
            case "call" -> new CallApp();
            case "bank" -> new BankApp();
            case "setup" -> new SetupApp();
            case "panel" -> new PanelApp();
            case "lock" -> new LockApp();
            case "social" -> new SocialApp();
            case "games" -> new GamesApp();
            case "chatgjls" -> new ChatApp();
            default -> new HomeApp();
        };
    }

    public Theme theme() {
        return Theme.of(ClientState.profile.settings.darkTheme);
    }

    private boolean dead() {
        return ClientState.profile.battery <= 0.01f;
    }

    @Override
    protected void init() {
        current = this;
        ph = Math.min(this.height - 6, 330);
        pw = Math.min(this.width - 4, Math.max(150, Math.min(200, (int) (ph * 0.6f))));
        px = (this.width - pw) / 2;
        py = (this.height - ph) / 2;
        sx = px + 4;
        sy = py + 4;
        sw = pw - 8;
        sh = ph - 8;
        if (!ClientState.profile.settings.setupDone && !appId.equals("setup")) {
            appId = "setup";
            app = null;
        }
        if (app == null) app = createApp(appId);
        if (openedAt == 0) openedAt = System.currentTimeMillis();
        rebuild();
    }

    public <T extends AbstractWidget> T addContentWidget(T w) {
        widgets.add(w);
        return addRenderableWidget(w);
    }

    private <T extends AbstractWidget> void addNav(T w) {
        navWidgets.add(w);
        addRenderableWidget(w);
    }

    public void rebuild() {
        clearWidgets();
        widgets.clear();
        navWidgets.clear();
        ctx.x = sx;
        ctx.y = sy + STATUS_H;
        ctx.w = sw;
        ctx.h = sh - STATUS_H - NAV_H;
        wasDead = dead();
        if (!wasDead && app != null) app.init(ctx);
        int ny = sy + sh - NAV_H;
        PhoneButton.Painter none = (b, g, h) -> { };
        addNav(Ui.hit(sx, ny, sw / 3, NAV_H, this::backPressed, none));
        addNav(Ui.hit(sx + sw / 3, ny, sw / 3, NAV_H, this::goHome, none));
        if (!wasDead && ClientState.profile.settings.setupDone && (unlocked || ClientState.call != null)) {
            if (ClientState.call != null && !appId.equals("call")) {
                addNav(Ui.hit(sx, sy, sw, STATUS_H, () -> openApp("call", null), none));
            } else {
                addNav(Ui.hit(sx, sy, sw / 2, STATUS_H, () -> openPanel(0), none));
                addNav(Ui.hit(sx + sw / 2, sy, sw - sw / 2, STATUS_H, () -> openPanel(1), none));
            }
        }
    }

    public void goHome() {
        if (!ClientState.profile.settings.setupDone || !unlocked) return;
        openApp("home", null);
    }

    private String returnTo = "home";

    public String returnApp() {
        return returnTo == null || returnTo.equals("panel") ? "home" : returnTo;
    }

    private void openPanel(int tab) {
        PanelApp.tab = tab;
        if (appId.equals("panel")) rebuild();
        else openApp("panel", null);
    }

    private void backPressed() {
        if (wasDead || appId.equals("lock")) {
            onClose();
            return;
        }
        if (app != null && app.onBack(ctx)) return;
        if (!appId.equals("home")) goHome();
        else onClose();
    }

    public void openApp(String id, int[] originRect) {
        if (id.equals(appId) && app != null) return;
        if (!unlocked && ClientState.profile.settings.setupDone && !id.equals("lock") && !id.equals("call")) return;
        if (app != null) app.onClose(ctx);
        if (appId.equals("gallery") || appId.equals("settings")) PhotoTextures.releaseAll();
        if (id.equals("panel")) returnTo = appId;
        appId = id;
        app = createApp(id);
        transStart = System.currentTimeMillis();
        transFrom = originRect;
        fade = originRect == null;
        rebuild();
    }

    @Override
    public void tick() {
        long now = System.currentTimeMillis();
        if (closing && now - closingAt >= CLOSE_MS) {
            ScreenCompat.close();
            return;
        }
        if (!closing && !HandController.firstPerson(Minecraft.getInstance())) {
            onClose();
            return;
        }
        if (dead() != wasDead) rebuild();
        if (!wasDead && app != null) app.tick(ctx);
    }

    @Override
    public void onClose() {
        if (closing) return;
        closing = true;
        closingAt = System.currentTimeMillis();
        if (app != null) app.onClose(ctx);
        PhotoTextures.releaseAll();
    }

    @Override
    public void removed() {
        if (current == this) current = null;
        CameraApp.releaseHud(false);
        super.removed();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ------------------------------------------------------------------ rendering
    private static float ease(float t) {
        float u = 1f - Math.max(0f, Math.min(1f, t));
        return 1f - u * u * u;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        long now = System.currentTimeMillis();
        float open = ease((now - openedAt) / (float) OPEN_MS);
        if (closing) open = 1f - ease((now - closingAt) / (float) CLOSE_MS);
        boolean cam = appId.equals("camera") && !wasDead;
        if (!cam) g.fill(0, 0, this.width, this.height, ((int) (0x70 * open)) << 24);
        int reveal = (int) ((ph + 8) * open);
        if (reveal <= 0) return;
        int top = Math.max(0, py + ph + 4 - reveal);
        g.enableScissor(0, top, this.width, this.height);
        drawBody(g, cam);
        drawScreen(g, mx, my, dt, now, cam);
        g.disableScissor();
    }

    private void drawBody(GuiGraphicsExtractor g, boolean cam) {
        if (!cam) {
            bodyFull(g);
            return;
        }
        int cy0 = sy + STATUS_H, cy1 = sy + sh - NAV_H;
        int[][] bands = {{0, 0, width, cy0}, {0, cy1, width, height}, {0, cy0, sx, cy1}, {sx + sw, cy0, width, cy1}};
        for (int[] b : bands) {
            g.enableScissor(b[0], b[1], b[2], b[3]);
            bodyFull(g);
            g.disableScissor();
        }
    }

    private void bodyFull(GuiGraphicsExtractor g) {
        PhoneLook l = ClientState.profile.look;
        Draw.rrect(g, px - 1, py - 1, pw + 2, ph + 2, 15, 0x66000000);
        if (!l.caseStyle.equals("none")) Draw.rrect(g, px - 2, py - 2, pw + 4, ph + 4, 15, Draw.argb(l.caseColor));
        Draw.rrect(g, px, py, pw, ph, 13, Draw.argb(l.frameColor));
        Draw.rrect(g, px + 2, py + 2, pw - 4, ph - 4, 11, 0xFF05060A);
        int btn = Draw.argb(l.buttonColor);
        g.fill(px + pw, py + ph / 4, px + pw + 2, py + ph / 4 + 16, btn);
        g.fill(px + pw, py + ph / 4 + 22, px + pw + 2, py + ph / 4 + 32, btn);
    }

    private void drawScreen(GuiGraphicsExtractor g, int mx, int my, float dt, long now, boolean cam) {
        Theme th = theme();
        Font f = font;
        boolean home = appId.equals("home");
        int cy0 = sy + STATUS_H, cy1 = sy + sh - NAV_H;
        if (wasDead) {
            g.fill(sx, sy, sx + sw, sy + sh, 0xFF000000);
            Draw.ctext(g, f, Lang.t("Battery empty"), sx + sw / 2, sy + sh / 2 - 12, 0xFFFFFFFF);
            drawNav(g, th, 0xFF000000, 0xFFFFFFFF);
            return;
        }
        int navBg;
        if (home) {
            drawWallpaper(g);
            navBg = 0;
        } else if (cam) {
            g.fill(sx, sy, sx + sw, cy0, 0xFF000000);
            g.fill(sx, cy1, sx + sw, sy + sh, 0xFF000000);
            navBg = 0xFF000000;
        } else {
            g.fill(sx, sy, sx + sw, sy + sh, th.bg);
            navBg = th.bg;
        }

        float tp = Math.min(1f, (now - transStart) / (float) TRANS_MS);
        float e = ease(tp);
        int x0 = sx, y0 = cy0, x1 = sx + sw, y1 = cy1;
        if (tp < 1f && transFrom != null && !fade) {
            x0 = (int) (transFrom[0] + (sx - transFrom[0]) * e);
            y0 = (int) (transFrom[1] + (cy0 - transFrom[1]) * e);
            x1 = (int) ((transFrom[0] + transFrom[2]) + ((sx + sw) - (transFrom[0] + transFrom[2])) * e);
            y1 = (int) ((transFrom[1] + transFrom[3]) + (cy1 - (transFrom[1] + transFrom[3])) * e);
            if (x1 <= x0) x1 = x0 + 1;
            if (y1 <= y0) y1 = y0 + 1;
            g.fill(x0, y0, x1, y1, th.bg);
        }
        g.enableScissor(x0, y0, x1, y1);
        if (app != null) app.render(ctx, g, mx, my);
        for (AbstractWidget w : widgets) w.extractRenderState(g, mx, my, dt);
        g.disableScissor();
        if (tp < 1f && fade) g.fill(sx, cy0, sx + sw, cy1, ((int) (0xAA * (1f - e))) << 24 | (th.bg & 0xFFFFFF));

        drawStatus(g, th, home || cam, f);
        drawNav(g, th, navBg, (home || cam) ? 0xFFFFFFFF : th.text);
        for (AbstractWidget w : navWidgets) w.extractRenderState(g, mx, my, dt);
    }

    private void drawWallpaper(GuiGraphicsExtractor g) {
        PhoneSettings st = ClientState.profile.settings;
        PhotoTextures.Tex t = null;
        if (!st.wallpaperPhoto.isEmpty()) {
            if (!st.wallpaperPhoto.equals(wpName)) {
                wpName = st.wallpaperPhoto;
                wpPath = PhotoTextures.resolve(wpName);
            }
            t = PhotoTextures.get(wpPath, 512);
        } else {
            wpName = "";
        }
        if (t != null) {
            Draw.photo(g, t.id(), t.w(), t.h(), sx, sy, sw, sh, true);
            g.fill(sx, sy, sx + sw, sy + sh, 0x30000000);
        } else {
            int[] w = PhoneSettings.WALLPAPERS[st.wallpaper];
            g.fillGradient(sx, sy, sx + sw, sy + sh, Draw.argb(w[0]), Draw.argb(w[1]));
        }
    }

    private void drawStatus(GuiGraphicsExtractor g, Theme th, boolean overWallpaper, Font f) {
        boolean calling = ClientState.call != null && !appId.equals("call");
        int fg = overWallpaper ? 0xFFFFFFFF : th.text;
        if (calling) {
            g.fill(sx, sy, sx + sw, sy + STATUS_H, 0xFF16A34A);
            fg = 0xFFFFFFFF;
            String s = Lang.t("Call: ") + Draw.fit(f, ClientState.call.name, 60);
            Draw.text(g, f, s, sx + 4, sy + 2, fg);
        } else {
            Draw.text(g, f, LocalTime.now().format(CLOCK), sx + 5, sy + 2, fg);
        }
        Draw.rrect(g, sx + sw / 2 - 3, sy + 2, 6, 6, 3, 0xFF000000);
        float bat = ClientState.profile.battery;
        int bx = sx + sw - 20, by = sy + 2;
        int bcol = bat < 15f ? 0xFFEF4444 : (bat < 30f ? 0xFFF59E0B : 0xFF22C55E);
        g.fill(bx, by, bx + 14, by + 7, fg);
        g.fill(bx + 1, by + 1, bx + 13, by + 6, overWallpaper ? 0xFF222222 : th.bg);
        g.fill(bx + 1, by + 1, bx + 1 + Math.max(0, Math.round(12 * bat / 100f)), by + 6, bcol);
        g.fill(bx + 14, by + 2, bx + 16, by + 5, fg);
        Draw.rtext(g, f, DeviceBattery.label(), bx - 3, sy + 2, fg);
        int signalX = bx - 3 - f.width(DeviceBattery.label()) - 12;
        for (int i = 0; i < 4; i++) g.fill(signalX + i * 3, by + 6 - (i + 1) * 2 + 1, signalX + i * 3 + 2, by + 7, fg);
    }

    private void drawNav(GuiGraphicsExtractor g, Theme th, int bg, int fg) {
        int ny = sy + sh - NAV_H;
        if (bg != 0) g.fill(sx, ny, sx + sw, sy + sh, bg);
        int cy = ny + NAV_H / 2;
        int bx = sx + sw / 6;
        for (int i = -4; i <= 4; i++) g.fill(bx - 2 + Math.abs(i), cy + i, bx + 3, cy + i + 1, fg);
        int hx = sx + sw / 2;
        Draw.rrect(g, hx - 5, cy - 5, 10, 10, 5, fg);
        Draw.rrect(g, hx - 3, cy - 3, 6, 6, 3, bg == 0 ? 0x66000000 : bg);
    }
}
