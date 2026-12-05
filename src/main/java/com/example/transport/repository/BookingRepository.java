package com.example.transport.repository;

import com.example.transport.model.Booking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    @Query("SELECT b.seatNumber FROM Booking b")
    List<Integer> findTakenSeatNumbers();

    boolean existsBySeatNumber(Integer seatNumber);

    Optional<Booking> findByTicketNumber(String ticketNumber);

    List<Booking> findAllByOrderBySeatNumberAsc();
}