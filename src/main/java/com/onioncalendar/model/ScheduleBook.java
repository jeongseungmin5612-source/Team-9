package com.onioncalendar.model;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Stack;

public class ScheduleBook {
    private final List<TimeBlock> items = new ArrayList<>();
    private final Stack<List<TimeBlock>> history = new Stack<>();

    /** 
     * [핵심 수정] 객체 알맹이까지 완전히 새 객체로 복사하여 독립 스냅샷을 생성합니다.
     */
    public void backup() {
        List<TimeBlock> snapshot = new ArrayList<>();
        for (TimeBlock tb : items) {
            if (tb instanceof Schedule) {
                Schedule s = (Schedule) tb;
                // Schedule 객체를 복사하여 완전히 새로운 객체로 저장
                Schedule copy = new Schedule(
                    s.getId(), 
                    s.getType(), 
                    s.getTitle(), 
                    s.getStart(), 
                    s.getEnd(), 
                    s.isDone(), 
                    s.getExamId()
                );
                snapshot.add(copy);
            } else if (tb instanceof Lecture) {
                Lecture l = (Lecture) tb;
                Lecture copy = new Lecture(
                    l.getSubject(), 
                    l.getDay(), 
                    l.getStart(), 
                    l.getEnd(), 
                    l.getRoom()
                );
                snapshot.add(copy);
            }
        }
        history.push(snapshot);
    }

    /** [되돌리기] 이전 스냅샷으로 복원 */
    public boolean undo() {
        if (history.isEmpty()) {
            return false;
        }
        List<TimeBlock> previous = history.pop();
        items.clear();
        items.addAll(previous);
        return true;
    }

    public void clear() {
        items.clear();
    }

    public boolean add(TimeBlock block) {
        if (block == null) return false;
        return items.add(block);
    }

    public boolean remove(TimeBlock block) {
        return items.remove(block);
    }

    public List<Schedule> getSchedules() {
        List<Schedule> out = new ArrayList<>();
        for (TimeBlock b : items) {
            if (b instanceof Schedule) out.add((Schedule) b);
        }
        return out;
    }

    public List<Lecture> getLectures() {
        List<Lecture> out = new ArrayList<>();
        for (TimeBlock b : items) {
            if (b instanceof Lecture) out.add((Lecture) b);
        }
        return out;
    }

    public List<Schedule> findByMonth(YearMonth month) {
        List<Schedule> out = new ArrayList<>();
        for (Schedule s : getSchedules()) {
            if (s.getDate() != null && YearMonth.from(s.getDate()).equals(month)) {
                out.add(s);
            }
        }
        return out;
    }

    public List<TimeBlock> findByDate(LocalDate date) {
        List<TimeBlock> out = new ArrayList<>();
        for (TimeBlock b : items) {
            if (b instanceof Schedule && date.equals(((Schedule) b).getDate())) {
                out.add(b);
            }
        }
        return out;
    }

    public Lecture findOverlap(Lecture l) {
        if (l == null) return null;
        for (Lecture existing : getLectures()) {
            if (l.overlaps(existing)) {
                return existing;
            }
        }
        return null;
    }

    public void removeLecture(Lecture l) {
        items.remove(l);
    }

    public void removeUndoneStudy(String examId) {
        if (examId == null) return;
        items.removeIf(b -> b instanceof Schedule 
                && examId.equals(((Schedule) b).getExamId()) 
                && !((Schedule) b).isDone());
    }

    public List<Schedule> getAll() {
        return getSchedules();
    }
    // =========================================================================
    // [추가된 코드] 내일 날짜(DueDate/Date)에 해당하는 일정 목록 조회
    // =========================================================================
    public List<Schedule> findDueTomorrow() {
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        List<Schedule> result = new ArrayList<>();
        for (Schedule s : getSchedules()) {
            if (s.getDate() != null && s.getDate().equals(tomorrow)) {
                result.add(s);
            }
        }
        return result;
    }
}