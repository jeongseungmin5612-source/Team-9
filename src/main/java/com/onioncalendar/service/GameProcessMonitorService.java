package com.onioncalendar.service;

import com.onioncalendar.model.Schedule;
import com.onioncalendar.model.ScheduleBook;
import com.onioncalendar.model.ScheduleType;
import com.onioncalendar.util.SoundUtil;
import com.onioncalendar.view.AlertView;

import javax.swing.SwingUtilities;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Timer;
import java.util.TimerTask;

/**
 * 게임 프로세스를 주기적으로 확인하고, 내일 마감인 미완료 과제가 있을 때만
 * 강제 알림(소리 + 경고창)을 띄운다.
 */
public class GameProcessMonitorService {
    /** 실행 중이기만 하면 게임 실행으로 보는 프로세스 (대소문자 무시). */
    private static final List<String> GAME_PROCESSES = List.of(
            "League of Legends.exe", "VALORANT-Win64-Shipping.exe", "Overwatch.exe");

    /** 창이 떠 있을 때만 게임 실행으로 보는 프로세스. 트레이 상주 상태는 무시한다. */
    private static final List<String> WINDOW_ONLY_PROCESSES = List.of("steam.exe");

    /** 프로세스 확인 주기 */
    private static final long CHECK_INTERVAL_MS = 10_000L;
    /** 경고창을 닫은 뒤에도 게임이 켜져 있을 때 다시 경고하기까지의 간격 */
    private static final long REALERT_MS = 10_000L;

    private final ScheduleBook scheduleBook;
    private Timer timer;
    private volatile boolean monitoring = false;

    /** 마지막 경고창을 닫은 시각. 0이면 이번 게임 실행에서 아직 경고하지 않은 상태. EDT 전용. */
    private long lastAlertClosedAt = 0;
    /** 경고창이 떠 있는지 여부. EDT 전용. */
    private boolean alertShowing = false;

    public GameProcessMonitorService(ScheduleBook scheduleBook) {
        this.scheduleBook = scheduleBook;
    }

    /** 감시를 시작한다. 이미 감시 중이면 다시 시작한다. */
    public synchronized void startMonitoring() {
        stopMonitoring();
        monitoring = true;
        timer = new Timer("game-monitor", true);
        timer.schedule(new TimerTask() {
            @Override public void run() {
                try {
                    boolean gameRunning = isGameRunning();
                    SwingUtilities.invokeLater(() -> handle(gameRunning));
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }, 0, CHECK_INTERVAL_MS);
    }

    /** 감시를 멈춘다. */
    public synchronized void stopMonitoring() {
        monitoring = false;
        if (timer != null) { timer.cancel(); timer = null; }
    }

    /**
     * 확인 결과를 받아 경고 여부를 정한다. EDT에서 실행된다.
     * 소리와 경고창은 항상 함께 나가며, 조건이 맞지 않으면 둘 다 나가지 않는다.
     */
    private void handle(boolean gameRunning) {
        if (!monitoring) return;
        if (!gameRunning) {
            lastAlertClosedAt = 0;
            return;
        }
        if (alertShowing) return;
        if (lastAlertClosedAt != 0
                && System.currentTimeMillis() - lastAlertClosedAt < REALERT_MS) return;
        if (!hasAssignmentDueTomorrow()) return;

        alertShowing = true;
        try {
            SoundUtil.playAlertSound();
            AlertView.showGameAlert();
        } finally {
            lastAlertClosedAt = System.currentTimeMillis();
            alertShowing = false;
        }
    }

    /**
     * 감시 대상 게임이 실행 중이거나, 창 전용 프로세스가 창을 띄우고 있으면 true.
     * Windows가 아니면 항상 false.
     */
    private boolean isGameRunning() {
        if (!System.getProperty("os.name").toLowerCase(Locale.ROOT).contains("win")) return false;

        for (String line : tasklist("/FO", "CSV", "/NH")) {
            int end = line.indexOf("\",");
            if (end < 0) continue;
            String name = line.substring(1, end);
            for (String game : GAME_PROCESSES) {
                if (game.equalsIgnoreCase(name)) return true;
            }
        }
        for (String process : WINDOW_ONLY_PROCESSES) {
            if (hasWindow(process)) return true;
        }
        return false;
    }

    /** 해당 프로세스가 창 제목을 가진 상태로 실행 중이면 true. */
    private boolean hasWindow(String imageName) {
        for (String line : tasklist("/V", "/FO", "CSV", "/NH", "/FI", "IMAGENAME eq " + imageName)) {
            int idx = line.lastIndexOf("\",\"");
            if (idx < 0 || !line.endsWith("\"")) continue;
            String title = line.substring(idx + 3, line.length() - 1).trim();
            if (!title.isEmpty() && !title.equalsIgnoreCase("N/A") && !title.equals("해당 없음")) {
                return true;
            }
        }
        return false;
    }

    /** tasklist를 실행해 따옴표로 시작하는 결과 줄만 돌려준다. 실패하면 빈 목록. */
    private List<String> tasklist(String... args) {
        List<String> command = new ArrayList<>();
        command.add("tasklist");
        command.addAll(List.of(args));
        List<String> lines = new ArrayList<>();
        Process p = null;
        try {
            p = new ProcessBuilder(command).redirectErrorStream(true).start();
            try (BufferedReader r = new BufferedReader(
                    new InputStreamReader(p.getInputStream(), Charset.forName("MS949")))) {
                String line;
                while ((line = r.readLine()) != null) {
                    if (line.startsWith("\"")) lines.add(line);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (p != null) p.destroy();
        }
        return lines;
    }

    /** 완료하지 않은 과제 중 마감일이 내일인 것이 있으면 true. 시험·공부·개인 일정은 세지 않는다. */
    private boolean hasAssignmentDueTomorrow() {
        if (scheduleBook == null) return false;
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        for (Schedule s : scheduleBook.getSchedules()) {
            if (s.getType() != ScheduleType.ASSIGNMENT || s.isDone()) continue;
            LocalDateTime due = (s.getEnd() != null) ? s.getEnd() : s.getStart();
            if (due != null && due.toLocalDate().equals(tomorrow)) return true;
        }
        return false;
    }
}
