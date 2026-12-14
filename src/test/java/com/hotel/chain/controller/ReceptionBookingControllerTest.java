package com.hotel.chain.controller;

import com.hotel.chain.entity.Account;
import com.hotel.chain.entity.Booking;
import com.hotel.chain.entity.Customer;
import com.hotel.chain.entity.Invoice;
import com.hotel.chain.entity.Room;
import com.hotel.chain.entity.enums.InvoiceStatus;
import com.hotel.chain.entity.enums.PaymentMethod;
import com.hotel.chain.entity.enums.PaymentStatus;
import com.hotel.chain.entity.enums.RoomStatus;
import com.hotel.chain.entity.enums.TransactionType;
import com.hotel.chain.entity.enums.VipRank;
import com.hotel.chain.repository.AccountRepository;
import com.hotel.chain.repository.BookingDetailRepository;
import com.hotel.chain.repository.BookingRepository;
import com.hotel.chain.repository.CustomerRepository;
import com.hotel.chain.repository.InvoiceRepository;
import com.hotel.chain.repository.PaymentRepository;
import com.hotel.chain.repository.RoomRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ReceptionBookingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private BookingDetailRepository bookingDetailRepository;

    @Autowired
    private InvoiceRepository invoiceRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Test
    @DisplayName("Bàn lễ tân mở dashboard thật thay vì chuyển hướng sang danh sách đơn")
    @WithUserDetails(value = "reception_hn", userDetailsServiceBeanName = "customUserDetailsService")
    void receptionistCanViewDashboard() throws Exception {
        mockMvc.perform(get("/reception/dashboard"))
            .andExpect(status().isOk())
            .andExpect(view().name("reception/dashboard"))
            .andExpect(model().attributeExists("dashboard", "recentBookings", "branchName", "staffName"))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Tình hình vận hành hôm nay")));
    }

    @Test
    @DisplayName("FO06: Lễ tân xem danh sách đơn thuộc đúng chi nhánh")
    @WithUserDetails(value = "reception_hn", userDetailsServiceBeanName = "customUserDetailsService")
    void receptionistCanViewBranchBookings() throws Exception {
        mockMvc.perform(get("/reception/bookings"))
            .andExpect(status().isOk())
            .andExpect(view().name("reception/bookings"))
            .andExpect(model().attributeExists("bookingPage", "branchName", "staffName"))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Danh sách đơn")));
    }

    @Test
    @DisplayName("UC21: Lễ tân tạo đơn Walk-in, gắn khách và giữ phòng")
    @WithUserDetails(value = "reception_hn", userDetailsServiceBeanName = "customUserDetailsService")
    void receptionistCanCreateWalkInBooking() throws Exception {
        Account receptionist = accountRepository.findByUsername("reception_hn").orElseThrow();
        Room availableRoom = roomRepository.findByBranchIdAndStatus(
            receptionist.getBranch().getId(),
            RoomStatus.AVAILABLE
        ).stream().findFirst().orElseThrow();
        LocalDate checkIn = LocalDate.now().plusDays(1);
        LocalDate checkOut = checkIn.plusDays(2);

        mockMvc.perform(post("/reception/walk-in")
                .with(csrf())
                .param("checkInDate", checkIn.toString())
                .param("checkOutDate", checkOut.toString())
                .param("roomId", availableRoom.getId().toString())
                .param("fullName", "Nguyễn Khách Walk-in")
                .param("identityCard", "WI-TEST-0001")
                .param("phone", "0909000001")
                .param("email", "walkin.test@utehotel.local")
                .param("depositAmount", "500000")
                .param("paymentMethod", "CASH")
                .param("notes", "Khách đến trực tiếp tại quầy"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrlPattern("/reception/bookings?created=WI-*-*"));

        Booking savedBooking = bookingRepository.findAll().stream()
            .filter(booking -> "WI-TEST-0001".equals(booking.getCustomer().getIdentityCard()))
            .findFirst()
            .orElseThrow();

        assertThat(savedBooking.getBookingChannel()).isEqualTo("DIRECT");
        assertThat(savedBooking.getCreatedByStaff().getId()).isEqualTo(receptionist.getId());
        assertThat(savedBooking.getDepositAmount()).isEqualByComparingTo("500000");
        assertThat(savedBooking.getNotes()).contains("CASH");
        assertThat(bookingDetailRepository.findByBookingId(savedBooking.getId())).singleElement().satisfies(detail -> {
            assertThat(detail.getRoom().getId()).isEqualTo(availableRoom.getId());
            assertThat(detail.getPricePerNight()).isEqualByComparingTo(availableRoom.getRoomType().getBasePrice());
            assertThat(detail.getStatus()).isEqualTo("BOOKED");
        });
        Invoice invoice = invoiceRepository.findByBookingId(savedBooking.getId()).orElseThrow();
        assertThat(invoice.getStatus()).isEqualTo(InvoiceStatus.PARTIALLY_PAID);
        assertThat(invoice.getRemainingAmount())
            .isEqualByComparingTo(savedBooking.getTotalAmount().subtract(savedBooking.getDepositAmount()));
        assertThat(paymentRepository.findByInvoiceIdOrderByPaymentTimeDesc(invoice.getId()))
            .singleElement().satisfies(payment -> {
                assertThat(payment.getAmount()).isEqualByComparingTo("500000");
                assertThat(payment.getPaymentMethod()).isEqualTo(PaymentMethod.CASH);
                assertThat(payment.getTransactionType()).isEqualTo(TransactionType.DEPOSIT);
                assertThat(payment.getPaymentStatus()).isEqualTo(PaymentStatus.SUCCESS);
                assertThat(payment.getReceivedByStaff().getId()).isEqualTo(receptionist.getId());
            });
        assertThat(roomRepository.findById(availableRoom.getId()).orElseThrow().getStatus())
            .isEqualTo(RoomStatus.RESERVED);
    }

    @Test
    @DisplayName("UC21: Form Walk-in từ chối ngày trả không sau ngày nhận")
    @WithUserDetails(value = "reception_hn", userDetailsServiceBeanName = "customUserDetailsService")
    void walkInFormRejectsInvalidStayDates() throws Exception {
        Account receptionist = accountRepository.findByUsername("reception_hn").orElseThrow();
        Room availableRoom = roomRepository.findByBranchIdAndStatus(
            receptionist.getBranch().getId(),
            RoomStatus.AVAILABLE
        ).stream().findFirst().orElseThrow();
        LocalDate sameDay = LocalDate.now().plusDays(2);

        mockMvc.perform(post("/reception/walk-in")
                .with(csrf())
                .param("checkInDate", sameDay.toString())
                .param("checkOutDate", sameDay.toString())
                .param("roomId", availableRoom.getId().toString())
                .param("fullName", "Khách Sai Ngày")
                .param("identityCard", "WI-INVALID-DATE")
                .param("phone", "0909000002")
                .param("depositAmount", "0")
                .param("paymentMethod", "CASH"))
            .andExpect(status().isOk())
            .andExpect(view().name("reception/walk-in"))
            .andExpect(model().attributeHasFieldErrors("walkInBookingRequest", "checkOutDate"));
    }

    @Test
    @DisplayName("Walk-in cho phép hai khách có CCCD khác nhau dùng chung số điện thoại")
    @WithUserDetails(value = "reception_hn", userDetailsServiceBeanName = "customUserDetailsService")
    void walkInResolvesCustomerByIdentityWhenPhoneIsShared() throws Exception {
        Account receptionist = accountRepository.findByUsername("reception_hn").orElseThrow();
        Room availableRoom = roomRepository.findByBranchIdAndStatus(
            receptionist.getBranch().getId(), RoomStatus.AVAILABLE
        ).stream().findFirst().orElseThrow();
        LocalDate checkIn = LocalDate.now().plusDays(1);

        mockMvc.perform(post("/reception/walk-in")
                .with(csrf())
                .param("checkInDate", checkIn.toString())
                .param("checkOutDate", checkIn.plusDays(1).toString())
                .param("roomId", availableRoom.getId().toString())
                .param("fullName", "Khách dùng chung số")
                .param("identityCard", "SHARED-PHONE-001")
                .param("phone", "0912345678")
                .param("depositAmount", "0")
                .param("paymentMethod", "CASH"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrlPattern("/reception/bookings?created=WI-*-*"));

        Customer newCustomer = customerRepository.findByIdentityCard("SHARED-PHONE-001").orElseThrow();
        assertThat(newCustomer.getPhone()).isEqualTo("0912345678");
        assertThat(newCustomer.getEmail()).startsWith("walkin-").endsWith("@guest.utehotel.local");
        assertThat(customerRepository.findByIdentityCard("001200000123")).isPresent();

        Booking booking = bookingRepository.findAll().stream()
            .filter(candidate -> newCustomer.getId().equals(candidate.getCustomer().getId()))
            .findFirst().orElseThrow();
        Invoice invoice = invoiceRepository.findByBookingId(booking.getId()).orElseThrow();
        assertThat(invoice.getStatus()).isEqualTo(InvoiceStatus.UNPAID);
        assertThat(invoice.getRemainingAmount()).isEqualByComparingTo(booking.getTotalAmount());
        assertThat(paymentRepository.findByInvoiceIdOrderByPaymentTimeDesc(invoice.getId())).isEmpty();
    }

    @Test
    @WithUserDetails(value = "reception_hn", userDetailsServiceBeanName = "customUserDetailsService")
    void walkInKeepsExistingCustomerEmailAndVipRankWhenDepositCoversTheStay() throws Exception {
        Account receptionist = accountRepository.findByUsername("reception_hn").orElseThrow();
        Room room = roomRepository.findByBranchIdAndStatus(receptionist.getBranch().getId(), RoomStatus.AVAILABLE)
            .stream().findFirst().orElseThrow();
        Customer customer = customerRepository.save(Customer.builder()
            .identityCard("WI-PASSPORT-01").fullName("Khách cũ").phone("0909000003")
            .email("returning@example.test").vipRank(VipRank.GOLD).build());
        LocalDate checkIn = LocalDate.now().plusDays(1);

        mockMvc.perform(post("/reception/walk-in")
                .with(csrf())
                .param("checkInDate", checkIn.toString())
                .param("checkOutDate", checkIn.plusDays(1).toString())
                .param("roomId", room.getId().toString())
                .param("fullName", "Khách quay lại")
                .param("identityCard", "wi-passport-01")
                .param("phone", "0909000004")
                .param("depositAmount", room.getRoomType().getBasePrice().toPlainString())
                .param("paymentMethod", "CASH"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrlPattern("/reception/bookings?created=WI-*-*"));

        Booking booking = bookingRepository.findAll().stream()
            .filter(candidate -> customer.getId().equals(candidate.getCustomer().getId()))
            .findFirst().orElseThrow();
        assertThat(booking.getCustomer().getFullName()).isEqualTo("Khách quay lại");
        assertThat(booking.getCustomer().getPhone()).isEqualTo("0909000004");
        assertThat(booking.getCustomer().getEmail()).isEqualTo("returning@example.test");
        assertThat(booking.getCustomer().getVipRank()).isEqualTo(VipRank.GOLD);
        Invoice invoice = invoiceRepository.findByBookingId(booking.getId()).orElseThrow();
        assertThat(invoice.getStatus()).isEqualTo(InvoiceStatus.PAID);
        assertThat(invoice.getRemainingAmount()).isZero();
    }

    @Test
    @DisplayName("Khách hàng không được truy cập Bàn lễ tân")
    @WithUserDetails(value = "customer1", userDetailsServiceBeanName = "customUserDetailsService")
    void customerCannotAccessReceptionDesk() throws Exception {
        mockMvc.perform(get("/reception/bookings"))
            .andExpect(status().isForbidden());
    }
}
