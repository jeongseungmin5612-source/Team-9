<<<<<<< HEAD
package com.onioncalendar;

import com.onioncalendar.controller.ScheduleApp;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

public class Main {
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());   // 윈도우 기본 모양
        } catch (Exception ignored) {
            // 실패하면 자바 기본 모양으로 실행
        }
        SwingUtilities.invokeLater(() -> new ScheduleApp().start());
    }
}
=======
// 앱 시작 시 (가정)
ScheduleBook myScheduleBook = new ScheduleBook(); // 팀원이 만든 데이터 저장소

// 1. 서비스 생성 (저장소 넘겨주기)
GameProcessMonitorService monitorService = new GameProcessMonitorService(myScheduleBook);

// 2. 모니터링 시작 (1분마다 돕니다)
monitorService.startMonitoring();
>>>>>>> seungmin
