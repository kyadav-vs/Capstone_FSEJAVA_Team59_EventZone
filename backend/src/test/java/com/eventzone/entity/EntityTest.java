package com.eventzone.entity;

import com.eventzone.constants.BookingStatus;
import com.eventzone.constants.UserRole;
import com.eventzone.error.ApiException;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/** Domain behaviour on the JPA entities (no database). */
class EntityTest {

    private static User user(UserRole role) {
        User user = new User(UUID.randomUUID() + "@test.com", "hash", "Name", role);
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        return user;
    }

    private static TicketCategory ticketCategory(int total, int available) {
        TicketCategory category = new TicketCategory();
        category.setTotalSeats(total);
        category.setAvailableSeats(available);
        return category;
    }

    @Nested
    class UserEntity {

        @Test
        void newUserIsActiveWithGivenFields() {
            User user = new User("a@b.com", "hash", "Asha", UserRole.ATTENDEE);

            assertThat(user.getEmail()).isEqualTo("a@b.com");
            assertThat(user.getPasswordHash()).isEqualTo("hash");
            assertThat(user.getName()).isEqualTo("Asha");
            assertThat(user.getRole()).isEqualTo(UserRole.ATTENDEE);
            assertThat(user.isActive()).isTrue();
        }

        @Test
        void updateNameAndChangePassword() {
            User user = user(UserRole.ATTENDEE);

            user.updateName("New Name");
            user.changePassword("new-hash");

            assertThat(user.getName()).isEqualTo("New Name");
            assertThat(user.getPasswordHash()).isEqualTo("new-hash");
        }

        @Test
        void promoteToOrganiserAndToggleActive() {
            User user = user(UserRole.ATTENDEE);

            user.promoteToOrganiser();
            user.setActive(false);

            assertThat(user.getRole()).isEqualTo(UserRole.ORGANISER);
            assertThat(user.isActive()).isFalse();
        }
    }

    @Nested
    class EventEntity {

        @Test
        void isOwnedByItsOrganiser() {
            User organiser = user(UserRole.ORGANISER);
            Event event = new Event();
            event.setOrganiser(organiser);

            assertThat(event.isOwnedBy(organiser)).isTrue();
            assertThat(event.isActive()).isTrue();
        }

        @Test
        void isNotOwnedByAnotherUser() {
            Event event = new Event();
            event.setOrganiser(user(UserRole.ORGANISER));

            assertThat(event.isOwnedBy(user(UserRole.ORGANISER))).isFalse();
        }

        @Test
        void isNotOwnedWhenUserIsNull() {
            Event event = new Event();
            event.setOrganiser(user(UserRole.ORGANISER));

            assertThat(event.isOwnedBy(null)).isFalse();
        }

        @Test
        void isNotOwnedWhenEventHasNoOrganiser() {
            assertThat(new Event().isOwnedBy(user(UserRole.ORGANISER))).isFalse();
        }
    }

    @Nested
    class TicketCategoryEntity {

        @Test
        void reserveTakesSeats() {
            TicketCategory category = ticketCategory(10, 10);

            category.reserve(4);

            assertThat(category.getAvailableSeats()).isEqualTo(6);
            assertThat(category.getBookedSeats()).isEqualTo(4);
        }

        @Test
        void reserveRejectsZeroOrNegativeQuantity() {
            TicketCategory category = ticketCategory(10, 10);

            Throwable thrown = catchThrowable(() -> category.reserve(0));

            assertThat(thrown).isInstanceOfSatisfying(ApiException.class, ex -> {
                assertThat(ex.status()).isEqualTo(HttpStatus.BAD_REQUEST);
                assertThat(ex.code()).isEqualTo("VALIDATION_ERROR");
            });
            assertThat(category.getAvailableSeats()).isEqualTo(10);
        }

        @Test
        void reserveRejectsMoreThanAvailable() {
            TicketCategory category = ticketCategory(10, 2);

            Throwable thrown = catchThrowable(() -> category.reserve(3));

            assertThat(thrown).isInstanceOfSatisfying(ApiException.class, ex -> {
                assertThat(ex.status()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(ex.code()).isEqualTo("INSUFFICIENT_SEATS");
            });
            assertThat(category.getAvailableSeats()).isEqualTo(2);
        }

        @Test
        void releaseGivesSeatsBack() {
            TicketCategory category = ticketCategory(10, 6);

            category.release(4);

            assertThat(category.getAvailableSeats()).isEqualTo(10);
            assertThat(category.getBookedSeats()).isZero();
        }

        @Test
        void prePersistSetsCreationTimestamp() {
            TicketCategory category = ticketCategory(1, 1);

            ReflectionTestUtils.invokeMethod(category, "setCreationTimestamp");

            assertThat(category.getCreatedAt()).isNotNull();
        }
    }

    @Nested
    class BookingEntity {

        private Booking booking() {
            return new Booking(user(UserRole.ATTENDEE), ticketCategory(10, 10), "EVZ-1", 2);
        }

        @Test
        void newBookingIsConfirmed() {
            Booking booking = booking();

            assertThat(booking.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
            assertThat(booking.isCancelled()).isFalse();
            assertThat(booking.getBookingRef()).isEqualTo("EVZ-1");
            assertThat(booking.getQuantity()).isEqualTo(2);
        }

        @Test
        void cancelMarksBookingCancelled() {
            Booking booking = booking();

            booking.cancel();

            assertThat(booking.getStatus()).isEqualTo(BookingStatus.CANCELLED);
            assertThat(booking.isCancelled()).isTrue();
        }

        @Test
        void prePersistSetsCreatedAtWhenMissing() {
            Booking booking = booking();

            ReflectionTestUtils.invokeMethod(booking, "prePersist");

            assertThat(booking.getCreatedAt()).isNotNull();
        }

        @Test
        void prePersistKeepsExistingCreatedAt() {
            Booking booking = booking();
            Instant earlier = Instant.parse("2026-01-01T00:00:00Z");
            ReflectionTestUtils.setField(booking, "createdAt", earlier);

            ReflectionTestUtils.invokeMethod(booking, "prePersist");

            assertThat(booking.getCreatedAt()).isEqualTo(earlier);
        }
    }

    @Test
    void revokedTokenHasNoArgConstructorForJpa() {
        assertThat(new RevokedToken()).isNotNull();
    }
}
