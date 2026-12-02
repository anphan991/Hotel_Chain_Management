package com.hotel.chain.controller;

import com.hotel.chain.entity.*;
import com.hotel.chain.entity.enums.*;
import com.hotel.chain.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class FrontOfficeWorkflowTest {
    @Autowired MockMvc mvc;
    @Autowired AccountRepository accounts;
    @Autowired RoomRepository rooms;
    @Autowired CustomerRepository customers;
    @Autowired BookingRepository bookings;
    @Autowired BookingDetailRepository details;
    @Autowired HotelServiceRepository services;
    @Autowired ServiceCategoryRepository categories;
    @Autowired ServiceUsageRepository usages;
    @Autowired InvoiceRepository invoices;
    @Autowired PaymentRepository payments;

    @Test
    @WithUserDetails(value = "reception_hn", userDetailsServiceBeanName = "customUserDetailsService")
    void freshDatabaseContainsConfirmedDemoBookingReadyForCheckIn() throws Exception {
        Booking demo = bookings.findByBookingCode("BK-DEMO-CHECKIN").orElseThrow();
        assertThat(demo.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(demo.getCheckInDate()).isEqualTo(LocalDate.now());
        BookingDetail detail = details.findByBookingId(demo.getId()).get(0);
        assertThat(detail.getRoom().getRoomNumber()).isEqualTo("201");
        assertThat(detail.getRoom().getStatus()).isEqualTo(RoomStatus.RESERVED);
        Invoice invoice = invoices.findByBookingId(demo.getId()).orElseThrow();
        assertThat(invoice.getDepositDeducted()).isEqualByComparingTo("1400000");
        assertThat(payments.findByInvoiceIdOrderByPaymentTimeDesc(invoice.getId())).hasSize(1);
        mvc.perform(get("/reception/check-in/{id}", demo.getId()))
            .andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("BK-DEMO-CHECKIN")));
    }

    @Test
    @WithUserDetails(value = "reception_hn", userDetailsServiceBeanName = "customUserDetailsService")
    void checkInServicesAndCheckOutSettleExactAmountAndReleaseRoomForCleaning() throws Exception {
        Account receptionist = accounts.findByUsername("reception_hn").orElseThrow();
        Room room = rooms.findByBranchIdAndStatus(receptionist.getBranch().getId(), RoomStatus.AVAILABLE)
            .stream().findFirst().orElseThrow();
        room.setStatus(RoomStatus.RESERVED);
        rooms.save(room);
        Customer customer = customers.save(Customer.builder().fullName("Khách Sprint 2")
            .phone("0909000099").email("sprint2@example.test").build());
        Booking booking = bookings.save(Booking.builder().bookingCode("C2-DEMO-001")
            .branch(receptionist.getBranch()).customer(customer).bookingChannel("WEBSITE")
            .checkInDate(LocalDate.now().minusDays(2)).checkOutDate(LocalDate.now())
            .totalAmount(new BigDecimal("3000000")).depositAmount(new BigDecimal("1500000"))
            .status(BookingStatus.CONFIRMED).build());
        BookingDetail detail = details.save(BookingDetail.builder().booking(booking).room(room)
            .pricePerNight(new BigDecimal("1500000")).status("BOOKED").build());
        Invoice invoice = invoices.save(Invoice.builder().invoiceNumber("INV-C2-DEMO-001")
            .booking(booking).roomCharge(new BigDecimal("3000000"))
            .depositDeducted(new BigDecimal("1500000"))
            .totalAmount(new BigDecimal("3000000")).remainingAmount(new BigDecimal("1500000"))
            .status(InvoiceStatus.PARTIALLY_PAID).build());
        ServiceCategory category = categories.save(ServiceCategory.builder().categoryName("Minibar Test").build());
        HotelService coca = services.save(HotelService.builder().branch(receptionist.getBranch())
            .category(category).serviceCode("TEST-COCA").serviceName("Coca-cola")
            .unit("lon").unitPrice(new BigDecimal("35000")).build());
        HotelService laundry = services.save(HotelService.builder().branch(receptionist.getBranch())
            .category(category).serviceCode("TEST-LAUNDRY").serviceName("Giặt ủi")
            .unit("lần").unitPrice(new BigDecimal("80000")).build());

        Room otherBranchRoom = rooms.findByBranchIdAndStatus(
            accounts.findByUsername("reception_dn").orElseThrow().getBranch().getId(), RoomStatus.AVAILABLE)
            .stream().findFirst().orElseThrow();
        mvc.perform(post("/reception/check-in/{id}", booking.getId()).with(csrf())
                .param("identityCard", "079090009999")
                .param("detailIds", detail.getId().toString())
                .param("roomIds", otherBranchRoom.getId().toString()))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/reception/bookings"));
        assertThat(bookings.findById(booking.getId()).orElseThrow().getStatus()).isEqualTo(BookingStatus.CONFIRMED);

        mvc.perform(get("/reception/check-in/{id}", booking.getId()))
            .andExpect(status().isOk()).andExpect(view().name("reception/check-in"));
        mvc.perform(post("/reception/check-in/{id}", booking.getId()).with(csrf())
                .param("identityCard", "079090009999")
                .param("detailIds", detail.getId().toString()).param("roomIds", room.getId().toString()))
            .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/reception/bookings"));
        assertThat(bookings.findById(booking.getId()).orElseThrow().getStatus()).isEqualTo(BookingStatus.CHECKED_IN);
        assertThat(rooms.findById(room.getId()).orElseThrow().getStatus()).isEqualTo(RoomStatus.OCCUPIED);
        assertThat(details.findById(detail.getId()).orElseThrow().getActualCheckIn()).isNotNull();
        assertThat(customers.findById(customer.getId()).orElseThrow().getIdentityCard()).isEqualTo("079090009999");

        // Move the actual arrival back two days to exercise actual-night billing.
        detail.setActualCheckIn(LocalDateTime.now().minusDays(2));
        details.save(detail);
        mvc.perform(get("/reception/services/record").param("detailId", detail.getId().toString()))
            .andExpect(status().isOk()).andExpect(view().name("reception/service-record"));
        HotelService otherBranchService = services.save(HotelService.builder().branch(otherBranchRoom.getBranch())
            .category(category).serviceCode("TEST-OTHER").serviceName("Sai chi nhánh")
            .unit("lần").unitPrice(new BigDecimal("50000")).build());
        mvc.perform(post("/reception/services/record").with(csrf())
                .param("detailId", detail.getId().toString())
                .param("serviceId", otherBranchService.getId().toString()).param("quantity", "1"))
            .andExpect(status().is3xxRedirection());
        assertThat(usages.findByBookingDetailBookingIdOrderByUsedAtAscIdAsc(booking.getId())).isEmpty();
        mvc.perform(post("/reception/services/record").with(csrf())
                .param("detailId", detail.getId().toString())
                .param("serviceId", coca.getId().toString()).param("quantity", "2"))
            .andExpect(status().is3xxRedirection());
        mvc.perform(post("/reception/services/record").with(csrf())
                .param("detailId", detail.getId().toString())
                .param("serviceId", laundry.getId().toString()).param("quantity", "1"))
            .andExpect(status().is3xxRedirection());
        assertThat(usages.findByBookingDetailBookingIdOrderByUsedAtAscIdAsc(booking.getId())).hasSize(2);

        mvc.perform(get("/reception/check-out/{id}", booking.getId()))
            .andExpect(status().isOk()).andExpect(view().name("reception/check-out"))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("1.650.000")));
        mvc.perform(post("/reception/check-out/{id}", booking.getId()).with(csrf())
                .param("paymentMethod", "CASH"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/reception/invoices/" + booking.getId() + "/print?autoPrint=true"));
        assertThat(bookings.findById(booking.getId()).orElseThrow().getStatus()).isEqualTo(BookingStatus.CHECKED_OUT);
        assertThat(details.findById(detail.getId()).orElseThrow().getActualCheckOut()).isNotNull();
        assertThat(rooms.findById(room.getId()).orElseThrow().getStatus()).isEqualTo(RoomStatus.AVAILABLE);
        assertThat(rooms.findById(room.getId()).orElseThrow().getCleaningStatus()).isEqualTo(CleaningStatus.CLEANING);
        assertThat(invoices.findById(invoice.getId()).orElseThrow().getStatus()).isEqualTo(InvoiceStatus.PAID);
        assertThat(invoices.findById(invoice.getId()).orElseThrow().getTotalAmount()).isEqualByComparingTo("3150000");
        assertThat(invoices.findById(invoice.getId()).orElseThrow().getVatPercent()).isEqualByComparingTo("8");
        assertThat(invoices.findById(invoice.getId()).orElseThrow().getVatAmount()).isEqualByComparingTo("233333.33");
        assertThat(payments.findByInvoiceIdOrderByPaymentTimeDesc(invoice.getId())).singleElement()
            .satisfies(payment -> {
                assertThat(payment.getAmount()).isEqualByComparingTo("1650000");
                assertThat(payment.getTransactionType()).isEqualTo(TransactionType.FINAL_PAYMENT);
                assertThat(payment.getPaymentMethod()).isEqualTo(PaymentMethod.CASH);
            });
        mvc.perform(post("/reception/check-out/{id}", booking.getId()).with(csrf())
                .param("paymentMethod", "CASH"))
            .andExpect(status().is3xxRedirection());
        assertThat(payments.findByInvoiceIdOrderByPaymentTimeDesc(invoice.getId())).hasSize(1);
        mvc.perform(get("/reception/invoices/{id}/print", booking.getId()))
            .andExpect(status().isOk()).andExpect(view().name("reception/invoice-print"))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("VAT")));
    }

    @Test
    @WithUserDetails(value = "reception_hn", userDetailsServiceBeanName = "customUserDetailsService")
    void cannotAccessAnotherBranchBooking() throws Exception {
        Account other = accounts.findByUsername("reception_dn").orElseThrow();
        // PayOS tests also create a guest with this phone; identity card is unique.
        Customer customer = customers.findByIdentityCard("001200000123").orElseThrow();
        Booking booking = bookings.save(Booking.builder().bookingCode("C2-OTHER-BRANCH")
            .branch(other.getBranch()).customer(customer)
            .checkInDate(LocalDate.now()).checkOutDate(LocalDate.now().plusDays(1))
            .status(BookingStatus.CONFIRMED).build());
        mvc.perform(get("/reception/check-in/{id}", booking.getId())).andExpect(status().isNotFound());
        mvc.perform(get("/reception/check-out/{id}", booking.getId())).andExpect(status().isNotFound());
    }

    @Test
    @WithUserDetails(value = "reception_hn", userDetailsServiceBeanName = "customUserDetailsService")
    void multiRoomBookingRequiresDistinctRoomsAndReleasesBothOnCheckout() throws Exception {
        Account receptionist = accounts.findByUsername("reception_hn").orElseThrow();
        List<Room> sameType = rooms.findByBranchIdAndStatus(receptionist.getBranch().getId(), RoomStatus.AVAILABLE)
            .stream().filter(r -> "101".equals(r.getRoomNumber()) || "102".equals(r.getRoomNumber())).toList();
        assertThat(sameType).hasSize(2);
        sameType.forEach(r -> { r.setStatus(RoomStatus.RESERVED); rooms.save(r); });
        Customer customer = customers.save(Customer.builder().fullName("Khách hai phòng")
            .phone("0909000088").email("two-rooms@example.test").build());
        Booking booking = bookings.save(Booking.builder().bookingCode("C2-TWO-ROOMS")
            .branch(receptionist.getBranch()).customer(customer)
            .checkInDate(LocalDate.now()).checkOutDate(LocalDate.now().plusDays(1))
            .status(BookingStatus.CONFIRMED).build());
        BookingDetail first = details.save(BookingDetail.builder().booking(booking).room(sameType.get(0))
            .pricePerNight(new BigDecimal("500000")).build());
        BookingDetail second = details.save(BookingDetail.builder().booking(booking).room(sameType.get(1))
            .pricePerNight(new BigDecimal("500000")).build());

        mvc.perform(post("/reception/check-in/{id}", booking.getId()).with(csrf())
                .param("identityCard", "MULTI-ROOM-001")
                .param("detailIds", first.getId().toString(), second.getId().toString())
                .param("roomIds", sameType.get(0).getId().toString(), sameType.get(0).getId().toString()))
            .andExpect(redirectedUrl("/reception/bookings"));
        assertThat(bookings.findById(booking.getId()).orElseThrow().getStatus()).isEqualTo(BookingStatus.CONFIRMED);

        mvc.perform(post("/reception/check-in/{id}", booking.getId()).with(csrf())
                .param("identityCard", "MULTI-ROOM-001")
                .param("detailIds", first.getId().toString(), second.getId().toString())
                .param("roomIds", sameType.get(0).getId().toString(), sameType.get(1).getId().toString()))
            .andExpect(redirectedUrl("/reception/bookings"));
        assertThat(details.findByBookingId(booking.getId())).allMatch(d -> "CHECKED_IN".equals(d.getStatus()));
        mvc.perform(post("/reception/check-out/{id}", booking.getId()).with(csrf())
                .param("paymentMethod", "BANK_TRANSFER"))
            .andExpect(redirectedUrl("/reception/invoices/" + booking.getId() + "/print?autoPrint=true"));
        assertThat(details.findByBookingId(booking.getId())).allMatch(d -> "CHECKED_OUT".equals(d.getStatus()));
        assertThat(sameType).allSatisfy(r -> {
            Room updated = rooms.findById(r.getId()).orElseThrow();
            assertThat(updated.getStatus()).isEqualTo(RoomStatus.AVAILABLE);
            assertThat(updated.getCleaningStatus()).isEqualTo(CleaningStatus.CLEANING);
        });
    }
}
