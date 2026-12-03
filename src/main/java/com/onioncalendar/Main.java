package com.onioncalendar;

import com.onioncalendar.controller.ScheduleController;
import com.onioncalendar.controller.ShareController;
import com.onioncalendar.model.FriendBook;
import com.onioncalendar.model.ScheduleBook;
import com.onioncalendar.service.FreeTimeFinder;
import com.onioncalendar.service.GameProcessMonitorService;
import com.onioncalendar.service.StartupManager;
import com.onioncalendar.service.StudyPlanner;
import com.onioncalendar.service.TrayManager;
import com.onioncalendar.util.FriendRepository;
import com.onioncalendar.util.ScheduleRepository;
import com.onioncalendar.util.ShareFileManager;
import com.onioncalendar.view.CalendarPanel;
import com.onioncalendar.view.FreeTimePanel;
import com.onioncalendar.view.MainFrame;
import com.onioncalendar.view.OnionWidgetWindow;
import com.onioncalendar.view.SharePanel;
import com.onioncalendar.view.TimetablePanel;
import com.onioncalendar.view.UiStyle;

import javax.swing.*;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Color;
import java.awt.Frame;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 앱 시작점이자 유일한 조립 장소.
 * 저장소·컨트롤러·화면을 만들고 연결한 뒤 양파 위젯, 트레이, 게임 감시를 시작한다.
 */
public class Main {
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}

        SwingUtilities.invokeLater(() -> {
            // ── 1. 데이터 ──
            Path schedulePath = Paths.get("data", "schedules.json");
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

            // ── 2. 컨트롤러 ──
            ScheduleController scheduleController =
                    new ScheduleController(scheduleBook, scheduleRepository, new StudyPlanner());
            ShareController shareController = new ShareController(
                    scheduleBook, friendBook, new ShareFileManager(), friendRepository, new FreeTimeFinder());

            // ── 3. 메인 창과 화면 ──
            MainFrame mainFrame = new MainFrame();
            CalendarPanel calendarPanel = new CalendarPanel(scheduleController);

            // 상단 [+ 일정 추가] 버튼 → 일정 등록 창
            mainFrame.getAddButton().addActionListener(e -> calendarPanel.openNewSchedule());

            // Ctrl + Z → 실제 되돌리기 (캘린더의 [되돌리기] 버튼과 같은 동작)
            KeyStroke undoKey = KeyStroke.getKeyStroke(KeyEvent.VK_Z, ActionEvent.CTRL_MASK);
            mainFrame.getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(undoKey, "UndoAction");
            mainFrame.getRootPane().getActionMap().put("UndoAction", new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    boolean undone = scheduleController.undo();
                    JOptionPane.showMessageDialog(mainFrame,
                            undone ? "이전 일정 상태로 되돌렸습니다." : "더 이상 되돌릴 작업이 없습니다.",
                            "되돌리기", JOptionPane.INFORMATION_MESSAGE);
                }
            });

            // 양파 위젯 (클릭하면 메인 창 열기)
            Runnable showMainFrame = () -> SwingUtilities.invokeLater(() -> {
                if (mainFrame.getExtendedState() == Frame.ICONIFIED) {
                    mainFrame.setExtendedState(Frame.NORMAL);
                }
                mainFrame.setVisible(true);
                mainFrame.toFront();
                mainFrame.requestFocus();
            });
            OnionWidgetWindow widget = null;
            try {
                widget = new OnionWidgetWindow(scheduleController, showMainFrame);
                widget.setVisible(true);
            } catch (Exception ignored) {}
            final OnionWidgetWindow onionWidget = widget;

            // 탭 등록 (캘린더, 시간표, 공유(+공강시간)). 설정은 상단 [설정] 버튼 팝업
            mainFrame.addPanel(MainFrame.CALENDAR, calendarPanel);
            mainFrame.addPanel(MainFrame.TIMETABLE, new TimetablePanel(scheduleController));
            FreeTimePanel freeTimePanel = new FreeTimePanel(shareController, scheduleController,
                    () -> mainFrame.showPanel(MainFrame.SHARE));
            mainFrame.addPanel(MainFrame.SHARE, new SharePanel(shareController, () -> {
                freeTimePanel.refreshFriends();
                mainFrame.showPanel(MainFrame.FREE_TIME);
            }));
            mainFrame.addPanel(MainFrame.FREE_TIME, freeTimePanel);

            // ── 4. 게임 감시 (내일 마감 과제가 있는데 게임 중이면 경고) ──
            GameProcessMonitorService monitorService = new GameProcessMonitorService(scheduleBook);
            monitorService.startMonitoring();
            boolean[] monitoring = {true};   // 설정 팝업에서 켜고 끈 상태

            // 상단 [설정] 버튼 → 작은 설정 팝업
            StartupManager startupManager = new StartupManager();
            mainFrame.getSettingsButton().addActionListener(e ->
                    showSettingsDialog(mainFrame, startupManager, onionWidget, monitorService, monitoring));

            // ── 5. 완전 종료 (저장 → 감시 중지 → 위젯·트레이 제거 → 프로세스 종료) ──
            TrayManager trayManager = new TrayManager();
            Runnable exitApp = () -> {
                scheduleController.save();
                monitorService.stopMonitoring();
                if (onionWidget != null) onionWidget.dispose();
                trayManager.removeTrayIcon();
                System.exit(0);
            };

            // 트레이 아이콘 (우클릭: 열기 / 종료)
            boolean trayOk = trayManager.showTrayIcon(createTrayIcon(), "CAMPLE 일정 관리",
                    new TrayManager.TrayCallbacks() {
                        @Override
                        public void onShowCalendar() { showMainFrame.run(); }

                        @Override
                        public void onExit() { exitApp.run(); }
                    });

            // 메인 창 X 버튼 → "창만 닫기 / 완전히 종료 / 취소" 선택
            mainFrame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
            mainFrame.addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosing(WindowEvent e) {
                    String[] options = {"창만 닫기", "완전히 종료", "취소"};
                    int choice = JOptionPane.showOptionDialog(mainFrame,
                            "<html><b>CAMPLE을 어떻게 닫을까요?</b><br><br>"
                                    + "· 창만 닫기: 양파 위젯과 트레이 아이콘은 계속 실행됩니다.<br>"
                                    + "&nbsp;&nbsp;(위젯을 클릭하거나 트레이 아이콘으로 다시 열 수 있어요)<br>"
                                    + "· 완전히 종료: 저장 후 위젯·트레이·게임 감시까지 모두 끕니다.</html>",
                            "CAMPLE 종료", JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE,
                            null, options, options[0]);
                    if (choice == 0) {
                        scheduleController.save();
                        mainFrame.setVisible(false);
                    } else if (choice == 1) {
                        exitApp.run();
                    }
                    // 취소(2)나 창 닫기(-1)는 아무것도 안 함
                }
            });

            mainFrame.showPanel(MainFrame.CALENDAR);
            mainFrame.setVisible(true);
        });
    }

    /** 설정 팝업: 체크박스가 실제로 시작 프로그램 등록/해제, 위젯 항상 위, 게임 감시 켜기/끄기를 바꾼다 */
    private static void showSettingsDialog(JFrame owner, StartupManager startupManager, OnionWidgetWindow widget,
                                           GameProcessMonitorService monitor, boolean[] monitoring) {
        JDialog dialog = new JDialog(owner, "설정", true);
        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(Color.WHITE);
        content.setBorder(BorderFactory.createEmptyBorder(20, 24, 16, 24));

        // 1. 부팅 시 자동 실행
        JCheckBox autoStartBox = settingsBox("윈도우 부팅 시 자동 실행", startupManager.isRegistered());
        autoStartBox.addActionListener(e -> {
            boolean want = autoStartBox.isSelected();
            boolean ok = want ? startupManager.register() : startupManager.unregister();
            if (!ok) {
                autoStartBox.setSelected(!want);   // 실패하면 체크 상태 되돌림
                JOptionPane.showMessageDialog(dialog, "설정을 바꾸지 못했습니다. (Windows에서만 지원)",
                        "설정 변경", JOptionPane.WARNING_MESSAGE);
            }
        });
        content.add(autoStartBox);
        content.add(settingsHint("켜면 로그인할 때 CAMPLE과 양파 위젯이 함께 켜집니다."));
        content.add(Box.createVerticalStrut(12));

        // 2. 양파 위젯 항상 위
        JCheckBox widgetTopBox = settingsBox("양파 위젯 항상 위에 표시", widget == null || widget.isAlwaysOnTop());
        widgetTopBox.setEnabled(widget != null);
        widgetTopBox.addActionListener(e -> {
            if (widget != null) widget.setAlwaysOnTop(widgetTopBox.isSelected());
        });
        content.add(widgetTopBox);
        content.add(settingsHint("끄면 다른 창 뒤로 숨을 수 있습니다."));
        content.add(Box.createVerticalStrut(12));

        // 3. 게임 감시 (강제 알림)
        JCheckBox monitorBox = settingsBox("게임 감시 (강제 알림) 켜기", monitoring[0]);
        monitorBox.addActionListener(e -> {
            if (monitorBox.isSelected()) monitor.startMonitoring();
            else monitor.stopMonitoring();
            monitoring[0] = monitorBox.isSelected();
        });
        content.add(monitorBox);
        content.add(settingsHint("내일 마감 과제가 있는데 게임을 켜면 화난 양파가 나타납니다."));
        content.add(Box.createVerticalStrut(18));

        JButton close = UiStyle.primaryButton("닫기");
        close.addActionListener(e -> dialog.dispose());
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        bottom.setOpaque(false);
        bottom.setAlignmentX(Component.LEFT_ALIGNMENT);
        bottom.add(close);
        content.add(bottom);

        dialog.setContentPane(content);
        dialog.pack();
        dialog.setResizable(false);
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
    }

    private static JCheckBox settingsBox(String text, boolean selected) {
        JCheckBox box = new JCheckBox(text, selected);
        box.setFont(UiStyle.font(14, true));
        box.setForeground(UiStyle.TEXT);
        box.setOpaque(false);
        box.setFocusPainted(false);
        box.setAlignmentX(Component.LEFT_ALIGNMENT);
        return box;
    }

    private static JLabel settingsHint(String text) {
        JLabel l = new JLabel(text);
        l.setFont(UiStyle.font(12, false));
        l.setForeground(UiStyle.MUTED);
        l.setBorder(BorderFactory.createEmptyBorder(2, 26, 0, 0));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    /** 트레이 아이콘 (주황 동그라미) */
    private static Image createTrayIcon() {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setColor(new Color(235, 165, 65));
        g2.fillOval(2, 2, 12, 12);
        g2.dispose();
        return img;
    }
}
