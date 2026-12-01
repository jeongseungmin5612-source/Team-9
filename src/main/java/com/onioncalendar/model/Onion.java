package com.onioncalendar.model;

import java.time.LocalDate;
import java.util.List;

/**
 * 진행도 계산과 양파 단계 판정. (단계 기준은 여기 한 곳에서만 정한다)
 * 그림은 view/ProgressOnionPanel이 단계에 맞춰 그린다.
 */
public class Onion {
    /** 양파 단계 수 (LV1~LV6). 진행도를 이 수만큼 같은 폭으로 나눈다 */
    public static final int STAGE_COUNT = 6;
    /** 최근 며칠을 셀지 (오늘 포함) */
    public static final int WINDOW_DAYS = 14;
    /** 셀 일정이 없을 때 calcProgress가 돌려주는 값 */
    public static final int NO_DATA = -1;

    private Onion() { }

    /**
     * 최근 14일 과제·공부 일정의 완료 비율(0~100).
     * 어제까지 일정은 모두 세고, 오늘 일정은 완료한 것만 센다. 셀 일정이 없으면 NO_DATA.
     */
    public static int calcProgress(List<Schedule> items, LocalDate today) {
        int total = 0, done = 0;
        for (Schedule s : items) {
            if (!isCounted(s, today)) continue;
            total++;
            if (s.isDone()) done++;
        }
        if (total == 0) return NO_DATA;
        return (int) Math.round(done * 100.0 / total);
    }

    /** calcProgress가 세는 일정인가 */
    public static boolean isCounted(Schedule s, LocalDate today) {
        if (s.getType() != ScheduleType.ASSIGNMENT && s.getType() != ScheduleType.STUDY) return false;
        LocalDate d = s.getDate();
        LocalDate from = today.minusDays(WINDOW_DAYS - 1);
        if (d.isBefore(from) || d.isAfter(today)) return false;
        return d.isBefore(today) || s.isDone();
    }

    /**
     * 진행도 → 단계. 0~16% LV6, 17~33% LV5, 34~49% LV4, 50~66% LV3, 67~83% LV2, 84~100% LV1.
     * NO_DATA면 DEFAULT.
     */
    public static OnionStage getStage(int progress) {
        if (progress == NO_DATA) return OnionStage.DEFAULT;
        int p = Math.max(0, Math.min(100, progress));
        int idx = Math.min(STAGE_COUNT - 1, p * STAGE_COUNT / 100);   // 0(나쁨) ~ 5(좋음)
        return OnionStage.values()[STAGE_COUNT - 1 - idx];            // LV6 ~ LV1
    }

    /** 단계별 말풍선 (문구는 양파 파트에서 바꿔도 됨) */
    public static String getBubble(OnionStage stage) {
        switch (stage) {
            case LV1: return "잘하고 있어!";
            case LV2: return "나쁘지 않네~";
            case LV3: return "슬슬 밀리는데?";
            case LV4: return "이게 스케줄이냐?";
            case LV5: return "나 좀 살려줘...";
            case LV6: return "이미 늦었어...";
            default: return "일정을 등록해라!";
        }
    }
}
