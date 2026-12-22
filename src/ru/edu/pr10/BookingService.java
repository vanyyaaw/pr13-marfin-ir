package ru.edu.pr10;

import java.time.*;

public class BookingService {
    private static final long MIN_MINUTES = 15, MAX_MINUTES = 480, BUFFER_MINUTES = 20;
    private final BookingRepository repo;

    public BookingService(BookingRepository repo) { this.repo = repo; }

    public Booking book(String id, String room, LocalDateTime start, LocalDateTime end, LocalDateTime now) {
        if (!end.isAfter(start)) throw new IllegalArgumentException("R1: end must be after start");
        Duration duration = Duration.between(start, end);
        if (duration.compareTo(Duration.ofMinutes(MIN_MINUTES)) < 0 || duration.compareTo(Duration.ofMinutes(MAX_MINUTES)) > 0)
            throw new IllegalArgumentException("R2: duration must be between 15 minutes and 8 hours");
        if (start.isBefore(now)) throw new IllegalArgumentException("R5: booking cannot start in the past");
        if (!isAvailable(room, start, end)) throw new IllegalArgumentException("R3: room is not available");
        Booking booking = new Booking(id, room, start, end);
        repo.save(booking);
        return booking;
    }

    public boolean isAvailable(String room, LocalDateTime start, LocalDateTime end) {
        for (Booking b : repo.findByRoom(room)) {
            if (overlaps(b, start, end)) return false;
            // Вариант 29: расширяем старый интервал на 20 минут с обеих сторон.
            if (start.isBefore(b.end().plusMinutes(BUFFER_MINUTES)) &&
                    b.start().minusMinutes(BUFFER_MINUTES).isBefore(end)) return false;
        }
        return true;
    }

    boolean overlaps(Booking b, LocalDateTime start, LocalDateTime end) {
        return start.isBefore(b.end()) && b.start().isBefore(end);
    }

    public double addUtilization(String room, LocalDate date) {
        long minutes = repo.findByRoom(room).stream()
                .filter(b -> b.start().toLocalDate().equals(date))
                .mapToLong(b -> b.duration().toMinutes()).sum();
        return Math.min(1.0, minutes / 1440.0);
    }
}
