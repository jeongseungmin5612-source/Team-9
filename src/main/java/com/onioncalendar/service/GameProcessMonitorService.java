package com.onioncalendar.service;

import com.onioncalendar.model.Schedule;
import com.onioncalendar.model.ScheduleBook;
import com.onioncalendar.util.SoundUtil;
import com.onioncalendar.view.AlertView;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.List;
import java.util.Timer;
import java.util.TimerTask;

public class GameProcessMonitorService {
    private Timer timer;
    private ScheduleBook scheduleBook;
    
    // 감지할 게임 프로세스 이름들
    private final String[] gameProcesses = {"LeagueClient.exe", "Valorant.exe", "Overwatch.exe"};

    // 생성자에서 ScheduleBook(일정 데이터 저장소)을 받아옵니다.
    public GameProcessMonitorService(ScheduleBook scheduleBook) {
        this.scheduleBook = scheduleBook;
    }

    public void startMonitoring() {
        timer = new Timer(true); // 데몬 스레드로 실행 (메인 프로그램 종료 시 함께 종료됨)
        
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
        try {
            // Windows OS의 실행 중인 프로세스 목록 가져오기
            Process process = Runtime.getRuntime().exec("tasklist");
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream(), "MS949"));
            String line;
            while ((line = reader.readLine()) != null) {
                for (String game : gameProcesses) {
                    if (line.toLowerCase().contains(game.toLowerCase())) {
                        return true;
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("프로세스 검사 중 오류 발생: " + e.getMessage());
        }
        return false;
    }

    // ScheduleBook을 이용해 실제 내일 마감인 과제가 있는지 확인
    private boolean isAssignmentDueTomorrow() {
        if (scheduleBook == null) {
            return false;
        }
        
        // ScheduleBook에 구현된 메서드를 바로 활용
        List<Schedule> dueTomorrowList = scheduleBook.findDueTomorrow();
        
        // 리스트가 비어있지 않다 = 내일 마감인 과제가 1개 이상 있다
        return !dueTomorrowList.isEmpty();
    }
    
    // 모니터링 수동 종료가 필요할 때 호출
    public void stopMonitoring() {
        if (timer != null) {
            timer.cancel();
            timer = null;
        }
    }
}
