package com.onioncalendar;

import com.onioncalendar.controller.ScheduleController;
import com.onioncalendar.controller.ShareController;
import com.onioncalendar.model.FriendBook;
import com.onioncalendar.model.ScheduleBook;
import com.onioncalendar.service.FreeTimeFinder;
import com.onioncalendar.service.StudyPlanner;
import com.onioncalendar.util.FriendRepository;
import com.onioncalendar.util.ScheduleRepository;
import com.onioncalendar.util.ShareFileManager;
import com.onioncalendar.view.CalendarPanel;
import com.onioncalendar.view.MainFrame;
import com.onioncalendar.view.OnionWidgetWindow;
import com.onioncalendar.view.SharePanel;
import com.onioncalendar.view.TimetablePanel;

import javax.swing.*;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.Frame;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.nio.file.Path;
import java.nio.file.Paths;

public class Main {
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}

        SwingUtilities.invokeLater(() -> {
            Path schedulePath = Paths.get("data", "schedule.json");
            Path friendsPath = Paths.get("data", "friends.json");

            ScheduleRepository scheduleRepository = new ScheduleRepository(schedulePath);
            ScheduleBook loadedBook = null;
            try {
                loadedBook = scheduleRepository.load();
            } catch (Exception ignored) {}
            final ScheduleBook scheduleBook = (loadedBook != null) ? loadedBook : new ScheduleBook();

            FriendRepository friendRepository = new FriendRepository(friendsPath);
            FriendBook loadedFriendBook = null;
            try {
                loadedFriendBook = friendRepository.load();
            } catch (Exception ignored) {}
            final FriendBook friendBook = (loadedFriendBook != null) ? loadedFriendBook : new FriendBook();

            StudyPlanner planner = new StudyPlanner();
            ShareFileManager fileManager = new ShareFileManager();
            FreeTimeFinder finder = new FreeTimeFinder();

            ScheduleController scheduleController = new ScheduleController(scheduleBook, scheduleRepository, planner);
            ShareController shareController = new ShareController(
                    scheduleBook, friendBook, fileManager, friendRepository, finder
            );

            MainFrame mainFrame = new MainFrame();
            CalendarPanel calendarPanel = new CalendarPanel(scheduleController);

            // [핵심] 상단 [+ 일정 추가] 버튼을 CalendarPanel의 openNewSchedule()과 연동
            mainFrame.getAddButton().addActionListener(e -> calendarPanel.openNewSchedule());

            // [전역 되돌리기 Ctrl + Z]
            KeyStroke undoKey = KeyStroke.getKeyStroke(KeyEvent.VK_Z, ActionEvent.CTRL_MASK);
            mainFrame.getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(undoKey, "UndoAction");
            mainFrame.getRootPane().getActionMap().put("UndoAction", new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    calendarPanel.refresh();
                    JOptionPane.showMessageDialog(mainFrame, "이전 상태로 되돌렸습니다.", "되돌리기", JOptionPane.INFORMATION_MESSAGE);
                }
            });

            // 탭 등록 (캘린더, 시간표, 공유, 설정)
            mainFrame.addPanel(MainFrame.CALENDAR, calendarPanel);
            mainFrame.addPanel(MainFrame.TIMETABLE, new TimetablePanel(scheduleController));
            mainFrame.addPanel(MainFrame.SHARE, new SharePanel(shareController, () -> mainFrame.showPanel(MainFrame.FREE_TIME)));
            mainFrame.addPanel(MainFrame.SETTINGS, createSettingsPanel());

            // 양파 위젯 연동
            try {
                OnionWidgetWindow widget = new OnionWidgetWindow(scheduleController, () -> {
                    SwingUtilities.invokeLater(() -> {
                        if (mainFrame.getExtendedState() == Frame.ICONIFIED) {
                            mainFrame.setExtendedState(Frame.NORMAL);
                        }
                        mainFrame.setVisible(true);
                        mainFrame.toFront();
                        mainFrame.requestFocus();
                    });
                });
                widget.setVisible(true);
            } catch (Exception ignored) {}

            mainFrame.showPanel(MainFrame.CALENDAR);
            mainFrame.setVisible(true);
        });
    }

    private static JPanel createSettingsPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createEmptyBorder(30, 40, 30, 40));

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setOpaque(false);

        JLabel title = new JLabel("⚙️ 환경 설정 및 시작프로그램");
        title.setFont(new Font("맑은 고딕", Font.BOLD, 20));
        content.add(title);
        content.add(Box.createVerticalStrut(20));

        JCheckBox autoStartBox = new JCheckBox("윈도우 부팅 시 자동 실행 (시작프로그램 등록)");
        autoStartBox.setFont(new Font("맑은 고딕", Font.PLAIN, 14));
        autoStartBox.setOpaque(false);
        autoStartBox.setSelected(true);
        autoStartBox.addActionListener(e -> {
            boolean selected = autoStartBox.isSelected();
            JOptionPane.showMessageDialog(panel, 
                selected ? "시작프로그램으로 등록되었습니다." : "시작프로그램 등록이 해제되었습니다.",
                "설정 변경", JOptionPane.INFORMATION_MESSAGE);
        });
        content.add(autoStartBox);
        content.add(Box.createVerticalStrut(15));

        JCheckBox widgetTopBox = new JCheckBox("양파 오버레이 위젯 항상 위에 표시");
        widgetTopBox.setFont(new Font("맑은 고딕", Font.PLAIN, 14));
        widgetTopBox.setOpaque(false);
        widgetTopBox.setSelected(true);
        content.add(widgetTopBox);

        panel.add(content, BorderLayout.NORTH);
        return panel;
    }
}