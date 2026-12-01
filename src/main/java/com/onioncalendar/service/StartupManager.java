package com.onioncalendar.service;

import com.onioncalendar.Main;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Locale;

/**
 * Windows 시작 프로그램 등록/해제.
 *
 * 시작프로그램 폴더(shell:startup)에 "CAMPLE.lnk" 바로가기를 만든다.
 * - 작업 관리자 [시작 앱] 탭에 "CAMPLE"이라는 이름으로 보인다.
 * - 바로가기의 "시작 위치"를 프로젝트 폴더로 지정해서, 부팅 시에도 data/와 이미지 경로가 맞는다.
 * - javaw로 실행해서 콘솔 창이 뜨지 않는다.
 */
public class StartupManager {
    private static final String APP_NAME = "CAMPLE";
    /** 예전 방식(레지스트리 Run 키) 정리용 */
    private static final String RUN_KEY = "HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Run";
    private static final String OLD_RUN_VALUE = "CAMPLE_OnionCalendar";

    /** 시작프로그램 폴더에 바로가기를 만든다 */
    public boolean register() {
        if (!isWindows()) return false;
        try {
            File shortcut = shortcutFile();
            String javaw = javawPath();
            String classPath = new File(Main.class.getProtectionDomain().getCodeSource().getLocation().toURI())
                    .getAbsolutePath();
            String workDir = new File(System.getProperty("user.dir")).getAbsolutePath();

            // PowerShell로 바로가기 생성 (작은따옴표 문자열 안의 ' 는 '' 로 이스케이프)
            String script = "$s = (New-Object -ComObject WScript.Shell).CreateShortcut(" + ps(shortcut.getAbsolutePath()) + ");"
                    + "$s.TargetPath = " + ps(javaw) + ";"
                    + "$s.Arguments = " + ps("-cp \"" + classPath + "\" com.onioncalendar.Main") + ";"
                    + "$s.WorkingDirectory = " + ps(workDir) + ";"
                    + "$s.Description = " + ps("CAMPLE 일정 관리") + ";"
                    + "$s.Save()";
            boolean ok = runPowerShell(script) && shortcut.isFile();
            if (ok) removeOldRegistryEntry();
            return ok;
        } catch (Exception e) {
            return false;
        }
    }

    /** 바로가기를 지운다 (예전 레지스트리 등록도 같이 정리) */
    public boolean unregister() {
        if (!isWindows()) return false;
        removeOldRegistryEntry();
        File shortcut = shortcutFile();
        return !shortcut.exists() || shortcut.delete();
    }

    /** 지금 시작 프로그램으로 등록되어 있는지 (설정 체크박스 초기값용) */
    public boolean isRegistered() {
        return isWindows() && shortcutFile().isFile();
    }

    // ── 내부 ──

    private static boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
    }

    /** %APPDATA%\Microsoft\Windows\Start Menu\Programs\Startup\CAMPLE.lnk */
    private static File shortcutFile() {
        String appData = System.getenv("APPDATA");
        File startup = new File(appData == null ? "" : appData,
                "Microsoft\\Windows\\Start Menu\\Programs\\Startup");
        return new File(startup, APP_NAME + ".lnk");
    }

    private static String javawPath() {
        String bin = System.getProperty("java.home") + File.separator + "bin" + File.separator;
        File javaw = new File(bin + "javaw.exe");
        return javaw.exists() ? javaw.getAbsolutePath() : bin + "java.exe";
    }

    /** PowerShell 작은따옴표 문자열 리터럴 */
    private static String ps(String s) {
        return "'" + s.replace("'", "''") + "'";
    }

    /** 스크립트를 -EncodedCommand(UTF-16LE Base64)로 넘겨서 따옴표·한글 경로 문제를 피한다 */
    private static boolean runPowerShell(String script) throws Exception {
        String encoded = Base64.getEncoder().encodeToString(script.getBytes(StandardCharsets.UTF_16LE));
        Process p = new ProcessBuilder("powershell", "-NoProfile", "-NonInteractive",
                "-ExecutionPolicy", "Bypass", "-EncodedCommand", encoded)
                .redirectErrorStream(true).start();
        p.getInputStream().readAllBytes();
        return p.waitFor() == 0;
    }

    private static void removeOldRegistryEntry() {
        try {
            Process p = new ProcessBuilder("reg", "delete", RUN_KEY, "/v", OLD_RUN_VALUE, "/f")
                    .redirectErrorStream(true).start();
            p.getInputStream().readAllBytes();
            p.waitFor();
        } catch (Exception ignored) { }
    }
}
