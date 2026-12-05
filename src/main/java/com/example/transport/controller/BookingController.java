package com.example.transport.controller;

import com.example.transport.model.Booking;
import com.example.transport.repository.BookingRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Controller
public class BookingController {

    private static final int MAX_SEATS = 49;
    private final BookingRepository bookingRepository;

    public BookingController(BookingRepository bookingRepository) {
        this.bookingRepository = bookingRepository;
    }

    // STEP 1: Passenger Details Form
    @GetMapping("/")
    public String showDetailsForm(HttpSession session, Model model) {
        Booking draft = (Booking) session.getAttribute("draftBooking");
        model.addAttribute("booking", draft != null ? draft : new Booking());
        return "index";
    }

    // Save Step 1 details to session and move to Step 2
    @PostMapping("/details")
    public String saveDetails(@ModelAttribute Booking booking, HttpSession session) {
        session.setAttribute("draftBooking", booking);
        return "redirect:/select-seat";
    }

    // STEP 2: 49-Seat Selection Page
    @GetMapping("/select-seat")
    public String showSeatSelection(HttpSession session, Model model) {
        Booking draft = (Booking) session.getAttribute("draftBooking");
        if (draft == null) {
            return "redirect:/";
        }

        Set<Integer> takenSeats = new HashSet<>(bookingRepository.findTakenSeatNumbers());
        model.addAttribute("takenSeats", takenSeats);
        model.addAttribute("remainingSeats", MAX_SEATS - takenSeats.size());
        model.addAttribute("passengerName", draft.getFullName());
        return "select-seat";
    }

    // Confirm seat, save to H2, and redirect to ticket page (PRG)
    @PostMapping("/confirm-booking")
    public String confirmBooking(@RequestParam Integer seatNumber,
                                 HttpSession session,
                                 RedirectAttributes redirectAttributes) {
        Booking draft = (Booking) session.getAttribute("draftBooking");
        if (draft == null) {
            return "redirect:/";
        }

        if (seatNumber < 1 || seatNumber > MAX_SEATS) {
            redirectAttributes.addFlashAttribute("error", "Invalid seat selection.");
            return "redirect:/select-seat";
        }

        if (bookingRepository.existsBySeatNumber(seatNumber)) {
            redirectAttributes.addFlashAttribute("error", "Seat " + seatNumber + " was just taken. Please pick another seat.");
            return "redirect:/select-seat";
        }

        draft.setSeatNumber(seatNumber);
        draft.setTicketNumber("TKT-" + String.format("%02d", seatNumber) + "-" +
                UUID.randomUUID().toString().substring(0, 4).toUpperCase());
        draft.setCreatedAt(LocalDateTime.now());

        try {
            bookingRepository.save(draft);
        } catch (DataIntegrityViolationException e) {
            redirectAttributes.addFlashAttribute("error", "Seat " + seatNumber + " was just booked by someone else. Please pick another.");
            return "redirect:/select-seat";
        }

        session.removeAttribute("draftBooking");
        return "redirect:/ticket/" + draft.getTicketNumber();
    }

    // STEP 3: Ticket Confirmation Page
    @GetMapping("/ticket/{ticketNumber}")
    public String showTicket(@PathVariable String ticketNumber, Model model) {
        Optional<Booking> bookingOpt = bookingRepository.findByTicketNumber(ticketNumber);
        if (bookingOpt.isEmpty()) {
            return "redirect:/";
        }
        model.addAttribute("booking", bookingOpt.get());
        return "ticket";
    }
}