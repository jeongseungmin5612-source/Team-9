package com.onioncalendar.controller;

import com.onioncalendar.model.Onion;
import com.onioncalendar.model.ScheduleBook;
import com.onioncalendar.service.FreeTimeFinder;
import com.onioncalendar.service.GameProcessMonitorService;
import com.onioncalendar.service.StudyPlanner;
import com.onioncalendar.util.FriendRepository;
import com.onioncalendar.util.ScheduleRepository;
import com.onioncalendar.util.ShareFileManager;
import com.onioncalendar.view.CalendarPanel;
import com.onioncalendar.view.CharacterPetPanel;
import com.onioncalendar.view.FreeTimePanel;
import com.onioncalendar.view.MainFrame;
import com.onioncalendar.view.ProgressOnionPanel;
import com.onioncalendar.view.SharePanel;
import com.onioncalendar.view.TimetablePanel;

import javax.swing.JLabel;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.nio.file.Path;
import java.nio.file.Paths;

/** 프로그램 조립: 저장소 → 컨트롤러 → 화면. (트레이·시작 프로그램은 정승민 파트에서 연결) */
public class ScheduleApp {
    private final ScheduleController scheduleController;
    private final ShareController shareController;
    private final MainFrame frame;
    private final GameProcessMonitorService monitor;

    public ScheduleApp(Path dataDir) {
        ScheduleRepository repository = new ScheduleRepository(dataDir.resolve("schedules.json"));
        ScheduleBook book = repository.load();
        scheduleController = new ScheduleController(book, repository, new StudyPlanner());
        FriendRepository friendRepository = new FriendRepository(dataDir.resolve("friends.json"));
        shareController = new ShareController(book, friendRepository.load(), new ShareFileManager(),
                friendRepository, new FreeTimeFinder());

        frame = new MainFrame();
        CalendarPanel calendar = new CalendarPanel(scheduleController);

        // ── 양파 영역 (정승민 파트 연결): 캘린더 오른쪽에 진행도 양파 + 펫 양파 ──
        ProgressOnionPanel onionPanel = new ProgressOnionPanel();
        onionPanel.setPreferredSize(new Dimension(240, 260));
        CharacterPetPanel petPanel = new CharacterPetPanel();
        petPanel.setPreferredSize(new Dimension(240, 220));
        JPanel onionSide = new JPanel();
        onionSide.setOpaque(false);
        onionSide.setLayout(new BoxLayout(onionSide, BoxLayout.Y_AXIS));
        onionSide.setBorder(BorderFactory.createEmptyBorder(16, 0, 16, 16));
        onionSide.add(onionPanel);
        onionSide.add(petPanel);
        JPanel calendarPage = new JPanel(new BorderLayout());
        calendarPage.setOpaque(false);
        calendarPage.add(calendar, BorderLayout.CENTER);
        calendarPage.add(onionSide, BorderLayout.EAST);
        frame.addPanel(MainFrame.CALENDAR, calendarPage);

        // 일정이 바뀔 때마다 양파 상태 갱신 + 앱 켤 때 한 번
        Runnable refreshOnion = () -> {
            int progress = scheduleController.getOnionStatus().progress();
            // 일정이 없으면(NO_DATA) 진행도 0%(죽어가는 양파) 대신 100%로 보여준다 (임시: 승민과 상의)
            onionPanel.updateProgress(progress == Onion.NO_DATA ? 100 : progress);
            if (book.getSchedules().isEmpty()) {
                petPanel.setCharacterState(CharacterPetPanel.CharacterState.DEPRESSED);
            } else if (!book.findDueTomorrow().isEmpty()
                    || (progress != Onion.NO_DATA && progress < 20)) {
                petPanel.setCharacterState(CharacterPetPanel.CharacterState.URGENT);
            } else {
                petPanel.setCharacterState(CharacterPetPanel.CharacterState.NORMAL);
            }
        };
        scheduleController.addListener(refreshOnion::run);
        refreshOnion.run();

        // 내일 마감 과제가 있는데 게임 중이면 경고 (앱이 쓰는 바로 그 book을 넘김)
        monitor = new GameProcessMonitorService(book);
        monitor.startMonitoring();
        frame.addPanel(MainFrame.TIMETABLE, new TimetablePanel(scheduleController));
        FreeTimePanel freeTime = new FreeTimePanel(shareController, scheduleController,
                () -> frame.showPanel(MainFrame.SHARE));
        SharePanel share = new SharePanel(shareController, () -> {
            freeTime.refreshFriends();
            frame.showPanel(MainFrame.FREE_TIME);
        });
        frame.addPanel(MainFrame.SHARE, share);
        frame.addPanel(MainFrame.FREE_TIME, freeTime);
        frame.addPanel(MainFrame.SETTINGS, placeholder("설정 화면 (정승민 파트)"));
        frame.getAddButton().addActionListener(e -> calendar.openNewSchedule());
    }

    public ScheduleApp() { this(Paths.get("data")); }

    public void start() { showCalendar(); }

    public void showCalendar() {
        frame.showPanel(MainFrame.CALENDAR);
        frame.setVisible(true);
        frame.toFront();
    }

    public void exit() {
        monitor.stopMonitoring();
        frame.dispose();
        System.exit(0);
    }

    public ScheduleController getScheduleController() { return scheduleController; }

    public ShareController getShareController() { return shareController; }

    public MainFrame getFrame() { return frame; }

    private static JPanel placeholder(String text) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        JLabel l = new JLabel(text, JLabel.CENTER);
        l.setFont(com.onioncalendar.view.UiStyle.font(16, false));
        p.add(l, BorderLayout.CENTER);
        return p;
    }
}
