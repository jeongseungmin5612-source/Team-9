package com.onioncalendar.view;

import com.onioncalendar.model.Lecture;
import com.onioncalendar.model.Schedule;
import com.onioncalendar.model.ScheduleBook;
import com.onioncalendar.model.ScheduleType;
import com.onioncalendar.model.TimeBlock;
import com.onioncalendar.service.StartupManager;
import com.onioncalendar.service.TrayManager;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

public class MainCalendarApp {

    private final ScheduleBook scheduleBook;
    private final MainFrame mainFrame;
    private JPanel calendarContainer;
    private JPanel calendarGridPanel;
    private JLabel currentMonthLabel;
    private YearMonth currentYearMonth = YearMonth.of(2026, 11);

    private final StartupManager startupManager = new StartupManager();
    private final TrayManager trayManager = new TrayManager();
    private OnionWidgetWindow onionWidget;

    public MainCalendarApp(ScheduleBook book, MainFrame frame) {
        this.scheduleBook = book;
        this.mainFrame = frame;

        createMainCalendarContent();
        refreshCalendar();
        initTrayAndStartup();

        // 팀원 MainFrame의 상단 '+ 일정 추가' 버튼에 내 다이얼로그 연결
        if (mainFrame != null) {
            mainFrame.getAddButton().addActionListener(e -> {
                ScheduleFormDialog dialog = new ScheduleFormDialog(mainFrame, scheduleBook, this::refreshCalendar);
                dialog.setVisible(true);
            });
        }
    }

    public JPanel getCalendarPanel() {
        return calendarContainer;
    }

    private void initTrayAndStartup() {
        onionWidget = new OnionWidgetWindow(() -> {
            if (mainFrame != null) {
                mainFrame.setVisible(true);
                mainFrame.toFront();
            }
        });
        onionWidget.setVisible(true);

        trayManager.showTrayIcon(createFallbackIcon(), "CAMPLE 일정 관리", new TrayManager.TrayCallbacks() {
            @Override
            public void onShowCalendar() {
                SwingUtilities.invokeLater(() -> {
                    if (mainFrame != null) {
                        mainFrame.setVisible(true);
                        mainFrame.toFront();
                    }
                });
            }

            @Override
            public void onExit() {
                if (onionWidget != null) onionWidget.dispose();
                trayManager.removeTrayIcon();
                System.exit(0);
            }
        });
    }

    private Image createFallbackIcon() {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setColor(new Color(235, 165, 65));
        g2.fillOval(2, 2, 12, 12);
        g2.dispose();
        return img;
    }

    private void createMainCalendarContent() {
        calendarContainer = new JPanel(new BorderLayout(0, 10));
        calendarContainer.setOpaque(false);
        calendarContainer.setBorder(new EmptyBorder(15, 20, 15, 20));

        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setOpaque(false);

        JPanel leftNav = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        leftNav.setOpaque(false);

        JButton prevBtn = new JButton("< 이전");
        JButton nextBtn = new JButton("다음 >");
        currentMonthLabel = new JLabel("", JLabel.LEFT);
        currentMonthLabel.setFont(new Font("맑은 고딕", Font.BOLD, 20));

        prevBtn.addActionListener(e -> { currentYearMonth = currentYearMonth.minusMonths(1); refreshCalendar(); });
        nextBtn.addActionListener(e -> { currentYearMonth = currentYearMonth.plusMonths(1); refreshCalendar(); });

        leftNav.add(prevBtn);
        leftNav.add(currentMonthLabel);
        leftNav.add(nextBtn);
        headerPanel.add(leftNav, BorderLayout.WEST);

        calendarContainer.add(headerPanel, BorderLayout.NORTH);

        JPanel calendarCard = new JPanel(new BorderLayout(0, 5));
        calendarCard.setBackground(Color.WHITE);

        JPanel daysHeader = new JPanel(new GridLayout(1, 7));
        daysHeader.setPreferredSize(new Dimension(0, 30));
        String[] weekDays = {"일", "월", "화", "수", "목", "금", "토"};
        for (String day : weekDays) {
            JLabel lbl = new JLabel(day, JLabel.CENTER);
            lbl.setFont(new Font("맑은 고딕", Font.BOLD, 12));
            daysHeader.add(lbl);
        }
        calendarCard.add(daysHeader, BorderLayout.NORTH);

        calendarGridPanel = new JPanel(new GridLayout(5, 7, 1, 1));
        calendarGridPanel.setBackground(new Color(230, 233, 240));
        calendarCard.add(calendarGridPanel, BorderLayout.CENTER);

        calendarContainer.add(calendarCard, BorderLayout.CENTER);
    }

    public void refreshCalendar() {
        currentMonthLabel.setText(currentYearMonth.getYear() + "년 " + currentYearMonth.getMonthValue() + "월");
        calendarGridPanel.removeAll();

        LocalDate firstOfMonth = currentYearMonth.atDay(1);
        int dayOfWeekValue = firstOfMonth.getDayOfWeek().getValue() % 7;
        int daysInMonth = currentYearMonth.lengthOfMonth();

        for (int i = 0; i < dayOfWeekValue; i++) {
            JPanel emptyCell = new JPanel();
            emptyCell.setBackground(new Color(250, 251, 254));
            calendarGridPanel.add(emptyCell);
        }

        for (int day = 1; day <= daysInMonth; day++) {
            LocalDate date = currentYearMonth.atDay(day);
            JPanel cell = new JPanel(new BorderLayout(2, 2));
            cell.setBackground(Color.WHITE);
            cell.setBorder(new EmptyBorder(4, 5, 4, 5));

            JLabel dayNum = new JLabel(String.valueOf(day));
            dayNum.setFont(new Font("맑은 고딕", Font.BOLD, 11));
            cell.add(dayNum, BorderLayout.NORTH);

            JPanel itemListPanel = new JPanel();
            itemListPanel.setLayout(new BoxLayout(itemListPanel, BoxLayout.Y_AXIS));
            itemListPanel.setOpaque(false);

            List<TimeBlock> blocks = scheduleBook.findByDate(date);
            for (TimeBlock block : blocks) {
                JPanel badge = new JPanel(new BorderLayout()) {
                    @Override
                    protected void paintComponent(Graphics g) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        g2.setColor(new Color(224, 231, 255));
                        g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 4, 4));
                        g2.dispose();
                    }
                };
                badge.setOpaque(false);
                badge.setMaximumSize(new Dimension(155, 18));

                JLabel itemLbl = new JLabel("• " + block.getTitle());
                itemLbl.setFont(new Font("맑은 고딕", Font.PLAIN, 10));
                badge.add(itemLbl, BorderLayout.CENTER);

                itemListPanel.add(badge);
                itemListPanel.add(Box.createVerticalStrut(2));
            }

            cell.add(itemListPanel, BorderLayout.CENTER);
            calendarGridPanel.add(cell);
        }

        int totalCells = dayOfWeekValue + daysInMonth;
        int remainingCells = (totalCells > 35 ? 42 : 35) - totalCells;
        for (int i = 0; i < remainingCells; i++) {
            JPanel emptyCell = new JPanel();
            emptyCell.setBackground(new Color(250, 251, 254));
            calendarGridPanel.add(emptyCell);
        }

        calendarGridPanel.revalidate();
        calendarGridPanel.repaint();
    }
}