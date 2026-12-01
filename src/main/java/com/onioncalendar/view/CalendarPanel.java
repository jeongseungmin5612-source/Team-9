package com.onioncalendar.view;

import com.onioncalendar.controller.ScheduleController;
import com.onioncalendar.controller.ScheduleListener;
import com.onioncalendar.model.Schedule;
import com.onioncalendar.model.ScheduleType;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CalendarPanel extends JPanel implements ScheduleListener {
    private static final int MAX_CHIPS = 3;

    private final ScheduleController controller;
    private YearMonth currentMonth = YearMonth.now();
    private final JLabel monthLabel = new JLabel();
    private final JPanel grid = new JPanel(new GridLayout(0, 7));

    public CalendarPanel(ScheduleController controller) {
        this.controller = controller;
        controller.addListener(this);
        setLayout(new BorderLayout());
        setBackground(UiStyle.BG);
        setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        JPanel card = UiStyle.card(new BorderLayout(0, 12));
        card.add(buildToolbar(), BorderLayout.NORTH);

        JPanel table = new JPanel(new BorderLayout());
        table.setOpaque(false);
        table.add(buildWeekdayHeader(), BorderLayout.NORTH);
        grid.setOpaque(false);
        grid.setBorder(BorderFactory.createMatteBorder(1, 1, 0, 0, UiStyle.BORDER));
        table.add(grid, BorderLayout.CENTER);
        card.add(table, BorderLayout.CENTER);
        add(card, BorderLayout.CENTER);

        showMonth(currentMonth);
    }

    private JPanel buildToolbar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);

        JPanel nav = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        nav.setOpaque(false);
        JButton prev = UiStyle.squareButton("◀", "이전 달");
        JButton next = UiStyle.squareButton("▶", "다음 달");
        prev.addActionListener(e -> showMonth(currentMonth.minusMonths(1)));
        next.addActionListener(e -> showMonth(currentMonth.plusMonths(1)));
        monthLabel.setFont(UiStyle.font(22, true));
        monthLabel.setForeground(UiStyle.TEXT);
        monthLabel.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 6));
        // 월 글자 칸 너비를 가장 긴 경우("2026년 12월")로 고정 → 달이 바뀌어도 화살표 위치가 안 움직임
        int labelW = monthLabel.getFontMetrics(monthLabel.getFont()).stringWidth("2026년 12월") + 16;
        monthLabel.setPreferredSize(new Dimension(labelW, 40));
        monthLabel.setHorizontalAlignment(JLabel.CENTER);
        nav.add(prev);
        nav.add(monthLabel);
        nav.add(next);
        bar.add(nav, BorderLayout.WEST);

        JPanel legend = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        legend.setOpaque(false);

        // [수정] 되돌리기 버튼 (깨짐 방지 명확한 텍스트 표기)
        JButton undoBtn = new JButton("되돌리기");
        undoBtn.setFont(UiStyle.font(12, true));
        undoBtn.setBackground(new Color(108, 117, 125));
        undoBtn.setForeground(Color.WHITE);
        undoBtn.setOpaque(true);
        undoBtn.setContentAreaFilled(true);
        undoBtn.setBorderPainted(false);
        undoBtn.setFocusPainted(false);
        undoBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        undoBtn.addActionListener(e -> {
            boolean undone = controller.undo();
            if (undone) {
                JOptionPane.showMessageDialog(this, "이전 일정 상태로 되돌렸습니다.", "되돌리기 성공", JOptionPane.INFORMATION_MESSAGE);
            } else {
                JOptionPane.showMessageDialog(this, "더 이상 되돌릴 작업이 없습니다.", "되돌리기", JOptionPane.INFORMATION_MESSAGE);
            }
        });

        // [수정] 저장 버튼
        JButton saveBtn = new JButton("저장");
        saveBtn.setFont(UiStyle.font(12, true));
        saveBtn.setBackground(new Color(40, 167, 69));
        saveBtn.setForeground(Color.WHITE);
        saveBtn.setOpaque(true);
        saveBtn.setContentAreaFilled(true);
        saveBtn.setBorderPainted(false);
        saveBtn.setFocusPainted(false);
        saveBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        saveBtn.addActionListener(e -> {
            controller.save();
            JOptionPane.showMessageDialog(this, "현재 일정 상태가 저장되었습니다.", "저장 완료", JOptionPane.INFORMATION_MESSAGE);
        });

        // 되돌리기·저장은 오른쪽 위, 범례는 아랫줄로 분리 (한 줄에 다 넣으면 11·12월에 겹침)
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        undoBtn.setPreferredSize(new Dimension(84, 32));
        saveBtn.setPreferredSize(new Dimension(64, 32));
        actions.add(undoBtn);
        actions.add(saveBtn);
        bar.add(actions, BorderLayout.EAST);
        legend.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));

        for (ScheduleType t : ScheduleType.values()) legend.add(UiStyle.legend(t));
        JLabel doneNote = new JLabel("<html><s>취소선</s> = 완료</html>");
        doneNote.setFont(UiStyle.font(12, false));
        doneNote.setForeground(new Color(0x4A5565));
        legend.add(doneNote);
        bar.add(legend, BorderLayout.SOUTH);
        return bar;
    }

    private JPanel buildWeekdayHeader() {
        JPanel row = new JPanel(new GridLayout(1, 7));
        row.setBackground(UiStyle.BG);
        row.setOpaque(true);
        row.setBorder(BorderFactory.createMatteBorder(1, 1, 0, 0, UiStyle.BORDER));
        String[] names = {"일", "월", "화", "수", "목", "금", "토"};
        for (int i = 0; i < 7; i++) {
            JLabel l = new JLabel(names[i], JLabel.CENTER);
            l.setFont(UiStyle.font(13, true));
            l.setForeground(i == 0 ? UiStyle.SUNDAY : i == 6 ? UiStyle.NAVY : UiStyle.TEXT);
            l.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 1, UiStyle.BORDER),
                    BorderFactory.createEmptyBorder(8, 0, 8, 0)));
            row.add(l);
        }
        return row;
    }

    @Override
    public void onScheduleChanged() { refresh(); }

    public void refresh() { showMonth(currentMonth); }

    public void showMonth(YearMonth month) {
        currentMonth = month;
        monthLabel.setText(month.getYear() + "년 " + month.getMonthValue() + "월");

        Map<LocalDate, List<Schedule>> byDate = new HashMap<>();
        for (YearMonth m : new YearMonth[]{month.minusMonths(1), month, month.plusMonths(1)}) {
            for (Schedule s : controller.loadMonth(m)) {
                byDate.computeIfAbsent(s.getDate(), k -> new ArrayList<>()).add(s);
            }
        }

        Comparator<Schedule> ascComparator = (s1, s2) -> {
            if (s1.getStart() != null && s2.getStart() != null) {
                return s1.getStart().compareTo(s2.getStart());
            } else if (s1.getStart() != null) {
                return -1;
            } else if (s2.getStart() != null) {
                return 1;
            }
            return s1.getTitle().compareTo(s2.getTitle());
        };

        for (List<Schedule> list : byDate.values()) {
            list.sort(ascComparator);
        }

        grid.removeAll();
        LocalDate first = month.atDay(1);
        int lead = first.getDayOfWeek().getValue() % 7;
        int cells = (lead + month.lengthOfMonth() + 6) / 7 * 7;
        LocalDate start = first.minusDays(lead);
        for (int i = 0; i < cells; i++) {
            LocalDate d = start.plusDays(i);
            grid.add(new DayCell(d, YearMonth.from(d).equals(month), byDate.getOrDefault(d, List.of())));
        }
        grid.revalidate();
        grid.repaint();
    }

    public void openDayDetail(LocalDate date) {
        Schedule picked = new DayDetailDialog(owner(), controller).showDay(date);
        if (picked != null) openScheduleDetail(picked);
    }

    public void openScheduleDetail(Schedule s) {
        new ScheduleDetailDialog(owner(), controller).showSchedule(s);
    }

    public void openNewSchedule() {
        ScheduleFormDialog form = new ScheduleFormDialog(owner());
        Schedule s = form.showForm(null);
        if (s == null) return;

        boolean ok = s.getType() == ScheduleType.EXAM
                ? controller.addExam(s, form.getGoal())
                : controller.addSchedule(s);
        if (!ok) {
            JOptionPane.showMessageDialog(this, controller.getLastError(), "저장 실패", JOptionPane.WARNING_MESSAGE);
        } else {
            showMonth(YearMonth.from(s.getDate()));
        }
    }

    private Window owner() { return SwingUtilities.getWindowAncestor(this); }

    private final class DayCell extends JPanel {
        DayCell(LocalDate date, boolean inMonth, List<Schedule> items) {
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            boolean today = date.equals(LocalDate.now());
            setBackground(today ? UiStyle.TODAY_BG : inMonth ? Color.WHITE : UiStyle.OTHER_MONTH_BG);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 1, UiStyle.BORDER),
                    BorderFactory.createEmptyBorder(5, 6, 5, 6)));
            setPreferredSize(new Dimension(120, 96));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            JLabel num = new JLabel(String.valueOf(date.getDayOfMonth()));
            num.setFont(UiStyle.font(13, today));
            DayOfWeek dow = date.getDayOfWeek();
            num.setForeground(!inMonth ? new Color(0x8A93A2)
                    : dow == DayOfWeek.SUNDAY ? UiStyle.SUNDAY
                    : dow == DayOfWeek.SATURDAY ? UiStyle.NAVY : UiStyle.TEXT);
            num.setAlignmentX(Component.LEFT_ALIGNMENT);
            add(num);
            add(Box.createVerticalStrut(3));

            for (int i = 0; i < items.size() && i < MAX_CHIPS; i++) {
                add(chip(items.get(i)));
                add(Box.createVerticalStrut(2));
            }
            if (items.size() > MAX_CHIPS) {
                JLabel more = new JLabel("+" + (items.size() - MAX_CHIPS) + "개 더");
                more.setFont(UiStyle.font(10, false));
                more.setForeground(UiStyle.MUTED);
                more.setAlignmentX(Component.LEFT_ALIGNMENT);
                add(more);
            }

            addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) { openDayDetail(date); }
            });
        }

        private JLabel chip(Schedule s) {
            Color[] c = UiStyle.typeColors(s.getType());
            String title = s.getType() == ScheduleType.EXAM && !s.getTitle().endsWith("시험")
                    ? s.getTitle() + " 시험" : s.getTitle();

            DateTimeFormatter tf = DateTimeFormatter.ofPattern("HH:mm");
            String timeRange = "";
            if (s.getStart() != null && s.getEnd() != null) {
                timeRange = " (" + s.getStart().format(tf) + "~" + s.getEnd().format(tf) + ")";
            } else if (s.getStart() != null) {
                timeRange = " (" + s.getStart().format(tf) + ")";
            }

            String displayText = "• " + title + timeRange;
            String text = escape(displayText);

            JLabel l = new JLabel(s.isDone() ? "<html><s>" + text + "</s></html>" : text);
            
            // [핵심 수정] 일정 칩 폰트 크기 10px로 축소하여 달력 칸 안에서 가독성 확보
            l.setFont(new Font("맑은 고딕", Font.PLAIN, 10));
            l.setOpaque(true);
            l.setBackground(c[0]);
            l.setForeground(c[1]);
            l.setBorder(BorderFactory.createEmptyBorder(1, 4, 1, 4));
            l.setAlignmentX(Component.LEFT_ALIGNMENT);
            l.setMaximumSize(new Dimension(Integer.MAX_VALUE, l.getPreferredSize().height));
            l.setToolTipText(displayText);
            return l;
        }
    }

    private static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}