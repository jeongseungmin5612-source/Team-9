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
import java.util.List;
import java.util.Set;
import java.util.Timer;
import java.util.TimerTask;
import java.time.LocalDateTime;

public class GameProcessMonitorService {
    private Timer timer;
    private final ScheduleBook scheduleBook;

    // 정확히 일치하는 프로세스 이름만 (대소문자 무시). 실제 게임 본체 이름을 추가하세요.
    private static final Set<String> GAME_PROCESSES = Set.of(
            "League of legends.exe", "Valorant-win64-shipping.exe", "Overwatch.exe", "Steam.exe");

    /** 게임을 계속 켜두면 이 간격마다 다시 경고 (5분) */
    private static final long REALERT_MS = 5 * 60 * 1000L;

    // 마지막 경고창을 닫은 시각 (0 = 이번 게임 실행 중엔 아직 경고 안 함)
    private volatile long lastAlertClosedAt = 0;
    // 경고창이 지금 떠 있는지 (떠 있는 동안 겹쳐서 또 띄우지 않음)
    private volatile boolean alertShowing = false;

    public GameProcessMonitorService(ScheduleBook scheduleBook) {
        this.scheduleBook = scheduleBook;
    }

    public synchronized void startMonitoring() {
        stopMonitoring();
        timer = new Timer("game-monitor", true);
        timer.scheduleAtFixedRate(new TimerTask() {
            @Override public void run() {
                try {
                    check();
                } catch (Exception e) {
                    e.printStackTrace(); // 예외로 타이머가 죽는 것 방지
                }
            }
        }, 0, 10_000); // 껐다 켠 것을 빨리 감지하도록 10초
    }

    private void check() {
        boolean running = isGameRunning();
        if (!running) {
            lastAlertClosedAt = 0;          // 게임을 끄면 리셋 → 다시 켜면 바로 경고
            return;
        }
        if (alertShowing) return;           // 경고창이 아직 떠 있으면 겹쳐 띄우지 않음
        if (lastAlertClosedAt != 0
                && System.currentTimeMillis() - lastAlertClosedAt < REALERT_MS) return;   // 닫은 지 5분 안 됨
        if (!hasAssignmentDueWithin24h()) return;

        alertShowing = true;
        SwingUtilities.invokeLater(() -> {
            try {
                SoundUtil.playAlertSound();
                AlertView.showGameAlert();  // 사용자가 닫을 때까지 기다림
            } finally {
                lastAlertClosedAt = System.currentTimeMillis();   // 닫은 시점부터 5분 뒤 다시
                alertShowing = false;
            }
        });
    }

    private boolean isGameRunning() {
        if (!System.getProperty("os.name").toLowerCase().contains("win")) return false;
        Process p = null;
        try {
            p = new ProcessBuilder("tasklist", "/FO", "CSV", "/NH").start();
            try (BufferedReader r = new BufferedReader(
                    new InputStreamReader(p.getInputStream(), Charset.forName("MS949")))) {
                String line;
                while ((line = r.readLine()) != null) {
                    // CSV 첫 칼럼 = 이미지 이름: "Valorant.exe","1234",...
                    int end = line.indexOf("\",");
                    if (!line.startsWith("\"") || end < 0) continue;
                    String name = line.substring(1, end);
                    for (String game : GAME_PROCESSES) {
                        if (game.equalsIgnoreCase(name)) return true;   // 대소문자 무시하고 비교
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (p != null) p.destroy();
        }
        return false;
    }

    /** 오늘 또는 내일 마감인 미완료 과제 중 마감 시각이 지나지 않은 과제가 있는지 확인한다. */
    private boolean hasAssignmentDueWithin24h() {
        if (scheduleBook == null) return false;
    
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime cutoff = now.toLocalDate().plusDays(2).atStartOfDay();
    
        for (Schedule s : scheduleBook.getSchedules()) {
            if (s.getType() != ScheduleType.ASSIGNMENT || s.isDone()) continue;
    
            LocalDateTime due = s.getEnd() != null ? s.getEnd() : s.getStart();
            if (due != null && !due.isBefore(now) && due.isBefore(cutoff)) {
                return true;
            }
        }
        return false;
    }


    public synchronized void stopMonitoring() {
        if (timer != null) { timer.cancel(); timer = null; }
    }
}
