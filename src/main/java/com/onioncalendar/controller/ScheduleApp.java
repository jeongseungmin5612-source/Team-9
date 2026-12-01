package com.onioncalendar.controller;

import com.onioncalendar.model.ScheduleBook;
import com.onioncalendar.service.FreeTimeFinder;
import com.onioncalendar.service.StudyPlanner;
import com.onioncalendar.util.FriendRepository;
import com.onioncalendar.util.ScheduleRepository;
import com.onioncalendar.util.ShareFileManager;
import com.onioncalendar.view.CalendarPanel;
import com.onioncalendar.view.FreeTimePanel;
import com.onioncalendar.view.MainFrame;
import com.onioncalendar.view.SharePanel;
import com.onioncalendar.view.TimetablePanel;

import java.nio.file.Path;
import java.nio.file.Paths;

/** 프로그램 조립: 저장소 → 컨트롤러 → 화면. (트레이·시작 프로그램은 정승민 파트에서 연결) */
public class ScheduleApp {
    private final ScheduleController scheduleController;
    private final ShareController shareController;
    private final MainFrame frame;

    public ScheduleApp(Path dataDir) {
        ScheduleRepository repository = new ScheduleRepository(dataDir.resolve("schedules.json"));
        ScheduleBook book = repository.load();
        scheduleController = new ScheduleController(book, repository, new StudyPlanner());
        FriendRepository friendRepository = new FriendRepository(dataDir.resolve("friends.json"));
        shareController = new ShareController(book, friendRepository.load(), new ShareFileManager(),
                friendRepository, new FreeTimeFinder());

        frame = new MainFrame();
        CalendarPanel calendar = new CalendarPanel(scheduleController);
        frame.addPanel(MainFrame.CALENDAR, calendar);
        frame.addPanel(MainFrame.TIMETABLE, new TimetablePanel(scheduleController));
        FreeTimePanel freeTime = new FreeTimePanel(shareController, scheduleController,
                () -> frame.showPanel(MainFrame.SHARE));
        SharePanel share = new SharePanel(shareController, () -> {
            freeTime.refreshFriends();
            frame.showPanel(MainFrame.FREE_TIME);
        });
        frame.addPanel(MainFrame.SHARE, share);
        frame.addPanel(MainFrame.FREE_TIME, freeTime);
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
        frame.dispose();
        System.exit(0);
    }

    public ScheduleController getScheduleController() { return scheduleController; }

    public ShareController getShareController() { return shareController; }

    public MainFrame getFrame() { return frame; }
}
