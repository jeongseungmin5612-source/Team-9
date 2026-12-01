package com.onioncalendar.model;

/**
 * 양파 6단계 + 일정 없음. LV1이 가장 건강하고 LV6이 가장 상태가 나쁘다.
 * 기준은 Onion.getStage (진행도를 약 16.7%씩 6구간으로 나눔).
 */
public enum OnionStage {
    LV1("싱싱한 양파"),
    LV2("느긋한 양파"),
    LV3("아픈 양파"),
    LV4("화난 양파"),
    LV5("슬픈 양파"),
    LV6("죽어가는 양파"),
    DEFAULT("기본 양파");

    private final String label;

    OnionStage(String label) { this.label = label; }

    public String getLabel() { return label; }
}
