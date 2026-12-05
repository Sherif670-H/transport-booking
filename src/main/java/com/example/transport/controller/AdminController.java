package com.example.transport.controller;

import com.example.transport.model.Booking;
import com.example.transport.repository.BookingRepository;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private static final String ADMIN_PASSWORD = "admin123"; // Change this to a secure password in production
    private static final int TOTAL_SEATS = 49;

    private final BookingRepository bookingRepository;

    public AdminController(BookingRepository bookingRepository) {
        this.bookingRepository = bookingRepository;
    }

    @GetMapping
    public String adminPage(HttpSession session, Model model) {
        boolean authenticated = Boolean.TRUE.equals(session.getAttribute("adminAuthenticated"));
        model.addAttribute("authenticated", authenticated);

        if (authenticated) {
            List<Booking> bookings = bookingRepository.findAll(Sort.by("seatNumber"));
            model.addAttribute("bookings", bookings);
            model.addAttribute("totalBooked", bookings.size());
            model.addAttribute("remainingSeats", TOTAL_SEATS - bookings.size());
        }
        return "admin";
    }

    @PostMapping("/login")
    public String login(@RequestParam String password, HttpSession session, Model model) {
        if (ADMIN_PASSWORD.equals(password)) {
            session.setAttribute("adminAuthenticated", true);
            return "redirect:/admin";
        }
        model.addAttribute("authenticated", false);
        model.addAttribute("error", "Invalid password.");
        return "admin";
    }

    @PostMapping("/logout")
    public String logout(HttpSession session) {
        session.removeAttribute("adminAuthenticated");
        return "redirect:/admin";
    }

    @GetMapping("/export")
    public void exportCsv(HttpSession session, HttpServletResponse response) throws IOException {
        if (!Boolean.TRUE.equals(session.getAttribute("adminAuthenticated"))) {
            response.sendRedirect("/admin");
            return;
        }

        response.setContentType("text/csv");
        response.setHeader("Content-Disposition", "attachment; filename=\"passenger-manifest.csv\"");

        List<Booking> bookings = bookingRepository.findAll(Sort.by("seatNumber"));
        try (PrintWriter writer = response.getWriter()) {
            writer.println("Seat,Ticket Number,Full Name,Student ID,Phone,Residence,Emergency Contact");
            for (Booking b : bookings) {
                writer.printf("%d,%s,\"%s\",%s,%s,\"%s - %s\",%s%n",
                        b.getSeatNumber(),
                        b.getTicketNumber(),
                        b.getFullName(),
                        b.getStudentId(),
                        b.getPhoneNumber(),
                        b.getResidenceType(),
                        b.getResidenceName(),
                        b.getEmergencyContact());
            }
        }
    }


@PostMapping("/delete")
    public String deleteBooking(@RequestParam Long id, HttpSession session) {
        if (Boolean.TRUE.equals(session.getAttribute("adminAuthenticated"))) {
            bookingRepository.deleteById(id);
        }
        return "redirect:/admin";
    }
}