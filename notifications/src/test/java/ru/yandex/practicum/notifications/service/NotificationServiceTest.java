package ru.yandex.practicum.notifications.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

@ExtendWith(OutputCaptureExtension.class)
class NotificationServiceTest {

    private final NotificationService service = new NotificationService();

    @Test
    void writesNotificationMessageToLog(CapturedOutput output) {
        service.notify("Transfer completed");

        assertThat(output.getOut()).contains("[NOTIFICATION] Transfer completed");
    }

    @Test
    void ignoresNullOrBlankMessage(CapturedOutput output) {
        assertThatCode(() -> service.notify(null)).doesNotThrowAnyException();
        assertThatCode(() -> service.notify("   ")).doesNotThrowAnyException();
        assertThat(output.getOut()).doesNotContain("[NOTIFICATION]");
    }
}
