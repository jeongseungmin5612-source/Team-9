package com.onioncalendar.view;

import com.onioncalendar.model.Schedule;
import com.onioncalendar.model.ScheduleBook;
import com.onioncalendar.model.ScheduleType;
import com.onioncalendar.service.StudyGoal;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

public class ScheduleFormDialog extends JDialog {

    private String selectedType = "시험";
    private JTextField subjectField;
    
    private JTextField dateDisplayField;
    // [수정] 고정 날짜 대신 항상 '오늘 날짜'로 자동 갱신
    private LocalDate currentDateSelection = LocalDate.now();

    private JSpinner startHourSpinner;
    private JSpinner startMinSpinner;
    private JSpinner endHourSpinner;
    private JSpinner endMinSpinner;

    private JTextField memoField;
    
    private JPanel studyAllocationPanel;
    private JTextField totalReadField;  
    private JTextField totalSolveField; 
    private JSpinner studyHoursPerDaySpinner;
    private JComboBox<String> preferredTimeCombo;
    
    private JComboBox<String> periodCombo;
    private JTextField customDaysField;

    private JLabel errorLabel;
    private ScheduleBook scheduleBook;
    private Runnable refreshCallback;

    private Schedule resultSchedule;
    private Schedule editingSchedule;

    private static final Color COLOR_NAVY = new Color(44, 62, 103);
    private static final Color COLOR_BORDER = new Color(230, 233, 240);

    public ScheduleFormDialog(Window owner, ScheduleBook book, Runnable refreshCallback) {
        super(owner, "일정 등록", ModalityType.APPLICATION_MODAL);
        this.scheduleBook = book;
        this.refreshCallback = refreshCallback;
        initUI();
    }

    public ScheduleFormDialog(Window owner) {
        super(owner, "일정 등록", ModalityType.APPLICATION_MODAL);
        initUI();
    }

    public ScheduleFormDialog(Dialog owner) {
        super(owner, "일정 등록", ModalityType.APPLICATION_MODAL);
        initUI();
    }

    public Schedule showForm(Schedule schedule) {
        this.editingSchedule = schedule;
        this.resultSchedule = null;

        if (schedule != null && subjectField != null) {
            subjectField.setText(schedule.getTitle());
            if (schedule.getStart() != null) {
                currentDateSelection = schedule.getStart().toLocalDate();
            }
        } else {
            // 새 일정 작성 시 오늘 날짜로 재갱신
            currentDateSelection = LocalDate.now();
        }

        if (dateDisplayField != null) {
            dateDisplayField.setText(currentDateSelection.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")));
        }
        
        setVisible(true);
        return resultSchedule;
    }

    public StudyGoal getGoal() {
        if (!"시험".equals(selectedType)) return null;
        try {
            int totalReads = Integer.parseInt(totalReadField.getText().trim());
            int totalSolves = Integer.parseInt(totalSolveField.getText().trim());

            int periodDays = 5;
            if (periodCombo != null) {
                int comboIdx = periodCombo.getSelectedIndex();
                if (comboIdx == 0) periodDays = 3;
                else if (comboIdx == 1) periodDays = 14;
                else if (comboIdx == 2) periodDays = 21;
                else if (comboIdx == 3 && customDaysField != null) {
                    periodDays = Integer.parseInt(customDaysField.getText().trim());
                }
            }

            LocalDate examDate = currentDateSelection != null ? currentDateSelection : LocalDate.now();
            LocalDate startDate = examDate.minusDays(periodDays);

            return new StudyGoal(totalReads, totalSolves, startDate);
        } catch (Exception e) {
            return null;
        }
    }

    public int getSelectedStartHour() {
        if (preferredTimeCombo == null) return 9;
        int idx = preferredTimeCombo.getSelectedIndex();
        if (idx == 1) return 13;
        if (idx == 2) return 19;
        return 9;
    }

    public int getSelectedStudyHours() {
        if (studyHoursPerDaySpinner == null) return 3;
        return (Integer) studyHoursPerDaySpinner.getValue();
    }

    private void initUI() {
        setSize(440, 670);
        if (getOwner() != null) setLocationRelativeTo(getOwner());
        else setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        add(createDialogHeader(), BorderLayout.NORTH);
        add(createDialogForm(), BorderLayout.CENTER);
        add(createDialogFooter(), BorderLayout.SOUTH);

        updateTypeUI();
    }

    private JPanel createDialogHeader() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 12));
        panel.setBackground(COLOR_NAVY);
        JLabel titleLabel = new JLabel("일정 등록");
        titleLabel.setFont(new Font("맑은 고딕", Font.BOLD, 14));
        titleLabel.setForeground(Color.WHITE);
        panel.add(titleLabel);
        return panel;
    }

    private JPanel createDialogForm() {
        JPanel formPanel = new JPanel();
        formPanel.setLayout(new BoxLayout(formPanel, BoxLayout.Y_AXIS));
        formPanel.setBackground(Color.WHITE);
        formPanel.setBorder(new EmptyBorder(15, 20, 15, 20));

        formPanel.add(createLabel("유형"));
        formPanel.add(Box.createVerticalStrut(5));

        JPanel typeBtnPanel = new JPanel(new GridLayout(1, 3, 8, 0));
        typeBtnPanel.setOpaque(false);

        JButton taskBtn = createTypeBtn("과제");
        JButton examBtn = createTypeBtn("시험");
        JButton personalBtn = createTypeBtn("개인");

        taskBtn.addActionListener(e -> { selectedType = "과제"; updateTypeUI(); });
        examBtn.addActionListener(e -> { selectedType = "시험"; updateTypeUI(); });
        personalBtn.addActionListener(e -> { selectedType = "개인"; updateTypeUI(); });

        typeBtnPanel.add(taskBtn);
        typeBtnPanel.add(examBtn);
        typeBtnPanel.add(personalBtn);
        formPanel.add(typeBtnPanel);
        formPanel.add(Box.createVerticalStrut(10));

        formPanel.add(createLabel("과목명 / 제목"));
        formPanel.add(Box.createVerticalStrut(4));
        subjectField = createTextField("알고리즘");
        formPanel.add(subjectField);
        formPanel.add(Box.createVerticalStrut(10));

        JPanel dateTimeCard = new JPanel();
        dateTimeCard.setLayout(new BoxLayout(dateTimeCard, BoxLayout.Y_AXIS));
        dateTimeCard.setBackground(new Color(248, 250, 254));
        dateTimeCard.setBorder(new CompoundBorder(new LineBorder(COLOR_BORDER, 1, true), new EmptyBorder(10, 12, 10, 12)));

        JPanel dateRow = new JPanel(new BorderLayout(8, 0));
        dateRow.setOpaque(false);
        
        JLabel dateLbl = createLabel("날짜 선택");
        dateDisplayField = new JTextField(currentDateSelection.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")));
        dateDisplayField.setEditable(false);
        dateDisplayField.setFont(new Font("맑은 고딕", Font.BOLD, 12));
        dateDisplayField.setHorizontalAlignment(JTextField.CENTER);
        dateDisplayField.setPreferredSize(new Dimension(110, 28));

        // [수정] 깨짐 방지 텍스트 표현 적용
        JButton openPickerBtn = new JButton("달력 선택");
        openPickerBtn.setFont(new Font("맑은 고딕", Font.BOLD, 11));
        openPickerBtn.setBackground(COLOR_NAVY);
        openPickerBtn.setForeground(Color.WHITE);
        openPickerBtn.setOpaque(true);
        openPickerBtn.setContentAreaFilled(true);
        openPickerBtn.setBorderPainted(false);
        openPickerBtn.setFocusPainted(false);
        openPickerBtn.setPreferredSize(new Dimension(105, 28));
        
        openPickerBtn.addActionListener(e -> {
            DatePickerDialog picker = new DatePickerDialog(this, currentDateSelection);
            picker.setVisible(true);
            if (picker.getSelectedDate() != null) {
                currentDateSelection = picker.getSelectedDate();
                dateDisplayField.setText(currentDateSelection.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")));
            }
        });

        JPanel rightDateGroup = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        rightDateGroup.setOpaque(false);
        rightDateGroup.add(dateDisplayField);
        rightDateGroup.add(openPickerBtn);

        dateRow.add(dateLbl, BorderLayout.WEST);
        dateRow.add(rightDateGroup, BorderLayout.EAST);

        dateTimeCard.add(dateRow);
        dateTimeCard.add(Box.createVerticalStrut(8));
        dateTimeCard.add(new JSeparator());
        dateTimeCard.add(Box.createVerticalStrut(8));

        JPanel timeGrid = new JPanel(new GridLayout(1, 2, 10, 0));
        timeGrid.setOpaque(false);

        JPanel startGroup = new JPanel(new FlowLayout(FlowLayout.LEFT, 2, 0));
        startGroup.setOpaque(false);
        startGroup.add(new JLabel("시작:"));
        startHourSpinner = new JSpinner(new SpinnerNumberModel(10, 0, 23, 1));
        startMinSpinner = new JSpinner(new SpinnerNumberModel(0, 0, 55, 5));
        setCompactSpinner(startHourSpinner);
        setCompactSpinner(startMinSpinner);
        startGroup.add(startHourSpinner);
        startGroup.add(new JLabel(":"));
        startGroup.add(startMinSpinner);

        JPanel endGroup = new JPanel(new FlowLayout(FlowLayout.LEFT, 2, 0));
        endGroup.setOpaque(false);
        endGroup.add(new JLabel("종료:"));
        endHourSpinner = new JSpinner(new SpinnerNumberModel(11, 0, 23, 1));
        endMinSpinner = new JSpinner(new SpinnerNumberModel(30, 0, 55, 5));
        setCompactSpinner(endHourSpinner);
        setCompactSpinner(endMinSpinner);
        endGroup.add(endHourSpinner);
        endGroup.add(new JLabel(":"));
        endGroup.add(endMinSpinner);

        timeGrid.add(startGroup);
        timeGrid.add(endGroup);

        dateTimeCard.add(timeGrid);
        formPanel.add(dateTimeCard);
        formPanel.add(Box.createVerticalStrut(10));

        studyAllocationPanel = new JPanel();
        studyAllocationPanel.setLayout(new BoxLayout(studyAllocationPanel, BoxLayout.Y_AXIS));
        studyAllocationPanel.setOpaque(false);
        studyAllocationPanel.setBorder(BorderFactory.createTitledBorder(LineBorder.createGrayLineBorder(), "공부량 자동 할당 옵션"));

        JPanel readSolveRow = new JPanel(new GridLayout(1, 2, 8, 0));
        readSolveRow.setOpaque(false);

        JPanel readCol = new JPanel(new BorderLayout(0, 4));
        readCol.setOpaque(false);
        readCol.add(createLabel("총 회독 수 (회)"), BorderLayout.NORTH);
        totalReadField = createTextField("9");
        readCol.add(totalReadField, BorderLayout.CENTER);

        JPanel solveCol = new JPanel(new BorderLayout(0, 4));
        solveCol.setOpaque(false);
        solveCol.add(createLabel("문제풀이 횟수 (회)"), BorderLayout.NORTH);
        totalSolveField = createTextField("2");
        solveCol.add(totalSolveField, BorderLayout.CENTER);

        readSolveRow.add(readCol);
        readSolveRow.add(solveCol);
        studyAllocationPanel.add(readSolveRow);
        studyAllocationPanel.add(Box.createVerticalStrut(6));

        JPanel customTimeRow = new JPanel(new GridLayout(1, 2, 8, 0));
        customTimeRow.setOpaque(false);

        JPanel hourCol = new JPanel(new FlowLayout(FlowLayout.LEFT, 2, 0));
        hourCol.setOpaque(false);
        hourCol.add(createLabel("하루 공부:"));
        studyHoursPerDaySpinner = new JSpinner(new SpinnerNumberModel(3, 1, 8, 1));
        setCompactSpinner(studyHoursPerDaySpinner);
        hourCol.add(studyHoursPerDaySpinner);
        hourCol.add(new JLabel("시간"));

        JPanel prefCol = new JPanel(new FlowLayout(FlowLayout.LEFT, 2, 0));
        prefCol.setOpaque(false);
        prefCol.add(createLabel("선호시간:"));
        String[] prefTimes = {"아침 (09시~)", "오후 (13시~)", "저녁 (19시~)"};
        preferredTimeCombo = new JComboBox<>(prefTimes);
        preferredTimeCombo.setFont(new Font("맑은 고딕", Font.PLAIN, 10));
        prefCol.add(preferredTimeCombo);

        customTimeRow.add(hourCol);
        customTimeRow.add(prefCol);
        studyAllocationPanel.add(customTimeRow);
        studyAllocationPanel.add(Box.createVerticalStrut(6));

        studyAllocationPanel.add(createLabel("기간 설정"));
        studyAllocationPanel.add(Box.createVerticalStrut(4));

        JPanel periodRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        periodRow.setOpaque(false);

        String[] periods = {"벼락치기 (3일)", "2 주 (14일)", "3 주 (21일)", "직접 설정"};
        periodCombo = new JComboBox<>(periods);
        periodCombo.setFont(new Font("맑은 고딕", Font.PLAIN, 11));
        periodCombo.setPreferredSize(new Dimension(130, 24));

        customDaysField = new JTextField("5");
        customDaysField.setPreferredSize(new Dimension(45, 24));
        customDaysField.setFont(new Font("맑은 고딕", Font.PLAIN, 11));
        customDaysField.setHorizontalAlignment(JTextField.CENTER);
        customDaysField.setEnabled(false);

        periodCombo.addActionListener(e -> {
            boolean isCustom = (periodCombo.getSelectedIndex() == 3);
            customDaysField.setEnabled(isCustom);
        });

        periodRow.add(periodCombo);
        periodRow.add(customDaysField);
        periodRow.add(new JLabel("일 전부터 준비"));

        studyAllocationPanel.add(periodRow);
        formPanel.add(studyAllocationPanel);
        formPanel.add(Box.createVerticalStrut(10));

        formPanel.add(createLabel("메모 (선택)"));
        formPanel.add(Box.createVerticalStrut(4));
        memoField = createTextField("");
        formPanel.add(memoField);
        formPanel.add(Box.createVerticalStrut(8));

        JPanel errorPanel = new JPanel(new BorderLayout());
        errorPanel.setBackground(new Color(253, 237, 237));
        errorLabel = new JLabel(" ", JLabel.LEFT);
        errorLabel.setFont(new Font("맑은 고딕", Font.PLAIN, 10));
        errorLabel.setForeground(new Color(211, 47, 47));
        errorPanel.add(errorLabel, BorderLayout.CENTER);

        formPanel.add(errorPanel);
        return formPanel;
    }

    private void setCompactSpinner(JSpinner spinner) {
        spinner.setPreferredSize(new Dimension(42, 24));
        spinner.setFont(new Font("맑은 고딕", Font.PLAIN, 11));
    }

    private JPanel createDialogFooter() {
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        footer.setBackground(Color.WHITE);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, COLOR_BORDER));

        JButton cancelBtn = new JButton("취소");
        cancelBtn.setFont(new Font("맑은 고딕", Font.PLAIN, 12));
        cancelBtn.setPreferredSize(new Dimension(70, 32));
        cancelBtn.addActionListener(e -> {
            resultSchedule = null;
            dispose();
        });

        JButton saveBtn = new JButton("저장");
        saveBtn.setFont(new Font("맑은 고딕", Font.BOLD, 12));
        saveBtn.setBackground(COLOR_NAVY);
        saveBtn.setForeground(Color.WHITE);
        saveBtn.setOpaque(true);
        saveBtn.setContentAreaFilled(true);
        saveBtn.setBorderPainted(false);
        saveBtn.setPreferredSize(new Dimension(75, 32));
        saveBtn.addActionListener(e -> onSaveSchedule());

        footer.add(cancelBtn);
        footer.add(saveBtn);
        return footer;
    }

    private void updateTypeUI() {
        studyAllocationPanel.setVisible("시험".equals(selectedType));
        revalidate();
        repaint();
    }

    private void onSaveSchedule() {
        String subject = subjectField.getText().trim();
        if (subject.isEmpty()) {
            if (errorLabel != null) errorLabel.setText("과목명/제목을 입력하세요.");
            return;
        }

        LocalDate examDate = currentDateSelection != null ? currentDateSelection : LocalDate.now();
        int sHour = (Integer) startHourSpinner.getValue();
        int sMin = (Integer) startMinSpinner.getValue();
        int eHour = (Integer) endHourSpinner.getValue();
        int eMin = (Integer) endMinSpinner.getValue();

        LocalDateTime startDateTime = LocalDateTime.of(examDate, LocalTime.of(sHour, sMin));
        LocalDateTime endDateTime = LocalDateTime.of(examDate, LocalTime.of(eHour, eMin));

        ScheduleType typeEnum = ScheduleType.PERSONAL;
        if ("과제".equals(selectedType)) typeEnum = ScheduleType.ASSIGNMENT;
        else if ("시험".equals(selectedType)) typeEnum = ScheduleType.EXAM;
        else if ("공부".equals(selectedType)) typeEnum = ScheduleType.STUDY;

        String id = (editingSchedule != null) ? editingSchedule.getId() : UUID.randomUUID().toString();
        String examId = "시험".equals(selectedType) ? UUID.randomUUID().toString() : null;

        this.resultSchedule = new Schedule(id, typeEnum, subject, startDateTime, endDateTime, false, examId);

        if (refreshCallback != null) refreshCallback.run();
        dispose();
    }

    private JButton createTypeBtn(String text) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("맑은 고딕", Font.BOLD, 11));
        btn.setBackground(Color.WHITE);
        btn.setForeground(COLOR_NAVY);
        return btn;
    }

    private JLabel createLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(new Font("맑은 고딕", Font.BOLD, 11));
        lbl.setForeground(COLOR_NAVY);
        return lbl;
    }

    private JTextField createTextField(String text) {
        JTextField tf = new JTextField(text);
        tf.setFont(new Font("맑은 고딕", Font.PLAIN, 11));
        tf.setPreferredSize(new Dimension(200, 26));
        return tf;
    }
}