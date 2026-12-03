package com.onioncalendar.service;

import com.onioncalendar.model.Schedule;
import com.onioncalendar.model.ScheduleBook;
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

public class GameProcessMonitorService {
    private Timer timer;
    private final ScheduleBook scheduleBook;

    // 정확히 일치하는 프로세스 이름만 (소문자). 실제 게임 본체 이름을 추가하세요.
    private static final Set<String> GAME_PROCESSES = Set.of(
            "league of legends.exe", "valorant-win64-shipping.exe", "overwatch.exe", "Steam.exe");

    // 이번 "게임 실행 세션"에서 이미 알림을 띄웠는지
    private boolean alertedThisSession = false;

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
            alertedThisSession = false;   // 게임이 꺼지면 리셋
            return;
        }
        if (alertedThisSession) return;   // 같은 세션에서는 한 번만
        if (!hasAssignmentDueWithin24h()) return;

        alertedThisSession = true;
        SwingUtilities.invokeLater(() -> {
            SoundUtil.playAlertSound();
            AlertView.showGameAlert();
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
                    String name = line.substring(1, end).toLowerCase();
                    if (GAME_PROCESSES.contains(name)) return true;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (p != null) p.destroy();
        }
        return false;
    }

    private boolean hasAssignmentDueWithin24h() {
        if (scheduleBook == null) return false;
        List<Schedule> list = scheduleBook.findDueTomorrow(); // TODO: 24시간 이내 기준으로 교체
        return list != null && !list.isEmpty();
    }

    public synchronized void stopMonitoring() {
        if (timer != null) { timer.cancel(); timer = null; }
    }
}
