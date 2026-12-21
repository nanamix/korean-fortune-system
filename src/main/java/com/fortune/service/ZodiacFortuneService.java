package com.fortune.service;
import com.fortune.dto.*;
import com.fortune.enums.Zodiac;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import lombok.extern.slf4j.Slf4j;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.MonthDay;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
/**
 * 별자리 운세 서비스
 *
 * @author 하진영
 * @version 2.5.0
 * @since 2025-06-24
 */
@Slf4j
@Service
public class ZodiacFortuneService {
    private final WesternAstrologyService westernAstrologyService;

    public ZodiacFortuneService() {
        this(new WesternAstrologyService());
    }

    @Autowired
    public ZodiacFortuneService(WesternAstrologyService westernAstrologyService) {
        this.westernAstrologyService = westernAstrologyService;
    }

    /**
     * 별자리 날짜 범위
     */
    private static final Map<Zodiac, List<MonthDay>> ZODIAC_DATES = new HashMap<>();
    /**
     * 별자리별 운세 문구
     */
    private static final Map<Zodiac, Map<String, String>> ZODIAC_FORTUNES = new HashMap<>();
    /**
     * 별자리 궁합
     */
    private static final Map<Zodiac, List<Zodiac>> ZODIAC_COMPATIBILITY = new HashMap<>();
    /**
     * 별자리별 성격 특성
     */
    private static final Map<Zodiac, String> ZODIAC_PERSONALITIES = new HashMap<>();
    /**
     * 별자리별 행운의 색깔
     */
    private static final Map<Zodiac, String> ZODIAC_LUCKY_COLORS = new HashMap<>();
    /**
     * 별자리별 행운의 보석
     */
    private static final Map<Zodiac, String> ZODIAC_LUCKY_STONES = new HashMap<>();
    /**
     * 정적 초기화 메서드들
     */
    static {
        initializeZodiacDates();
        initializeZodiacFortunes();
        initializeZodiacCompatibility();
        initializeZodiacPersonalities();
        initializeZodiacLuckyColors();
        initializeZodiacLuckyStones();
    }
    /**
     * 별자리 운세 계산
     * SQL: SELECT * FROM zodiac_fortunes;
     * @param birthDate 생년월일
     * @param targetDate 대상 날짜
     * @return 별자리 운세 결과
     */
    public ZodiacFortuneResult calculateZodiacFortune(LocalDate birthDate, LocalDate targetDate) {
        return calculateZodiacFortune(ZodiacRequest.builder()
                .birthDate(birthDate)
                .targetDate(targetDate)
                .build());
    }

    public ZodiacFortuneResult calculateZodiacFortune(ZodiacRequest request) {
        LocalDate birthDate = solarBirthDate(request);
        LocalDate targetDate = request.getTargetDate();
        log.info("⭐ 개인화 별자리 운세 계산 시작");
        try {
            WesternAstrologyService.Analysis astrology =
                    westernAstrologyService.analyze(request, birthDate);
            Zodiac zodiac = astrology.profile().getSunSign();
            /* 2. 오늘의 운세 계산 */
            ZodiacDailyFortune dailyFortune =
                    calculateDetailedDailyFortune(zodiac, targetDate, astrology);
            /* 3. 주간 운세 계산 */
            ZodiacWeeklyFortune weeklyFortune =
                    calculateWeeklyFortune(request, birthDate, targetDate, dailyFortune, astrology);
            /* 4. 월별 운세 계산 */
            ZodiacMonthlyFortune monthlyFortune =
                    calculateMonthlyFortune(zodiac, targetDate, astrology);
            /* 5. 연간 운세 계산 */
            ZodiacAnnualFortune annualFortune =
                    calculateAnnualFortune(request, birthDate, targetDate.getYear());
            /* 6. 궁합 별자리 조회 */
            List<Zodiac> compatibleZodiacs = ZODIAC_COMPATIBILITY.getOrDefault(zodiac, new ArrayList<>());
            /* 7. 행운의 숫자 생성 */
            List<Integer> luckyNumbers = generateLuckyNumbers(birthDate);
            /* 별자리 운세 결과 생성 */
            ZodiacFortuneResult result = ZodiacFortuneResult.builder()
                    .zodiac(zodiac)
                    .zodiacKoreanName(zodiac.getKoreanName())
                    .targetDate(targetDate)
                    .todayFortune(dailyFortune)
                    .weeklyFortune(weeklyFortune)
                    .monthlyFortune(monthlyFortune)
                    .annualFortune(annualFortune)
                    .compatibleZodiacs(compatibleZodiacs)
                    .luckyNumbers(luckyNumbers)
                    .luckyColor(ZODIAC_LUCKY_COLORS.getOrDefault(zodiac, "흰색"))
                    .luckyStone(ZODIAC_LUCKY_STONES.getOrDefault(zodiac, "수정"))
                    .personality(expandPersonality(zodiac)
                            + " " + astrology.profile().getSummary())
                    .astrologyProfile(astrology.profile())
                    .majorTransits(astrology.transits())
                    .transitSummary(astrology.transitSummary())
                    .build();
            /* 별자리 운세 결과 반환 */
            log.info("✅ 별자리 운세 계산 완료");
            return result;
        } catch (Exception e) {
            log.error("❌ 별자리 운세 계산 중 오류 발생: cause={}", e.getClass().getSimpleName());
            throw new RuntimeException("별자리 운세 계산 중 오류가 발생했습니다: " + e.getMessage(), e);
        }
    }

    private LocalDate solarBirthDate(ZodiacRequest request) {
        if (request == null || !request.isBirthDateValid() || request.getTargetDate() == null) {
            throw new IllegalArgumentException("출생일자와 대상일자를 확인하세요.");
        }
        ZodiacRequest.LunarBirthDate lunar = request.getLunarBirthDate();
        if (lunar != null) {
            return LunarSolarConverter.resolveBirthDate(lunar.year(), lunar.month(), lunar.day(),
                    request.getCalendarType(), request.getLeapMonth());
        }
        LocalDate date = request.getBirthDate();
        return LunarSolarConverter.resolveBirthDate(date.getYear(), date.getMonthValue(), date.getDayOfMonth(),
                request.getCalendarType(), request.getLeapMonth());
    }

    /**
     * 별자리 판정
     * SQL: SELECT * FROM zodiac_fortunes;
     * @param birthDate 생년월일
     * @return 별자리
     */
    private Zodiac determineZodiac(LocalDate birthDate) {
        /* null 체크 */
        if (birthDate == null) {
            throw new IllegalArgumentException("생년월일이 null입니다.");
        }
        /* 생년월일 월일 변환 */
        MonthDay birthMonthDay = MonthDay.from(birthDate);
        /* 별자리 판정 */
        for (Map.Entry<Zodiac, List<MonthDay>> entry : ZODIAC_DATES.entrySet()) {
            /* 별자리 날짜 범위 조회 */
            List<MonthDay> dateRange = entry.getValue();
            /* 날짜 범위 시작일 */
            MonthDay startDate = dateRange.get(0);
            /* 날짜 범위 종료일 */
            MonthDay endDate = dateRange.get(1);
            /* 날짜 범위 확인 */
            if (isWithinRange(birthMonthDay, startDate, endDate)) {
                return entry.getKey();
            }
        }
        return Zodiac.ARIES; // 기본값
    }
    /**
     * 날짜 범위 확인
     * SQL: SELECT * FROM zodiac_fortunes;
     * @param target 대상 날짜
     * @param start 날짜 범위 시작일
     * @param end 날짜 범위 종료일
     * @return 날짜 범위 확인 여부
     */
    private boolean isWithinRange(MonthDay target, MonthDay start, MonthDay end) {
        /* 날짜 범위 확인 */
        if (start.compareTo(end) <= 0) {
            /* 날짜 범위 시작일이 종료일보다 작거나 같은 경우 */
            return target.compareTo(start) >= 0 && target.compareTo(end) <= 0;
        } else {
            /* 날짜 범위 시작일이 종료일보다 큰 경우 */
            return target.compareTo(start) >= 0 || target.compareTo(end) <= 0;
        }
    }
    /**
     * 일일 운세 계산
     * SQL: SELECT * FROM zodiac_fortunes;
     * @param zodiac 별자리
     * @param targetDate 대상 날짜
     * @return 일일 운세 결과
     */
    private ZodiacDailyFortune calculateDetailedDailyFortune(
            Zodiac zodiac,
            LocalDate targetDate,
            WesternAstrologyService.Analysis astrology) {
        ScoreComponents love = calculateDailyScore(astrology, targetDate, 0);
        ScoreComponents career = calculateDailyScore(astrology, targetDate, 1);
        ScoreComponents health = calculateDailyScore(astrology, targetDate, 2);
        ScoreComponents money = calculateDailyScore(astrology, targetDate, 3);
        int loveScore = love.score();
        int careerScore = career.score();
        int healthScore = health.score();
        int moneyScore = money.score();
        int overallScore = Math.round((loveScore + careerScore + healthScore + moneyScore) / 4.0f);
        /* 상세 메시지 생성 */
        String loveMessage = generateDetailedMessage(zodiac, "love", loveScore);
        /* 직장 메시지 생성 */
        String careerMessage = generateDetailedMessage(zodiac, "career", careerScore);
        /* 건강 메시지 생성 */
        String healthMessage = generateDetailedMessage(zodiac, "health", healthScore);
        /* 금전 메시지 생성 */
        String moneyMessage = generateDetailedMessage(zodiac, "money", moneyScore);
        String overall = generateDailyOverview(
                zodiac, loveScore, careerScore, healthScore, moneyScore)
                + " 오늘의 주요 점성술 흐름은 " + astrology.transitSummary();
        return ZodiacDailyFortune.builder()
                .overallMessage(overall)
                .overallScore(overallScore)
                .scoreBasis(dailyScoreBasis(
                        love, career, health, money, overallScore,
                        loveScore, careerScore, healthScore, moneyScore))
                .loveScore(loveScore)
                .loveMessage(loveMessage)
                .careerScore(careerScore)
                .careerMessage(careerMessage)
                .healthScore(healthScore)
                .healthMessage(healthMessage)
                .moneyScore(moneyScore)
                .moneyMessage(moneyMessage)
                .build();
    }

    private ZodiacAnnualFortune calculateAnnualFortune(
            ZodiacRequest request,
            LocalDate birthDate,
            int targetYear) {
        List<ZodiacAnnualMonth> months = new ArrayList<>();
        for (int month = 1; month <= 12; month++) {
            LocalDate representativeDate = LocalDate.of(targetYear, month, 15);
            WesternAstrologyService.Analysis analysis =
                    westernAstrologyService.analyze(requestForDate(request, representativeDate), birthDate);
            ZodiacMonthlyFortune monthly =
                    calculateMonthlyFortune(analysis.profile().getSunSign(), representativeDate, analysis);
            months.add(ZodiacAnnualMonth.builder()
                    .month(month)
                    .overallScore(monthly.getOverallScore())
                    .theme(monthly.getTheme())
                    .summary(monthly.getDetailedMessage())
                    .opportunity(monthly.getOpportunity())
                    .caution(monthly.getCaution())
                    .build());
        }

        ZodiacAnnualMonth best = months.stream()
                .max(Comparator.comparingInt(ZodiacAnnualMonth::getOverallScore))
                .orElseThrow();
        ZodiacAnnualMonth caution = months.stream()
                .min(Comparator.comparingInt(ZodiacAnnualMonth::getOverallScore))
                .orElseThrow();
        int annualScore = (int) Math.round(months.stream()
                .mapToInt(ZodiacAnnualMonth::getOverallScore)
                .average()
                .orElse(0));

        return ZodiacAnnualFortune.builder()
                .year(targetYear)
                .overallScore(annualScore)
                .scoreBasis("문화·오락용 결정론적 연간 점수입니다. " + targetYear
                        + "년 각 월 15일을 대표일로 삼아 월간 점수와 동일한 출생 차트·transit·"
                        + "연월 날짜 리듬 산식을 적용한 뒤, 12개월 점수의 산술평균을 반올림해 "
                        + annualScore + "점으로 계산했습니다. 같은 출생정보와 대상 연도에는 "
                        + "항상 같은 결과가 나오며 실제 사건의 발생 가능성을 예측하지 않습니다.")
                .overview(targetYear + "년의 12개월 평균은 " + annualScore + "점입니다. "
                        + best.getMonth() + "월은 " + best.getTheme()
                        + " 흐름을 활용하기 좋고, " + caution.getMonth()
                        + "월은 속도보다 점검과 조정을 우선하는 편이 좋습니다. "
                        + "월별 점수는 결과의 좋고 나쁨을 확정하는 등급이 아니라 계획의 강약과 "
                        + "확인 시점을 정하기 위한 문화적 참고값으로 활용하세요.")
                .bestMonth(best.getMonth())
                .bestMonthReason(best.getTheme() + ": " + best.getOpportunity())
                .cautionMonth(caution.getMonth())
                .caution(caution.getTheme() + ": " + caution.getCaution())
                .months(months)
                .build();
    }

    private ZodiacWeeklyFortune calculateWeeklyFortune(
            ZodiacRequest request,
            LocalDate birthDate,
            LocalDate targetDate,
            ZodiacDailyFortune targetDaily,
            WesternAstrologyService.Analysis targetAstrology) {
        LocalDate startDate = targetDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate endDate = startDate.plusDays(6);
        List<ZodiacWeeklyDay> days = new ArrayList<>();
        List<ZodiacDailyFortune> dailyFortunes = new ArrayList<>();

        for (int offset = 0; offset < 7; offset++) {
            LocalDate date = startDate.plusDays(offset);
            WesternAstrologyService.Analysis dayAstrology = date.equals(targetDate)
                    ? targetAstrology
                    : westernAstrologyService.analyze(requestForDate(request, date), birthDate);
            ZodiacDailyFortune daily = date.equals(targetDate)
                    ? targetDaily
                    : calculateDetailedDailyFortune(
                            dayAstrology.profile().getSunSign(), date, dayAstrology);
            dailyFortunes.add(daily);
            days.add(ZodiacWeeklyDay.builder()
                    .date(date)
                    .overallScore(daily.getOverallScore())
                    .headline(weeklyDayHeadline(daily))
                    .transitSummary(dayAstrology.transitSummary())
                    .build());
        }

        int weeklyScore = Math.round((float) dailyFortunes.stream()
                .mapToInt(ZodiacDailyFortune::getOverallScore)
                .average()
                .orElse(0));
        ZodiacWeeklyDay bestDay = Collections.max(
                days, Comparator.comparingInt(ZodiacWeeklyDay::getOverallScore));
        ZodiacWeeklyDay cautiousDay = Collections.min(
                days, Comparator.comparingInt(ZodiacWeeklyDay::getOverallScore));
        String overview = "이번 주의 평균은 " + weeklyScore + "점으로 "
                + scoreLabel(weeklyScore) + "입니다. "
                + bestDay.getDate() + "(" + bestDay.getOverallScore()
                + "점)은 중요한 일에 추진력을 쓰기 좋고, "
                + cautiousDay.getDate() + "(" + cautiousDay.getOverallScore()
                + "점)은 일정을 넉넉히 잡고 확인 절차를 강화하는 편이 좋습니다. "
                + "하루 점수의 높고 낮음을 결과의 보장으로 받아들이기보다, "
                + "집중할 날과 회복할 날을 배치하는 주간 계획의 참고값으로 활용하세요.";
        return ZodiacWeeklyFortune.builder()
                .startDate(startDate)
                .endDate(endDate)
                .overallScore(weeklyScore)
                .scoreBasis("문화·오락용 결정론적 점수입니다. 월요일부터 일요일까지 각 날짜의 "
                        + "관계·일·건강·재정 점수를 같은 일일 점성술 산식으로 계산하고, "
                        + "7일 종합 점수의 산술평균을 반올림해 " + weeklyScore
                        + "점으로 표시합니다. 출생 차트, 날짜별 transit와 날짜 리듬을 사용하므로 "
                        + "같은 출생정보와 기준 주에는 항상 같은 결과가 나옵니다.")
                .overview(overview)
                .bestDate(bestDay.getDate())
                .bestDayReason(bestDay.getHeadline())
                .caution(cautiousDay.getDate() + "에는 " + cautiousDay.getHeadline()
                        + " 중요한 결정은 최신 조건과 일정 여유를 확인한 뒤 진행하세요.")
                .days(List.copyOf(days))
                .build();
    }

    private ZodiacRequest requestForDate(ZodiacRequest request, LocalDate targetDate) {
        return ZodiacRequest.builder()
                .birthDate(request.getBirthDate())
                .lunarBirthDate(request.getLunarBirthDate())
                .targetDate(targetDate)
                .birthTime(request.getBirthTime())
                .birthLatitude(request.getBirthLatitude())
                .birthLongitude(request.getBirthLongitude())
                .timeZone(request.getTimeZone())
                .calendarType(request.getCalendarType())
                .leapMonth(request.getLeapMonth())
                .build();
    }

    private String weeklyDayHeadline(ZodiacDailyFortune daily) {
        Map<String, Integer> scores = new LinkedHashMap<>();
        scores.put("관계", daily.getLoveScore());
        scores.put("일·성취", daily.getCareerScore());
        scores.put("건강·생활", daily.getHealthScore());
        scores.put("재정", daily.getMoneyScore());
        Map.Entry<String, Integer> strongest = Collections.max(
                scores.entrySet(), Map.Entry.comparingByValue());
        Map.Entry<String, Integer> weakest = Collections.min(
                scores.entrySet(), Map.Entry.comparingByValue());
        return strongest.getKey() + " 영역의 강점을 활용하고 " + weakest.getKey()
                + " 영역은 확인과 여유를 우선하세요.";
    }
    /**
     * 문화·오락용 결정론적 점수 생성.
     *
     * <p>중립 기준점(60점)에 출생 차트의 태양궁 원소·양상과 대상일 행성 각을
     * 가감한다. 같은 입력은 항상 같은 결과를 반환한다.</p>
     *
     * @param astrology 출생 차트와 대상일 transit
     * @param targetDate 대상 날짜
     * @param categoryIndex 관계0·일1·건강2·재정3
     * @return 점수와 실제 가감 요소
     */
    private ScoreComponents calculateDailyScore(
            WesternAstrologyService.Analysis astrology,
            LocalDate targetDate,
            int categoryIndex) {
        int natalAdjustment = astrology.natalAdjustments()[categoryIndex];
        int transitAdjustment = astrology.transitAdjustments()[categoryIndex];
        int seasonalAdjustment = Math.floorMod(
                targetDate.getDayOfYear()
                        + astrology.profile().getSunSign().ordinal() * 3
                        + categoryIndex * 5,
                9) - 4;
        return new ScoreComponents(
                clampScore(60 + natalAdjustment + transitAdjustment + seasonalAdjustment),
                natalAdjustment,
                transitAdjustment,
                seasonalAdjustment);
    }

    private String dailyScoreBasis(
            ScoreComponents love, ScoreComponents career,
            ScoreComponents health, ScoreComponents money,
            int overallScore, int loveScore, int careerScore,
            int healthScore, int moneyScore) {
        return "문화·오락용 결정론적 점수입니다. 각 분야는 중립 기준 60점에서 "
                + "출생 태양궁의 원소·양상 조정값, 대상일 태양·달과 출생 태양·달·상승궁의 "
                + "주요 각 조정값, 대상 날짜 기반 리듬(-4~+4)을 더한 뒤 "
                + "0~100점으로 보정합니다. transit는 합·육합·사각·삼합·충과 orb를 사용하며, "
                + "상승궁은 출생 시각·위치가 있을 때만 반영합니다. "
                + "실제 가감은 관계 " + componentsText(love)
                + ", 일·성취 " + componentsText(career)
                + ", 건강 " + componentsText(health)
                + ", 재정 " + componentsText(money) + "입니다. "
                + "오늘의 평균은 (" + loveScore + " + " + careerScore + " + "
                + healthScore + " + " + moneyScore + ") ÷ 4를 반올림한 "
                + overallScore + "점입니다.";
    }

    private String componentsText(ScoreComponents components) {
        return "(출생 차트 " + signed(components.natalAdjustment())
                + ", transit " + signed(components.transitAdjustment())
                + ", 날짜 리듬 " + signed(components.seasonalAdjustment()) + ")";
    }

    private int clampScore(int score) {
        return Math.max(0, Math.min(100, score));
    }

    private String signed(int value) {
        return value >= 0 ? "+" + value : Integer.toString(value);
    }

    private record ScoreComponents(
            int score,
            int natalAdjustment,
            int transitAdjustment,
            int seasonalAdjustment) {
    }
    /**
     * 상세 메시지 생성
     * SQL: SELECT * FROM zodiac_fortunes;
     * @param zodiac 별자리
     * @param category 카테고리
     * @param score 점수
     * @return 상세 메시지
     */
    private String generateDetailedMessage(Zodiac zodiac, String category, int score) {
        String interpretation = switch (category) {
            case "love" -> loveMessage(score);
            case "career" -> careerMessage(score);
            case "health" -> healthMessage(score);
            case "money" -> moneyMessage(score);
            default -> "오늘의 흐름을 차분히 살피고 중요한 일은 한 번 더 점검하세요.";
        };
        return interpretation + " " + categoryFollowThrough(category, score);
    }

    private String generateDailyOverview(Zodiac zodiac, int love, int career, int health, int money) {
        Map<String, Integer> scores = new LinkedHashMap<>();
        scores.put("관계", love);
        scores.put("일과 성취", career);
        scores.put("건강", health);
        scores.put("재정", money);
        Map.Entry<String, Integer> strongest = Collections.max(scores.entrySet(), Map.Entry.comparingByValue());
        Map.Entry<String, Integer> weakest = Collections.min(scores.entrySet(), Map.Entry.comparingByValue());
        int average = Math.round((love + career + health + money) / 4.0f);
        return zodiac.getKoreanName() + "의 오늘 종합 흐름은 " + scoreLabel(average) + "입니다. "
                + strongest.getKey() + " 영역(" + strongest.getValue() + "점)은 적극적으로 활용하고, "
                + weakest.getKey() + " 영역(" + weakest.getValue() + "점)은 속도를 조절하며 확인하세요. "
                + "점수가 높은 분야의 여유를 낮은 분야의 보완에 나누어 쓰면 하루 전체의 균형을 지키기 쉽습니다. "
                + "오전에는 오늘 반드시 끝낼 일 한 가지를 정하고, 중요한 대화·결제·일정 변경은 현재 정보와 조건을 다시 확인한 뒤 진행하세요. "
                + "저녁에는 예상과 실제가 달랐던 지점을 짧게 기록해 다음 선택의 근거로 남기는 것이 좋습니다.";
    }

    private String categoryFollowThrough(String category, int score) {
        String checkPoint = switch (category) {
            case "love" -> "상대의 반응을 미리 단정하지 말고, 원하는 바와 감정을 구분해 짧고 구체적인 말로 확인하세요. 관계의 평가는 한 번의 대화보다 약속을 지키는 반복 행동을 기준으로 보는 편이 안전합니다.";
            case "career" -> "착수 전 완료 조건과 담당자를 확인하고, 중간 결과를 공유해 방향이 어긋나는 일을 줄이세요. 성과뿐 아니라 결정 근거와 남은 위험도 함께 기록하면 협업과 다음 판단에 도움이 됩니다.";
            case "health" -> "수면·식사·수분·활동량 가운데 오늘 지킬 수 있는 한 가지를 정해 실제 행동으로 옮기세요. 통증이나 불편이 계속되면 운세 문구로 판단하지 말고 의료 전문가의 진료를 우선해야 합니다.";
            case "money" -> "지출이나 투자 판단은 필요성, 총비용, 해지 조건, 감당 가능한 손실을 차례로 확인하세요. 큰 금액일수록 당일 결정을 피하고 객관적인 자료나 자격 있는 전문가의 의견을 함께 검토하는 편이 좋습니다.";
            default -> "결과를 단정하기보다 현재 조건을 확인하고, 작게 실행한 뒤 실제 반응에 따라 다음 단계를 조정하세요.";
        };
        String pace = score >= 70
                ? "흐름이 좋을수록 범위를 무리하게 넓히지 말고 가장 중요한 한 가지에 집중하면 강점을 오래 유지할 수 있습니다."
                : score >= 50
                ? "큰 변화보다 작고 되돌릴 수 있는 선택부터 실행하고, 중간 점검을 통해 속도를 조정하세요."
                : "불확실성이 큰 선택은 보류하고 일정과 자원에 여유를 두어 회복과 재검토의 기회를 확보하세요.";
        return checkPoint + " " + pace;
    }

    private String scoreLabel(int score) {
        if (score >= 80) return "매우 활발한 편";
        if (score >= 65) return "안정적으로 상승하는 편";
        if (score >= 50) return "균형을 유지하는 편";
        if (score >= 35) return "신중한 조율이 필요한 편";
        return "회복과 정비가 우선인 편";
    }

    private String loveMessage(int score) {
        if (score >= 80) return "마음을 표현했을 때 긍정적인 반응을 얻기 좋은 날입니다. 새로운 만남은 먼저 가볍게 대화를 열고, 가까운 관계에서는 고마움을 구체적으로 전해 보세요.";
        if (score >= 65) return "관계의 온도가 안정적으로 올라갑니다. 상대의 말을 끝까지 듣고 작은 약속을 지키는 태도가 신뢰를 더 단단하게 만듭니다.";
        if (score >= 50) return "큰 변화보다는 편안한 소통에 어울리는 날입니다. 결론을 서두르지 말고 서로의 기대를 확인하면 불필요한 오해를 줄일 수 있습니다.";
        if (score >= 35) return "말의 의도와 전달 방식이 다르게 받아들여질 수 있습니다. 감정적인 답변은 잠시 미루고 사실과 느낌을 나누어 표현하세요.";
        return "관계에서 거리와 휴식이 필요한 흐름입니다. 상대를 단정하기보다 자신의 감정을 먼저 정리하고 중요한 대화는 컨디션이 나아진 뒤 진행하세요.";
    }

    private String careerMessage(int score) {
        if (score >= 80) return "주도권을 잡고 성과를 보여주기 좋은 날입니다. 핵심 과제를 먼저 마무리하고 결과와 근거를 함께 공유하면 평가와 협업 모두에 유리합니다.";
        if (score >= 65) return "계획한 업무가 안정적으로 진전됩니다. 오전에는 집중 과제를, 오후에는 협의와 피드백을 배치하면 흐름을 효율적으로 사용할 수 있습니다.";
        if (score >= 50) return "새 일을 벌이기보다 진행 중인 업무의 완성도를 높이기 좋습니다. 우선순위와 마감 조건을 다시 확인해 작은 누락을 막으세요.";
        if (score >= 35) return "일정 충돌이나 의사소통 지연이 생길 수 있습니다. 구두 합의는 문서로 남기고 의존 작업의 담당자와 완료 시점을 명확히 하세요.";
        return "무리한 확장보다 리스크를 줄이는 데 집중할 날입니다. 중요한 배포·계약·결재는 체크리스트와 동료 검토를 거쳐 진행하세요.";
    }

    private String healthMessage(int score) {
        if (score >= 80) return "활력과 회복력이 좋은 편입니다. 적당한 유산소 운동이나 야외 활동으로 기운을 순환하되 과도한 운동으로 피로를 남기지는 마세요.";
        if (score >= 65) return "전반적인 컨디션은 안정적입니다. 수분 섭취와 규칙적인 식사, 짧은 스트레칭을 유지하면 집중력도 오래 이어집니다.";
        if (score >= 50) return "컨디션의 기복을 관리하는 것이 중요합니다. 긴 작업 사이에 눈과 어깨를 쉬고 늦은 카페인과 야식을 줄여 수면의 질을 지키세요.";
        if (score >= 35) return "피로가 평소보다 쉽게 누적될 수 있습니다. 강도 높은 운동보다 가벼운 걷기와 충분한 수면을 우선하고 몸의 신호를 무시하지 마세요.";
        return "회복을 최우선으로 둘 날입니다. 무리한 일정은 줄이고 불편한 증상이 지속되면 운세 해석이 아닌 의료 전문가의 진료를 받으세요.";
    }

    private String moneyMessage(int score) {
        if (score >= 80) return "수입·협상·절약 기회를 발견하기 좋은 날입니다. 다만 기대감만으로 결정하지 말고 비용, 수익, 위험 조건을 숫자로 비교한 뒤 실행하세요.";
        if (score >= 65) return "재정 흐름이 비교적 안정적입니다. 정기 지출을 점검하고 남는 자금을 목적별로 나누면 안정성과 성취감을 함께 높일 수 있습니다.";
        if (score >= 50) return "수익 확대보다 지출 균형에 집중하기 좋습니다. 즉흥 구매는 하루 보류하고 구독·수수료처럼 반복되는 비용을 점검하세요.";
        if (score >= 35) return "예상하지 못한 지출이나 조건 변경에 유의하세요. 대출·투자·고액 구매는 총비용과 해지 조건을 확인하고 여유 자금을 보존하세요.";
        return "재정 방어가 우선인 날입니다. 충동적인 투자와 보증은 피하고 중요한 금융 판단은 객관적인 자료와 자격 있는 전문가의 조언을 함께 확인하세요.";
    }
    /**
     * 월별 운세 계산
     * 
     * @param zodiac 별자리
     * @param targetDate 대상 날짜
     * @return 월별 운세 결과
     */
    private ZodiacMonthlyFortune calculateMonthlyFortune(
            Zodiac zodiac,
            LocalDate targetDate,
            WesternAstrologyService.Analysis astrology) {
        int month = targetDate.getMonthValue();
        int natalMonthAdjustment = Math.round(Arrays.stream(
                astrology.natalAdjustments()).sum() / 4.0f);
        int transitMonthAdjustment = Math.round(Arrays.stream(
                astrology.transitAdjustments()).sum() / 4.0f);
        int seasonalAdjustment = Math.floorMod(
                targetDate.getYear() + month * 3 + zodiac.ordinal(), 11) - 5;
        int overallScore = clampScore(
                60 + natalMonthAdjustment + transitMonthAdjustment + seasonalAdjustment);
        String theme = generateMonthlyTheme(zodiac, month);
        String detailedMessage = generateMonthlyMessage(zodiac, month, overallScore);
        String caution = generateCaution(overallScore);
        String opportunity = generateOpportunity(overallScore);
        return ZodiacMonthlyFortune.builder()
                .month(month)
                .overallScore(overallScore)
                .scoreBasis("문화·오락용 결정론적 점수입니다. 중립 기준 60점에 "
                        + "출생 차트 평균 " + signed(natalMonthAdjustment) + "점, 대상일 transit 평균 "
                        + signed(transitMonthAdjustment) + "점, 대상 연월 기반 날짜 리듬 "
                        + signed(seasonalAdjustment) + "점을 더해 " + overallScore
                        + "점으로 계산했습니다. 태양·달·상승궁과 주요 각의 근사 위치는 "
                        + WesternAstrologyService.MODEL + " 모델을 사용합니다. "
                        + "같은 출생정보와 대상일에는 항상 같은 점수가 나오며, 천문학적 예측이나 "
                        + "의학·재정 판단 지표가 아닌 서비스 내부의 오락용 참고 산식입니다.")
                .theme(theme)
                .detailedMessage(detailedMessage)
                .caution(caution)
                .opportunity(opportunity)
                .build();
    }
    /**
     * 행운의 숫자 생성
     * 
     * @param birthDate 생년월일
     * @return 행운의 숫자 리스트
     */
    private List<Integer> generateLuckyNumbers(LocalDate birthDate) {
        /* 날짜 기반 랜덤 시드 생성 
         * - 날짜 기반 랜덤 시드 생성
        */
        Random random = new Random(birthDate.toEpochDay());
        /* 행운의 숫자 리스트 생성 */
        Set<Integer> numbers = new HashSet<>();
        /* 3개의 행운의 숫자 생성 */
        while (numbers.size() < 3) {
            numbers.add(random.nextInt(99) + 1);
        }
        return new ArrayList<>(numbers);
    }
    /**
     * 별자리 날짜 초기화
     * SQL: SELECT * FROM zodiac_fortunes;
     */
    private static void initializeZodiacDates() {
        ZODIAC_DATES.put(Zodiac.ARIES, Arrays.asList(MonthDay.of(3, 21), MonthDay.of(4, 19)));
        ZODIAC_DATES.put(Zodiac.TAURUS, Arrays.asList(MonthDay.of(4, 20), MonthDay.of(5, 20)));
        ZODIAC_DATES.put(Zodiac.GEMINI, Arrays.asList(MonthDay.of(5, 21), MonthDay.of(6, 20)));
        ZODIAC_DATES.put(Zodiac.CANCER, Arrays.asList(MonthDay.of(6, 21), MonthDay.of(7, 22)));
        ZODIAC_DATES.put(Zodiac.LEO, Arrays.asList(MonthDay.of(7, 23), MonthDay.of(8, 22)));
        ZODIAC_DATES.put(Zodiac.VIRGO, Arrays.asList(MonthDay.of(8, 23), MonthDay.of(9, 22)));
        ZODIAC_DATES.put(Zodiac.LIBRA, Arrays.asList(MonthDay.of(9, 23), MonthDay.of(10, 22)));
        ZODIAC_DATES.put(Zodiac.SCORPIO, Arrays.asList(MonthDay.of(10, 23), MonthDay.of(11, 21)));
        ZODIAC_DATES.put(Zodiac.SAGITTARIUS, Arrays.asList(MonthDay.of(11, 22), MonthDay.of(12, 21)));
        ZODIAC_DATES.put(Zodiac.CAPRICORN, Arrays.asList(MonthDay.of(12, 22), MonthDay.of(1, 19)));
        ZODIAC_DATES.put(Zodiac.AQUARIUS, Arrays.asList(MonthDay.of(1, 20), MonthDay.of(2, 18)));
        ZODIAC_DATES.put(Zodiac.PISCES, Arrays.asList(MonthDay.of(2, 19), MonthDay.of(3, 20)));
    }
    /**
     * 별자리 운세 초기화
     * SQL: SELECT * FROM zodiac_fortunes;
     */
    private static void initializeZodiacFortunes() {
        /* 양자리 운세 초기화 */
        Map<String, String> ariesFortunes = Map.of(
                "overall", "에너지가 넘치는 양자리님, 오늘은 새로운 도전의 기회가 찾아올 것입니다.",
                "love", "적극적인 어프로치가 좋은 결과를 가져올 것입니다.",
                "career", "리더십을 발휘할 수 있는 기회가 생깁니다.",
                "health", "활동적인 운동이 건강에 도움이 됩니다."
        );
        /* 양자리 운세 초기화 */
        ZODIAC_FORTUNES.put(Zodiac.ARIES, ariesFortunes);
        /* 황소자리 운세 초기화 */
        Map<String, String> taurusFortunes = Map.of(
                "overall", "안정적인 황소자리님, 꾸준함이 빛을 발하는 하루입니다.",
                "love", "진실한 마음이 상대방에게 전해질 것입니다.",
                "career", "차근차근 진행하는 일이 좋은 성과를 가져올 것입니다.",
                "health", "규칙적인 생활이 건강의 비결입니다."
        );
        /* 황소자리 운세 초기화 */
        ZODIAC_FORTUNES.put(Zodiac.TAURUS, taurusFortunes);
        /* 나머지 별자리들도 유사하게 초기화 */
        for (Zodiac zodiac : Zodiac.values()) {
            /* 별자리별 운세 초기화 */
            if (!ZODIAC_FORTUNES.containsKey(zodiac)) {
                /* 별자리별 운세 초기화 */
                Map<String, String> defaultFortunes = Map.of(
                        "overall", zodiac.getKoreanName() + "님의 특별한 하루입니다.",
                        "love", "사랑에 있어서 긍정적인 변화가 있을 것입니다.",
                        "career", "업무에서 좋은 성과를 기대할 수 있습니다.",
                        "health", "건강 관리에 신경쓰는 것이 좋겠습니다."
                );
                /* 별자리별 운세 초기화 */
                ZODIAC_FORTUNES.put(zodiac, defaultFortunes);
            }
        }
    }
    /**
     * 별자리 궁합 초기화
     * SQL: SELECT * FROM zodiac_fortunes;
     */
    private static void initializeZodiacCompatibility() {
        ZODIAC_COMPATIBILITY.put(Zodiac.ARIES, Arrays.asList(Zodiac.LEO, Zodiac.SAGITTARIUS, Zodiac.GEMINI));
        ZODIAC_COMPATIBILITY.put(Zodiac.TAURUS, Arrays.asList(Zodiac.VIRGO, Zodiac.CAPRICORN, Zodiac.CANCER));
        ZODIAC_COMPATIBILITY.put(Zodiac.GEMINI, Arrays.asList(Zodiac.LIBRA, Zodiac.AQUARIUS, Zodiac.ARIES));
        ZODIAC_COMPATIBILITY.put(Zodiac.CANCER, Arrays.asList(Zodiac.SCORPIO, Zodiac.PISCES, Zodiac.TAURUS));
        ZODIAC_COMPATIBILITY.put(Zodiac.LEO, Arrays.asList(Zodiac.ARIES, Zodiac.SAGITTARIUS, Zodiac.LIBRA));
        ZODIAC_COMPATIBILITY.put(Zodiac.VIRGO, Arrays.asList(Zodiac.TAURUS, Zodiac.CAPRICORN, Zodiac.SCORPIO));
        ZODIAC_COMPATIBILITY.put(Zodiac.LIBRA, Arrays.asList(Zodiac.GEMINI, Zodiac.AQUARIUS, Zodiac.LEO));
        ZODIAC_COMPATIBILITY.put(Zodiac.SCORPIO, Arrays.asList(Zodiac.CANCER, Zodiac.PISCES, Zodiac.VIRGO));
        ZODIAC_COMPATIBILITY.put(Zodiac.SAGITTARIUS, Arrays.asList(Zodiac.ARIES, Zodiac.LEO, Zodiac.AQUARIUS));
        ZODIAC_COMPATIBILITY.put(Zodiac.CAPRICORN, Arrays.asList(Zodiac.TAURUS, Zodiac.VIRGO, Zodiac.PISCES));
        ZODIAC_COMPATIBILITY.put(Zodiac.AQUARIUS, Arrays.asList(Zodiac.GEMINI, Zodiac.LIBRA, Zodiac.SAGITTARIUS));
        ZODIAC_COMPATIBILITY.put(Zodiac.PISCES, Arrays.asList(Zodiac.CANCER, Zodiac.SCORPIO, Zodiac.CAPRICORN));
    }
    /**
     * 별자리 성격 초기화
     * SQL: SELECT * FROM zodiac_fortunes;
     */
    private static void initializeZodiacPersonalities() {
        ZODIAC_PERSONALITIES.put(Zodiac.ARIES, "열정적이고 진취적인 성격으로 새로운 도전을 좋아합니다.");
        ZODIAC_PERSONALITIES.put(Zodiac.TAURUS, "안정적이고 신뢰할 수 있는 성격으로 꾸준함이 장점입니다.");
        ZODIAC_PERSONALITIES.put(Zodiac.GEMINI, "호기심이 많고 다재다능한 성격으로 적응력이 뛰어납니다.");
        ZODIAC_PERSONALITIES.put(Zodiac.CANCER, "감성적이고 배려심이 깊은 성격으로 가족을 소중히 여깁니다.");
        ZODIAC_PERSONALITIES.put(Zodiac.LEO, "자신감 있고 관대한 성격으로 타고난 리더십을 지녔습니다.");
        ZODIAC_PERSONALITIES.put(Zodiac.VIRGO, "완벽주의적이고 세심한 성격으로 분석력이 뛰어납니다.");
        ZODIAC_PERSONALITIES.put(Zodiac.LIBRA, "조화를 중시하고 우아한 성격으로 균형감각이 뛰어납니다.");
        ZODIAC_PERSONALITIES.put(Zodiac.SCORPIO, "강인하고 신비로운 성격으로 깊은 통찰력을 지녔습니다.");
        ZODIAC_PERSONALITIES.put(Zodiac.SAGITTARIUS, "자유롭고 낙천적인 성격으로 모험을 즐깁니다.");
        ZODIAC_PERSONALITIES.put(Zodiac.CAPRICORN, "책임감이 강하고 현실적인 성격으로 목표 달성에 집중합니다.");
        ZODIAC_PERSONALITIES.put(Zodiac.AQUARIUS, "독창적이고 인도주의적인 성격으로 혁신을 추구합니다.");
        ZODIAC_PERSONALITIES.put(Zodiac.PISCES, "상상력이 풍부하고 직감적인 성격으로 예술적 감각이 뛰어납니다.");
    }

    private String expandPersonality(Zodiac zodiac) {
        String base = ZODIAC_PERSONALITIES.getOrDefault(zodiac, "균형 잡힌 성향을 지니고 있습니다.");
        String guidance = switch (zodiac) {
            case ARIES -> "빠르게 시작하고 사람들을 움직이는 힘이 장점이지만, 결론을 서두르면 다른 사람의 속도와 중요한 세부 조건을 놓칠 수 있습니다. 목표를 작게 나누고 중간에 의견을 듣는 습관을 더하면 추진력을 오래 유지하면서도 시행착오를 줄일 수 있습니다.";
            case TAURUS -> "안정적인 기준과 인내심 덕분에 장기 과제를 신뢰 있게 완수하는 편이지만, 익숙한 방식에 머물면 필요한 변화의 시기를 늦출 수 있습니다. 지켜야 할 핵심과 시험해 볼 변화를 구분하고 작은 실험부터 허용하면 안정성과 성장 가능성을 함께 살릴 수 있습니다.";
            case GEMINI -> "정보를 빠르게 연결하고 다양한 사람과 대화하는 능력이 강점이지만, 관심사가 넓어지면 집중과 마무리가 약해질 수 있습니다. 중요한 질문과 완료 기준을 먼저 적고 한 번에 진행할 과제 수를 제한하면 풍부한 아이디어를 실제 결과로 전환하기 쉽습니다.";
            case CANCER -> "사람의 감정과 분위기를 세심하게 읽어 관계를 돌보는 힘이 크지만, 타인의 필요를 우선하다 자신의 한계와 피로를 늦게 알아차릴 수 있습니다. 도움을 주기 전 가능한 범위를 말하고 혼자 회복하는 시간을 일정에 넣으면 따뜻함을 소진 없이 이어갈 수 있습니다.";
            case LEO -> "자신감과 표현력이 있어 공동의 목표를 선명하게 만들고 사람들에게 용기를 주는 편이지만, 인정 욕구가 커지면 다른 의견을 방어적으로 받아들일 수 있습니다. 성과를 함께 만든 사람에게 공을 나누고 반대 의견에서 사실을 먼저 찾으면 리더십의 신뢰가 더욱 깊어집니다.";
            case VIRGO -> "세부를 관찰하고 오류를 미리 발견하는 분석력이 뛰어나지만, 완벽한 결과를 기다리다 시작이나 공유가 늦어질 수 있습니다. 반드시 지킬 품질 기준과 나중에 개선할 항목을 구분하고 초안을 일찍 검토받으면 정확성과 실행 속도를 함께 높일 수 있습니다.";
            case LIBRA -> "여러 관점을 비교하고 갈등 사이에서 균형점을 찾는 능력이 강점이지만, 모두를 만족시키려 하면 자신의 기준과 결정 시점을 놓칠 수 있습니다. 선택의 원칙과 기한을 먼저 정하고 필요한 경우 정중하게 거절하는 연습을 하면 조화와 주도성을 함께 지킬 수 있습니다.";
            case SCORPIO -> "한 주제를 깊이 파고들며 쉽게 포기하지 않는 집중력과 통찰이 강점이지만, 불확실한 상황에서 경계심이 커지면 관계를 닫아 버릴 수 있습니다. 추측과 확인된 사실을 구분해 말하고 신뢰할 사람에게 진행 과정을 조금씩 공유하면 깊이를 협력의 힘으로 바꿀 수 있습니다.";
            case SAGITTARIUS -> "넓은 가능성을 보고 새로운 경험에서 빠르게 배우는 낙관성과 탐험심이 강점이지만, 다음 기회에 마음이 쏠리면 현재 약속의 세부를 놓칠 수 있습니다. 자유롭게 시도하되 예산·기한·마무리 기준을 먼저 정하면 모험을 지속 가능한 성장으로 연결할 수 있습니다.";
            case CAPRICORN -> "책임감과 현실 감각이 있어 긴 목표를 단계적으로 달성하는 힘이 크지만, 성과와 의무에 집중하다 휴식과 감정 표현을 뒤로 미룰 수 있습니다. 진행률뿐 아니라 체력과 관계의 상태도 함께 점검하고 도움을 요청하면 꾸준함을 소진 없이 이어갈 수 있습니다.";
            case AQUARIUS -> "기존 틀에서 벗어난 관점으로 새로운 해결책을 찾는 독창성이 강점이지만, 아이디어의 속도와 주변의 이해 속도가 다르면 거리감이 생길 수 있습니다. 문제와 기대 효과를 쉬운 말로 설명하고 작은 실험 결과를 보여 주면 혁신적인 생각이 실제 협력으로 이어집니다.";
            case PISCES -> "미묘한 감정과 가능성을 감지하고 상상력으로 의미를 만드는 능력이 강점이지만, 경계가 흐려지면 타인의 분위기와 자신의 판단을 혼동할 수 있습니다. 직감은 기록하되 사실과 일정 조건을 별도로 확인하고 휴식과 거절의 기준을 세우면 감수성을 안정적인 창의성으로 발전시킬 수 있습니다.";
        };
        return base + " " + guidance
                + " 별자리 성향은 고정된 성격 판정이 아니라 자신을 돌아보기 위한 문화적 참고 설명이므로, 실제 경험과 현재 환경을 함께 살펴보세요.";
    }
    /**
     * 별자리 행운의 색깔 초기화
     * SQL: SELECT * FROM zodiac_fortunes;
     */
    private static void initializeZodiacLuckyColors() {
        ZODIAC_LUCKY_COLORS.put(Zodiac.ARIES, "빨간색");
        ZODIAC_LUCKY_COLORS.put(Zodiac.TAURUS, "녹색");
        ZODIAC_LUCKY_COLORS.put(Zodiac.GEMINI, "노란색");
        ZODIAC_LUCKY_COLORS.put(Zodiac.CANCER, "은색");
        ZODIAC_LUCKY_COLORS.put(Zodiac.LEO, "금색");
        ZODIAC_LUCKY_COLORS.put(Zodiac.VIRGO, "갈색");
        ZODIAC_LUCKY_COLORS.put(Zodiac.LIBRA, "분홍색");
        ZODIAC_LUCKY_COLORS.put(Zodiac.SCORPIO, "검은색");
        ZODIAC_LUCKY_COLORS.put(Zodiac.SAGITTARIUS, "보라색");
        ZODIAC_LUCKY_COLORS.put(Zodiac.CAPRICORN, "회색");
        ZODIAC_LUCKY_COLORS.put(Zodiac.AQUARIUS, "파란색");
        ZODIAC_LUCKY_COLORS.put(Zodiac.PISCES, "바다색");
    }
    /**
     * 별자리 행운의 보석 초기화
     * SQL: SELECT * FROM zodiac_fortunes;
     */
    private static void initializeZodiacLuckyStones() {
        ZODIAC_LUCKY_STONES.put(Zodiac.ARIES, "다이아몬드");
        ZODIAC_LUCKY_STONES.put(Zodiac.TAURUS, "에메랄드");
        ZODIAC_LUCKY_STONES.put(Zodiac.GEMINI, "펄");
        ZODIAC_LUCKY_STONES.put(Zodiac.CANCER, "루비");
        ZODIAC_LUCKY_STONES.put(Zodiac.LEO, "페리도트");
        ZODIAC_LUCKY_STONES.put(Zodiac.VIRGO, "사파이어");
        ZODIAC_LUCKY_STONES.put(Zodiac.LIBRA, "오팔");
        ZODIAC_LUCKY_STONES.put(Zodiac.SCORPIO, "토파즈");
        ZODIAC_LUCKY_STONES.put(Zodiac.SAGITTARIUS, "터키석");
        ZODIAC_LUCKY_STONES.put(Zodiac.CAPRICORN, "가넷");
        ZODIAC_LUCKY_STONES.put(Zodiac.AQUARIUS, "자수정");
        ZODIAC_LUCKY_STONES.put(Zodiac.PISCES, "아쿠아마린");
    }
    /**
     * 월별 테마 생성
     * SQL: SELECT * FROM zodiac_fortunes;
     * @param zodiac 별자리
     * @param month 월
     * @return 월별 테마
     */
    private String generateMonthlyTheme(Zodiac zodiac, int month) {
        /* 월별 테마 생성 */
        return switch (month) {
            case 1, 2, 12 -> "새로운 시작과 계획의 시기";
            case 3, 4, 5 -> "성장과 발전의 시기";
            case 6, 7, 8 -> "활동과 성취의 시기";
            case 9, 10, 11 -> "수확과 정리의 시기";
            default -> "변화와 도전의 시기";
        };
    }
    /**
     * 월별 메시지 생성
     * SQL: SELECT * FROM zodiac_fortunes;
     * @param zodiac 별자리
     * @param month 월
     * @param score 점수
     * @return 월별 메시지
     */
    private String generateMonthlyMessage(Zodiac zodiac, int month, int score) {
        /* 별자리 이름 생성 */
        String zodiacName = zodiac.getKoreanName();
        /* 점수가 70점 이상 */
        if (score >= 70) {
            return month + "월은 " + zodiacName + "에게 확장과 성취의 흐름이 강한 달입니다. "
                    + "새로운 제안은 목표와 자원 조건을 확인한 뒤 적극적으로 검토하고, 성과는 기록과 공유를 통해 다음 기회로 연결하세요. "
                    + "월 초에는 가장 중요한 목표와 성공 조건을 한 문장으로 정하고, 중순에는 협력자·예산·일정의 병목을 확인해 조정하는 편이 좋습니다. "
                    + "월말에는 얻은 결과와 남은 부담을 함께 정리해 과도한 확장을 막고 다음 달에도 지속할 수 있는 방식만 남기세요.";
        } else if (score >= 50) {
            return month + "월은 " + zodiacName + "에게 기반을 다지고 완성도를 높이기 좋은 달입니다. "
                    + "진행 중인 일의 우선순위를 정리하고 관계·건강·재정의 균형을 유지하면 꾸준한 결과를 만들 수 있습니다. "
                    + "새로운 일을 시작하기 전 미완료 과제와 반복 지출을 먼저 정리하고, 중요한 약속은 담당자와 기한을 문서로 확인하세요. "
                    + "매주 한 번 실제 진척과 컨디션을 점검해 계획을 작게 수정하면 급격한 변화 없이도 안정적인 성과를 축적할 수 있습니다.";
        } else {
            return month + "월은 " + zodiacName + "에게 속도보다 점검과 회복이 중요한 달입니다. "
                    + "새로운 부담을 늘리기보다 일정과 지출을 보수적으로 관리하고, 중요한 결정에는 충분한 검토 시간을 확보하세요. "
                    + "월 초에는 반드시 유지해야 할 일과 잠시 줄일 일을 구분하고, 중순에는 누적 피로·갈등·예산 초과 신호가 없는지 살펴보세요. "
                    + "상황이 안정될 때까지 되돌리기 어려운 선택은 미루고, 작은 개선을 시험한 뒤 실제 결과를 보고 다음 단계를 정하는 편이 안전합니다.";
        }
    }
    /**
     * 주의 메시지 생성
     * SQL: SELECT * FROM zodiac_fortunes;
     * @param score 점수
     * @return 주의 메시지
     */
    private String generateCaution(int score) {
        /* 점수가 50점 미만 */
        if (score < 50) {
            return "급한 결정과 과도한 일정 확장을 피하세요. 합의 조건·예산·마감일을 문서로 다시 확인하고 회복 시간을 먼저 확보하는 편이 좋습니다. "
                    + "특히 되돌리기 어려운 계약·고액 지출·관계의 단절은 감정이 가라앉은 뒤 객관적인 자료와 대안을 비교해 판단하세요. "
                    + "문제가 생겼을 때 혼자 감당하기보다 관련 당사자나 전문가에게 일찍 공유해 선택지를 넓히는 것이 손실을 줄이는 데 도움이 됩니다.";
        } else if (score < 70) {
            return "큰 변화를 한꺼번에 추진하기보다 현재 상황을 안정화하세요. 익숙함 때문에 놓친 반복 비용이나 관계의 작은 불편도 점검해 보세요. "
                    + "일정에는 예상보다 한 단계 더 여유를 두고, 구두 합의는 해야 할 일·담당자·기한이 보이도록 기록하는 편이 좋습니다. "
                    + "작은 이상 신호를 방치하지 않고 중간에 수정하면 무난한 흐름을 불필요한 갈등이나 손실로 바꾸지 않을 수 있습니다.";
        } else {
            return "흐름이 좋더라도 과신은 피하세요. 약속한 범위와 자원 한계를 지키고 성과를 주변과 나누는 태도가 좋은 흐름을 오래 유지합니다. "
                    + "기회가 동시에 들어올 때는 기대 수익만 보지 말고 필요한 시간·비용·책임을 비교해 가장 중요한 선택에 집중하세요. "
                    + "잘 풀리는 과정에서도 검토자와 중단 기준을 정해 두면 과도한 확장이나 자신감에 따른 실수를 예방할 수 있습니다.";
        }
    }
    /**
     * 기회 메시지 생성
     * SQL: SELECT * FROM zodiac_fortunes;
     * @param score 점수
     * @return 기회 메시지
     */
    private String generateOpportunity(int score) {
        /* 점수가 70점 이상 */
        if (score >= 70) {
            return "새로운 프로젝트 제안, 역할 확장, 협력 관계를 구체화하기 좋습니다. 관심 있는 기회에는 먼저 질문하고 작은 실행으로 가능성을 확인하세요. "
                    + "자신의 강점과 상대가 필요로 하는 결과를 연결해 제안하고, 시작 전에 목표·권한·일정·보상의 기준을 분명히 하면 기회를 지속 가능한 성과로 바꾸기 쉽습니다. "
                    + "첫 성공은 개인의 공으로만 남기지 말고 과정과 도움을 공유해 신뢰와 다음 협력의 기반으로 확장하세요.";
        } else if (score >= 50) {
            return "기존 관계와 업무의 개선 지점에서 기회가 생깁니다. 반복 작업을 정리하거나 미뤄 둔 대화를 마치는 작은 변화가 다음 단계의 기반이 됩니다. "
                    + "시간이 자주 새는 과정 하나를 골라 단순화하고, 이미 알고 지내는 사람에게 필요한 도움과 기대를 구체적으로 물어보세요. "
                    + "눈에 띄는 큰 성과보다 재사용할 수 있는 습관·문서·관계를 남기는 것이 다음 달의 선택 폭을 넓혀 줍니다.";
        } else {
            return "위험이 낮고 되돌릴 수 있는 작은 변화부터 시작하세요. 생활 리듬과 고정비, 업무 우선순위를 정비하는 과정 자체가 다음 기회를 준비합니다. "
                    + "새로운 약속을 늘리기보다 멈춰 있던 작은 과제를 끝내고, 필요한 정보나 도움을 요청해 막힌 원인을 하나씩 줄이세요. "
                    + "짧은 시험에서 긍정적인 결과가 확인된 선택만 단계적으로 확대하면 부담을 통제하면서 회복과 기회를 함께 준비할 수 있습니다.";
        }
    }
}
