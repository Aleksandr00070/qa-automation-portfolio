package qa.portfolio.service;

import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@Epic("QA Automation Portfolio")
@Feature("Unit tests")
@Story("AppointmentService: JUnit 5 + Mockito")
@ExtendWith(MockitoExtension.class)
class AppointmentServiceTest {

    @Mock
    private AppointmentRepository repository;

    @Mock
    private NotificationGateway notifications;

    @InjectMocks
    private AppointmentService service;

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Свободный слот сохраняется, отправляется уведомление")
    void book_withFreeSlot_savesAndNotifies() {
        AppointmentRequest request = new AppointmentRequest(
                "doctor-1", "2026-12-30T10:00", "Иван Петров", "ivan@example.com"
        );
        Appointment saved = new Appointment(
                1, request.doctorId(), request.slot(),
                request.patientName(), request.patientEmail(), "BOOKED"
        );
        when(repository.findByDoctorAndSlot("doctor-1", "2026-12-30T10:00"))
                .thenReturn(Optional.empty());
        when(repository.save(request)).thenReturn(saved);

        Appointment result = service.book(request);

        assertThat(result).isEqualTo(saved);
        verify(repository).save(request);
        verify(notifications).sendBookingConfirmation(saved);
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Занятый слот отклоняется без сохранения и уведомления")
    void book_withBusySlot_throwsConflict() {
        AppointmentRequest request = new AppointmentRequest(
                "doctor-1", "2026-12-30T10:00", "Иван Петров", "ivan@example.com"
        );
        Appointment existing = new Appointment(
                1, "doctor-1", "2026-12-30T10:00",
                "Другой пациент", "other@example.com", "BOOKED"
        );
        when(repository.findByDoctorAndSlot("doctor-1", "2026-12-30T10:00"))
                .thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> service.book(request))
                .isInstanceOf(SlotAlreadyBookedException.class)
                .hasMessageContaining("уже занят");
        verify(repository, never()).save(any());
        verifyNoInteractions(notifications);
    }

    @Test
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("Пустое имя пациента отклоняется до обращения к репозиторию")
    void book_withoutPatientName_throwsValidationError() {
        AppointmentRequest request = new AppointmentRequest(
                "doctor-1", "2026-12-30T10:00", " ", "ivan@example.com"
        );

        assertThatThrownBy(() -> service.book(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Не указано имя пациента");
        verifyNoInteractions(repository, notifications);
    }
}
