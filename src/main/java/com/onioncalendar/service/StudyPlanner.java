package com.onioncalendar.service;

import com.onioncalendar.model.Schedule;
import com.onioncalendar.model.ScheduleType;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 시험 하나에 대한 공부 일정 목록을 만든다 (저장은 ScheduleController가 한다).
 */
public class StudyPlanner {

    public List<Schedule> allocate(Schedule exam, StudyGoal goal) {
        List<Schedule> out = new ArrayList<>();
        LocalDate examDay = exam.getDate();
        LocalDate from = goal.startDate().isBefore(LocalDate.now()) ? LocalDate.now() : goal.startDate();
        int days = (int) (examDay.toEpochDay() - from.toEpochDay()); // 시험 전날까지
        int total = goal.readings() + goal.solvings();
        if (days <= 0 || total <= 0) return out;

        // [수정된 부분] StudyGoal에 세팅된 시작 시간과 공부 시간 사용
        LocalTime startTime = LocalTime.of(9, 0); // 기본값 09:00 (아침)
        int studyHours = 3;                       // 기본값 3시간

        // 회차 k(0..total-1)를 날짜 floor(k * days / total)에 배정
        int k = 0;
        for (int d = 0; d < days && k < total; d++) {
            int lastExclusive = (int) Math.ceil((double) (d + 1) * total / days);
            int firstK = k;
            while (k < total && k < lastExclusive) k++;
            if (k == firstK) continue;
            LocalDate date = from.plusDays(d);
            addRange(out, exam, date, firstK, k, goal.readings(), startTime, studyHours);
        }
        return out;
    }

    /** 회차 [a, b)를 회독/문제풀이로 나눠 일정으로 만든다 */
    private void addRange(List<Schedule> out, Schedule exam, LocalDate date, int a, int b, int readings, LocalTime startTime, int studyHours) {
        int ra = a, rb = Math.min(b, readings);
        if (ra < rb) {
            out.add(study(exam, date, label(exam.getTitle(), ra + 1, rb, "회독"), startTime, studyHours));
        }
        
        int sa = Math.max(a, readings), sb = b;
        if (sa < sb) {
            // 회독과 문제풀이가 같은 날에 배정되면 문제풀이는 회독 뒤 시간으로 설정
            LocalTime solveStartTime = (ra < rb) ? startTime.plusHours(studyHours) : startTime;
            out.add(study(exam, date,
                    label(exam.getTitle() + " 문제풀이", sa - readings + 1, sb - readings, "회"),
                    solveStartTime, studyHours));
        }
    }

    private String label(String base, int from, int to, String unit) {
        return base + " " + (from == to ? from + unit : from + "~" + to + unit);
    }

    /**
     * [핵심 수정] 시작 시간(start)과 종료 시간(end)을 명확히 계산하여 Schedule 객체를 만듭니다.
     */
    private Schedule study(Schedule exam, LocalDate date, String title, LocalTime startTime, int studyHours) {
        LocalDateTime startDT = date.atTime(startTime);
        LocalDateTime endDT = startDT.plusHours(studyHours);

        Schedule s = new Schedule(ScheduleType.STUDY, title, startDT, endDT);
        s.setExamId(exam.getId());
        return s;
    }
}