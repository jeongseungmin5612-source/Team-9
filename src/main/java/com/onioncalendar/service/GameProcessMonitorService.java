package com.onioncalendar.service;

import com.onioncalendar.model.Schedule;
import com.onioncalendar.model.ScheduleBook;
import com.onioncalendar.util.SoundUtil;
import com.onioncalendar.view.AlertView;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.util.List;
import java.util.Timer;
import java.util.TimerTask;

public class GameProcessMonitorService {
    private Timer timer;
    private ScheduleBook scheduleBook;
    
    // 감지할 게임 프로세스 이름들
    private final String[] gameProcesses = {"LeagueClient.exe", "Valorant.exe", "Overwatch.exe", "Steam.exe"};

    public GameProcessMonitorService(ScheduleBook scheduleBook) {
        this.scheduleBook = scheduleBook;
    }

    public void startMonitoring() {
        if (timer != null) {
            stopMonitoring(); // 중복 실행 방지
        }
        timer = new Timer(true);
        
        // 1분(60000ms)마다 백그라운드에서 검사 실행
        timer.scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() {
                if (isAssignmentDueTomorrow() && isGameRunning()) {
                    System.out.println("[경고] 내일 마감인 과제가 있는데 게임이 실행 중입니다!");
                    SoundUtil.playAlertSound();
                    AlertView.showGameAlert();
                }
            }
        }, 0, 60000);
    }

    private boolean isGameRunning() {
        // Windows 환경이 아닌 경우 예외 방지
        String os = System.getProperty("os.name").toLowerCase();
        if (!os.contains("win")) {
            return false;
        }

        Process process = null;
        try {
            // 1. Runtime.exec 대신 최신 표준인 ProcessBuilder 사용
            ProcessBuilder pb = new ProcessBuilder("tasklist");
            process = pb.start();

            // 2. try-with-resources로 BufferedReader 자동 닫기 (리소스 누수 방지)
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), Charset.forName("MS949")))) {
                
                String line;
                while ((line = reader.readLine()) != null) {
                    String lowerLine = line.toLowerCase();
                    for (String game : gameProcesses) {
                        if (lowerLine.contains(game.toLowerCase())) {
                            return true; // 여기서 return해도 try-with-resources와 finally가 안전하게 정리함
                        }
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("프로세스 검사 중 오류 발생: " + e.getMessage());
            e.printStackTrace(); // 정확한 오류 원인 파악을 위해 추가
        } finally {
            // 3. 중간에 return 하더라도 외부 프로세스 자원 확실히 해제
            if (process != null && process.isAlive()) {
                process.destroy();
            }
        }
        return false;
    }

    private boolean isAssignmentDueTomorrow() {
        if (scheduleBook == null) {
            return false;
        }
        List<Schedule> dueTomorrowList = scheduleBook.findDueTomorrow();
        return dueTomorrowList != null && !dueTomorrowList.isEmpty();
    }
    
    public void stopMonitoring() {
        if (timer != null) {
            timer.cancel();
            timer = null;
        }
    }
}
