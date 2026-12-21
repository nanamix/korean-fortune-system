package com.fortune.service;

import net.time4j.PlainDate;
import net.time4j.TemporalType;
import net.time4j.calendar.EastAsianMonth;
import net.time4j.calendar.EastAsianYear;
import net.time4j.calendar.KoreanCalendar;

import java.time.LocalDate;

/**
 * 음양력 변환기 — Time4J {@link KoreanCalendar}(천문 기반, KASI 정합) 위임.
 *
 * <p>기존의 {@code plusDays(30)} 근사를 대체한다. 정적 유틸이라
 * 무인자 생성자 기반 서비스/테스트에서도 그대로 쓸 수 있다.</p>
 */
public final class LunarSolarConverter {

    private LunarSolarConverter() {}

    /**
     * 음력 → 양력.
     *
     * @param lunarYear  음력 연도
     * @param lunarMonth 음력 월 (1~12)
     * @param lunarDay   음력 일
     * @param leapMonth  윤달 여부
     * @return 양력 날짜
     */
    public static LocalDate lunarToSolar(int lunarYear, int lunarMonth, int lunarDay, boolean leapMonth) {
        EastAsianMonth month = leapMonth
                ? EastAsianMonth.valueOf(lunarMonth).withLeap()
                : EastAsianMonth.valueOf(lunarMonth);
        EastAsianYear year = EastAsianYear.forGregorian(lunarYear);
        KoreanCalendar kc = KoreanCalendar.of(year, month, lunarDay);
        return TemporalType.LOCAL_DATE.from(kc.transform(PlainDate.class));
    }

    /** 역법이 생략된 기존 요청은 양력이다. 존재하지 않는 생일은 임의로 변경하지 않는다. */
    public static LocalDate resolveBirthDate(int year, int month, int day, String calendar, Boolean leap) {
        boolean lunar = "LUNAR".equals(calendar);
        if (!lunar && ((calendar != null && !"SOLAR".equals(calendar)) || Boolean.TRUE.equals(leap))) {
            throw new IllegalArgumentException("역법과 윤달 설정을 확인하세요.");
        }
        try {
            return lunar ? lunarToSolar(year, month, day, Boolean.TRUE.equals(leap))
                    : LocalDate.of(year, month, day);
        } catch (java.time.DateTimeException | IllegalArgumentException ex) {
            throw new IllegalArgumentException("존재하지 않는 생년월일입니다.", ex);
        }
    }

    /** 양력 → 음력 (월/일/윤달). 연도는 양력 연도 근사로 별도 제공. */
    public static LunarInfo solarToLunar(LocalDate solar) {
        PlainDate p = TemporalType.LOCAL_DATE.translate(solar);
        KoreanCalendar kc = p.transform(KoreanCalendar.class);
        return new LunarInfo(
                kc.getMonth().getNumber(),
                kc.getDayOfMonth(),
                kc.getMonth().isLeap());
    }

    /** 양력→음력 결과(월/일/윤달). */
    public record LunarInfo(int month, int day, boolean leapMonth) {}
}
