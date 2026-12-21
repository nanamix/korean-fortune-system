package com.fortune.controller;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.fortune.dto.ApiResponse;
import com.fortune.dto.TelegramTestRequest;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import com.fortune.dto.DailyFortuneResult;
import com.fortune.dto.DiscordWebhookConfig;
import com.fortune.dto.NotificationRequest;
import com.fortune.dto.SajuRequest;
import com.fortune.dto.SajuResult;
import com.fortune.dto.TojeongRequest;
import com.fortune.dto.TojeongResult;
import com.fortune.dto.ZodiacFortuneResult;
import com.fortune.dto.ZodiacRequest;
import com.fortune.service.AIFortuneService;
import com.fortune.service.DailyFortuneService;
import com.fortune.service.DiscordService;
import com.fortune.service.EmailService;
import com.fortune.service.GanjiCalendarService;
import com.fortune.service.GanjiCalculatorService;
import com.fortune.service.FortuneNotificationFormatter;
import com.fortune.service.SlackService;
import com.fortune.service.TelegramService;
import com.fortune.service.TojeongBigyeolService;
import com.fortune.service.ZodiacFortuneService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import java.util.concurrent.Executor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FortuneControllerSendResponseTest {

    private GanjiCalculatorService ganjiCalculatorService;
    private DailyFortuneService dailyFortuneService;
    private TojeongBigyeolService tojeongBigyeolService;
    private ZodiacFortuneService zodiacFortuneService;
    private TelegramService telegramService;
    private DiscordService discordService;
    private FortuneController controller;

    @BeforeEach
    void setUp() {
        ganjiCalculatorService = mock(GanjiCalculatorService.class);
        dailyFortuneService = mock(DailyFortuneService.class);
        tojeongBigyeolService = mock(TojeongBigyeolService.class);
        zodiacFortuneService = mock(ZodiacFortuneService.class);
        telegramService = mock(TelegramService.class);
        discordService = mock(DiscordService.class);
        controller = new FortuneController(
                ganjiCalculatorService,
                dailyFortuneService,
                tojeongBigyeolService,
                zodiacFortuneService,
                mock(GanjiCalendarService.class),
                mock(AIFortuneService.class),
                mock(EmailService.class),
                telegramService,
                discordService,
                mock(SlackService.class),
                new FortuneNotificationFormatter(),
                Runnable::run);
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void keepsCalculationDetailsOutOfErrorsAndLogs(CapturedOutput output) {
        when(ganjiCalculatorService.calculateSaju(any()))
                .thenThrow(new IllegalArgumentException("private-calculation-detail"));
        var response = controller.calculateSaju(SajuRequest.builder()
                .birthYear(1987).birthMonth(6).birthDay(15).build());

        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(response.getBody().getErrorCode()).isEqualTo("SAJU_CALC_ERROR");
        assertThat(response.getBody().getMessage()).doesNotContain("private-calculation-detail");
        assertThat(output.getAll()).doesNotContain("1987년", "private-calculation-detail");
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void keepsMessageAndProviderDetailsOutOfErrorsAndLogs(CapturedOutput output) {
        org.mockito.Mockito.doThrow(new IllegalStateException("private-provider-detail"))
                .when(telegramService).sendTestMessage("private-test-body", "987654321");
        var response = controller.testTelegramSend(new TelegramTestRequest("private-test-body", 987654321L));

        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(response.getBody().getErrorCode()).isEqualTo("TELEGRAM_TEST_ERROR");
        assertThat(response.getBody().getMessage()).doesNotContain("private-provider-detail");
        assertThat(output.getAll()).doesNotContain("private-test-body", "987654321", "private-provider-detail");
    }

    @Test
    void reportsDiscordConfigurationWithoutWebhookUrls() {
        when(discordService.isDefaultWebhookConfigured()).thenReturn(true);
        when(discordService.getConfiguredTargetNames()).thenReturn(List.of("family"));

        ResponseEntity<ApiResponse<DiscordWebhookConfig>> response =
                controller.getDiscordWebhookConfig();

        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getData().defaultConfigured()).isTrue();
        assertThat(response.getBody().getData().targets()).containsExactly("family");
    }

    @Test
    void returnsSajuResultAfterSendFlow() {
        SajuResult expected = SajuResult.builder().dayPillar("갑자").build();
        when(ganjiCalculatorService.calculateSaju(any())).thenReturn(expected);

        ResponseEntity<ApiResponse<SajuResult>> response =
                controller.calculateSajuAndSend(SajuRequest.builder().build());

        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getData()).isSameAs(expected);
    }

    @Test
    void sendsTelegramResultToRequestedChatId() {
        SajuResult expected = SajuResult.builder()
                .yearPillar("신유")
                .monthPillar("신묘")
                .dayPillar("갑자")
                .timePillar("을축")
                .dayMaster("갑")
                .adjustedDateTime(LocalDateTime.of(1981, 3, 20, 1, 59))
                .fortuneSummary("테스트 요약")
                .wuxingAnalysis(SajuResult.WuxingAnalysis.builder()
                        .woodCount(2)
                        .fireCount(1)
                        .earthCount(1)
                        .metalCount(2)
                        .waterCount(2)
                        .strongestElement("목")
                        .weakestElement("화")
                        .build())
                .build();
        when(ganjiCalculatorService.calculateSaju(any())).thenReturn(expected);
        SajuRequest request = SajuRequest.builder()
                .notification(NotificationRequest.builder()
                        .recipientName("홍길동")
                        .telegramChatId("-100123456789")
                        .notificationType("telegram")
                        .build())
                .build();

        controller.calculateSajuAndSend(request);

        verify(telegramService).sendMessage(any(String.class), eq("-100123456789"));
    }

    @Test
    void submitsNotificationWorkToExecutor() {
        GanjiCalculatorService localGanjiCalculator = mock(GanjiCalculatorService.class);
        Executor notificationExecutor = mock(Executor.class);
        FortuneController asyncController = new FortuneController(
                localGanjiCalculator,
                dailyFortuneService,
                tojeongBigyeolService,
                zodiacFortuneService,
                mock(GanjiCalendarService.class),
                mock(AIFortuneService.class),
                mock(EmailService.class),
                telegramService,
                discordService,
                mock(SlackService.class),
                new FortuneNotificationFormatter(),
                notificationExecutor);
        when(localGanjiCalculator.calculateSaju(any())).thenReturn(SajuResult.builder().dayPillar("갑자").build());
        SajuRequest request = SajuRequest.builder()
                .notification(NotificationRequest.builder()
                        .recipientName("홍길동")
                        .telegramChatId("-100123456789")
                        .notificationType("telegram")
                        .build())
                .build();

        asyncController.calculateSajuAndSend(request);

        verify(notificationExecutor).execute(any(Runnable.class));
    }

    @Test
    void returnsDailyResultAfterSendFlow() {
        SajuResult saju = SajuResult.builder().dayPillar("갑자").build();
        DailyFortuneResult expected = DailyFortuneResult.builder().totalScore(80).build();
        when(ganjiCalculatorService.calculateSaju(any())).thenReturn(saju);
        when(dailyFortuneService.calculateDailyFortune(saju, LocalDate.now())).thenReturn(expected);

        ResponseEntity<ApiResponse<DailyFortuneResult>> response =
                controller.getTodayFortuneAndSend(SajuRequest.builder().build());

        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getData()).isSameAs(expected);
    }

    @Test
    void returnsTojeongResultAfterSendFlow() {
        TojeongResult expected = TojeongResult.builder().gwaName("건위천").build();
        when(tojeongBigyeolService.calculateTojeong(any())).thenReturn(expected);

        ResponseEntity<ApiResponse<TojeongResult>> response =
                controller.calculateTojeongAndSend(TojeongRequest.builder().build());

        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getData()).isSameAs(expected);
    }

    @Test
    void returnsZodiacResultAfterSendFlow() {
        ZodiacRequest request = ZodiacRequest.builder()
                .birthDate(LocalDate.of(1981, 3, 20))
                .targetDate(LocalDate.now())
                .build();
        ZodiacFortuneResult expected = ZodiacFortuneResult.builder()
                .targetDate(request.getTargetDate())
                .build();
        when(zodiacFortuneService.calculateZodiacFortune(request)).thenReturn(expected);

        ResponseEntity<ApiResponse<ZodiacFortuneResult>> response =
                controller.calculateZodiacFortuneAndSend(request);

        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getData()).isSameAs(expected);
    }
}
