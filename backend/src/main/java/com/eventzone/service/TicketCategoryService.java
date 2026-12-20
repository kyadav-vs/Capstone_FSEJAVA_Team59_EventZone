package com.eventzone.service;

import com.eventzone.dto.TicketCategoryRequest;
import com.eventzone.dto.TicketCategoryResponse;
import com.eventzone.entity.Event;
import com.eventzone.entity.TicketCategory;
import com.eventzone.entity.User;
import com.eventzone.exception.BadRequestException;
import com.eventzone.exception.ConflictException;
import com.eventzone.exception.ForbiddenException;
import com.eventzone.exception.ResourceNotFoundException;
import com.eventzone.mapper.TicketCategoryMapper;
import com.eventzone.repository.BookingRepository;
import com.eventzone.repository.EventRepository;
import com.eventzone.repository.TicketCategoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/** Organiser: add, edit and delete ticket categories (General, VIP...) of their own events. */
@Service
public class TicketCategoryService {

    private final EventRepository eventRepository;
    private final TicketCategoryRepository ticketCategoryRepository;
    private final BookingRepository bookingRepository;
    private final TicketCategoryMapper mapper;

    public TicketCategoryService(EventRepository eventRepository,
                                 TicketCategoryRepository ticketCategoryRepository,
                                 BookingRepository bookingRepository,
                                 TicketCategoryMapper mapper) {
        this.eventRepository = eventRepository;
        this.ticketCategoryRepository = ticketCategoryRepository;
        this.bookingRepository = bookingRepository;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<TicketCategoryResponse> listForEvent(UUID eventId, User organiser) {
        findOwnEvent(eventId, organiser);
        return mapper.toResponses(ticketCategoryRepository.findByEventIdOrderByPriceAsc(eventId));
    }

    @Transactional
    public TicketCategoryResponse create(UUID eventId, TicketCategoryRequest request, User organiser) {
        Event event = findOwnEvent(eventId, organiser);
        String name = request.name().trim();
        if (ticketCategoryRepository.existsByEventIdAndNameIgnoreCase(eventId, name)) {
            throw new ConflictException("Ticket category '" + name + "' already exists for this event");
        }
        TicketCategory category = new TicketCategory();
        category.setEvent(event);
        category.setName(name);
        category.setPrice(request.price());
        category.setTotalSeats(request.totalSeats());
        category.setAvailableSeats(request.totalSeats());
        return mapper.toResponse(ticketCategoryRepository.save(category));
    }

    /**
     * Changes name, price and capacity. Seats already booked stay booked, so the new capacity cannot
     * be lower than them; available seats become newTotal - booked.
     */
    @Transactional
    public TicketCategoryResponse update(UUID ticketCategoryId, TicketCategoryRequest request, User organiser) {
        TicketCategory category = ticketCategoryRepository.findByIdForUpdate(ticketCategoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket category not found"));
        checkOwner(category.getEvent(), organiser);

        String name = request.name().trim();
        UUID eventId = category.getEvent().getId();
        if (ticketCategoryRepository.existsByEventIdAndNameIgnoreCaseAndIdNot(eventId, name, ticketCategoryId)) {
            throw new ConflictException("Ticket category '" + name + "' already exists for this event");
        }
        int booked = category.getBookedSeats();
        if (request.totalSeats() < booked) {
            throw new BadRequestException("Total seats cannot be less than the " + booked + " seats already booked");
        }
        category.setName(name);
        category.setPrice(request.price());
        category.setTotalSeats(request.totalSeats());
        category.setAvailableSeats(request.totalSeats() - booked);
        return mapper.toResponse(category);
    }

    /** Only allowed while nobody has booked this ticket category. */
    @Transactional
    public void delete(UUID ticketCategoryId, User organiser) {
        TicketCategory category = ticketCategoryRepository.findByIdForUpdate(ticketCategoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket category not found"));
        checkOwner(category.getEvent(), organiser);
        if (bookingRepository.existsByTicketCategoryId(ticketCategoryId)) {
            throw new ConflictException("This ticket category already has bookings and cannot be deleted");
        }
        ticketCategoryRepository.delete(category);
    }

    private Event findOwnEvent(UUID eventId, User organiser) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found"));
        checkOwner(event, organiser);
        return event;
    }

    private void checkOwner(Event event, User organiser) {
        if (!event.isOwnedBy(organiser)) {
            throw new ForbiddenException("You can only manage ticket categories of your own events");
        }
    }
}
