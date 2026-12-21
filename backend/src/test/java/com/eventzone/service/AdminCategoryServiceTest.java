package com.eventzone.service;

import com.eventzone.dto.CategoryRequest;
import com.eventzone.dto.EventCategoryResponse;
import com.eventzone.entity.EventCategory;
import com.eventzone.error.ApiException;
import com.eventzone.repository.EventCategoryRepository;
import com.eventzone.repository.EventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminCategoryServiceTest {

    @Mock private EventCategoryRepository categoryRepository;
    @Mock private EventRepository eventRepository;

    private AdminCategoryService service;
    private final UUID id = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        service = new AdminCategoryService(categoryRepository, eventRepository);
    }

    private static EventCategory category(String name) {
        EventCategory c = new EventCategory();
        c.setName(name);
        return c;
    }

    private static void assertApiError(Throwable thrown, HttpStatus status, String code) {
        assertThat(thrown).isInstanceOfSatisfying(ApiException.class, ex -> {
            assertThat(ex.status()).isEqualTo(status);
            assertThat(ex.code()).isEqualTo(code);
        });
    }

    @Test
    void createSavesTrimmedNameWithZeroEvents() {
        when(categoryRepository.existsByNameIgnoreCase("Workshop")).thenReturn(false);
        when(categoryRepository.saveAndFlush(any(EventCategory.class))).thenAnswer(i -> i.getArgument(0));

        EventCategoryResponse result = service.create(new CategoryRequest("  Workshop  "));

        assertThat(result.name()).isEqualTo("Workshop");
        assertThat(result.eventCount()).isZero();
    }

    @Test
    void createRejectsDuplicateName() {
        when(categoryRepository.existsByNameIgnoreCase("concert")).thenReturn(true);

        Throwable thrown = org.assertj.core.api.Assertions.catchThrowable(
                () -> service.create(new CategoryRequest("concert")));

        assertApiError(thrown, HttpStatus.CONFLICT, "CATEGORY_NAME_TAKEN");
        verify(categoryRepository, never()).saveAndFlush(any());
    }

    @Test
    void updateRenamesAndReturnsEventCount() {
        EventCategory concert = category("Concert");
        when(categoryRepository.findById(id)).thenReturn(Optional.of(concert));
        when(categoryRepository.existsByNameIgnoreCaseAndIdNot("Live Music", id)).thenReturn(false);
        when(eventRepository.countByCategoryId(id)).thenReturn(3L);

        EventCategoryResponse result = service.update(id, new CategoryRequest("Live Music"));

        assertThat(result.name()).isEqualTo("Live Music");
        assertThat(result.eventCount()).isEqualTo(3);
        assertThat(concert.getName()).isEqualTo("Live Music");
    }

    @Test
    void updateRejectsNameOfAnotherCategory() {
        when(categoryRepository.findById(id)).thenReturn(Optional.of(category("Concert")));
        when(categoryRepository.existsByNameIgnoreCaseAndIdNot("Sports", id)).thenReturn(true);

        Throwable thrown = org.assertj.core.api.Assertions.catchThrowable(
                () -> service.update(id, new CategoryRequest("Sports")));

        assertApiError(thrown, HttpStatus.CONFLICT, "CATEGORY_NAME_TAKEN");
    }

    @Test
    void updateUnknownCategoryIsNotFound() {
        when(categoryRepository.findById(id)).thenReturn(Optional.empty());

        Throwable thrown = org.assertj.core.api.Assertions.catchThrowable(
                () -> service.update(id, new CategoryRequest("Sports")));

        assertApiError(thrown, HttpStatus.NOT_FOUND, "CATEGORY_NOT_FOUND");
    }

    @Test
    void deleteRemovesUnusedCategory() {
        EventCategory conference = category("Conference");
        when(categoryRepository.findById(id)).thenReturn(Optional.of(conference));
        when(eventRepository.existsByCategoryId(id)).thenReturn(false);

        service.delete(id);

        verify(categoryRepository).delete(conference);
    }

    @Test
    void deleteRejectsCategoryUsedByEvents() {
        when(categoryRepository.findById(id)).thenReturn(Optional.of(category("Concert")));
        when(eventRepository.existsByCategoryId(id)).thenReturn(true);

        assertThatThrownBy(() -> service.delete(id))
                .satisfies(thrown -> assertApiError(thrown, HttpStatus.CONFLICT, "CATEGORY_IN_USE"));
        verify(categoryRepository, never()).delete(any());
    }
}
