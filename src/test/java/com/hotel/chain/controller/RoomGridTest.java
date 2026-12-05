package com.hotel.chain.controller;

import com.hotel.chain.entity.Room;
import com.hotel.chain.entity.enums.CleaningStatus;
import com.hotel.chain.entity.enums.RoomStatus;
import com.hotel.chain.repository.AccountRepository;
import com.hotel.chain.repository.RoomRepository;
import com.hotel.chain.service.RoomGridService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class RoomGridTest {
    @Autowired MockMvc mvc;
    @Autowired RoomRepository rooms;
    @Autowired AccountRepository accounts;
    @Autowired RoomGridService grid;

    @Test
    @WithUserDetails(value = "reception_hn", userDetailsServiceBeanName = "customUserDetailsService")
    void gridShowsCurrentBranchRoomsAndUsefulStateLabels() throws Exception {
        Long branchId = accounts.findByUsername("reception_hn").orElseThrow().getBranch().getId();
        assertThat(grid.roomsByFloor(branchId).get(2))
            .extracting(RoomGridService.RoomCard::label)
            .contains("Đã đặt", "Đang ở");
        mvc.perform(get("/reception/room-grid"))
            .andExpect(status().isOk())
            .andExpect(view().name("reception/room-grid"))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Sơ đồ phòng theo tầng")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("id=\"reception-main\"")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("data-branch-id=\"" + branchId + "\"")));
        mvc.perform(get("/reception/room-grid/data"))
            .andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("\"number\":\"201\"")))
            .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("\"number\":\"V01\""))));
    }

    @Test
    @WithUserDetails(value = "reception_hn", userDetailsServiceBeanName = "customUserDetailsService")
    void cleaningCanFinishOnlyForWaitingRoomInOwnBranch() throws Exception {
        Long branchId = accounts.findByUsername("reception_hn").orElseThrow().getBranch().getId();
        Room room = rooms.findByBranchIdAndRoomNumber(branchId, "101").orElseThrow();
        room.setCleaningStatus(CleaningStatus.CLEANING);
        rooms.save(room);

        mvc.perform(post("/reception/room-grid/{id}/clean", room.getId()).with(csrf()))
            .andExpect(status().is3xxRedirection())
            .andExpect(flash().attributeExists("success"));
        assertThat(rooms.findById(room.getId()).orElseThrow().getCleaningStatus()).isEqualTo(CleaningStatus.CLEAN);

        Room occupied = rooms.findByBranchIdAndRoomNumber(branchId, "202").orElseThrow();
        assertThat(occupied.getStatus()).isEqualTo(RoomStatus.OCCUPIED);
        mvc.perform(post("/reception/room-grid/{id}/clean", occupied.getId()).with(csrf()))
            .andExpect(flash().attributeExists("error"));
        assertThat(rooms.findById(occupied.getId()).orElseThrow().getCleaningStatus()).isEqualTo(CleaningStatus.CLEAN);

        Long otherBranchId = accounts.findByUsername("reception_dn").orElseThrow().getBranch().getId();
        Room other = rooms.findByBranchIdAndRoomNumber(otherBranchId, "101").orElseThrow();
        other.setCleaningStatus(CleaningStatus.CLEANING);
        rooms.save(other);
        mvc.perform(post("/reception/room-grid/{id}/clean", other.getId()).with(csrf()))
            .andExpect(flash().attributeExists("error"));
        assertThat(rooms.findById(other.getId()).orElseThrow().getCleaningStatus()).isEqualTo(CleaningStatus.CLEANING);
    }

    @Test
    @WithUserDetails(value = "customer1", userDetailsServiceBeanName = "customUserDetailsService")
    void customerCannotReadReceptionGrid() throws Exception {
        mvc.perform(get("/reception/room-grid/data"))
            .andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @EnumSource(value = CleaningStatus.class, names = {"DIRTY", "CLEANING"})
    @WithUserDetails(value = "housekeeper_hn", userDetailsServiceBeanName = "customUserDetailsService")
    void housekeeperSeesAndCompletesOnlyWaitingRoomsInOwnBranch(CleaningStatus waitingStatus) throws Exception {
        Long branchId = accounts.findByUsername("housekeeper_hn").orElseThrow().getBranch().getId();
        Long otherBranchId = accounts.findByUsername("reception_dn").orElseThrow().getBranch().getId();
        Room waiting = rooms.findByBranchIdAndRoomNumber(branchId, "101").orElseThrow();
        Room occupied = rooms.findByBranchIdAndRoomNumber(branchId, "202").orElseThrow();
        Room clean = rooms.findByBranchIdAndRoomNumber(branchId, "102").orElseThrow();
        Room otherBranch = rooms.findByBranchIdAndRoomNumber(otherBranchId, "101").orElseThrow();
        waiting.setCleaningStatus(waitingStatus);
        occupied.setCleaningStatus(CleaningStatus.CLEANING);
        otherBranch.setCleaningStatus(CleaningStatus.CLEANING);

        mvc.perform(get("/housekeeping/dashboard").locale(Locale.forLanguageTag("vi")))
            .andExpect(status().isOk())
            .andExpect(view().name("housekeeping/dashboard"))
            .andExpect(content().string(containsString(cleaningAction(waiting))))
            .andExpect(content().string(containsString("name=\"_csrf\"")))
            .andExpect(content().string(not(containsString(cleaningAction(occupied)))))
            .andExpect(content().string(not(containsString(cleaningAction(clean)))))
            .andExpect(content().string(not(containsString(cleaningAction(otherBranch)))));

        mvc.perform(post(cleaningAction(waiting))).andExpect(status().isForbidden());
        mvc.perform(post(cleaningAction(waiting)).with(csrf()))
            .andExpect(redirectedUrl("/housekeeping/dashboard"))
            .andExpect(flash().attribute("cleaningCompleted", true));
        mvc.perform(get("/housekeeping/dashboard").locale(Locale.forLanguageTag("vi")))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Hiện không có phòng nào chờ dọn.")));
        assertThat(rooms.findById(waiting.getId()).orElseThrow().getCleaningStatus()).isEqualTo(CleaningStatus.CLEAN);

        for (Room unavailable : new Room[] {waiting, occupied, otherBranch}) {
            mvc.perform(post(cleaningAction(unavailable)).with(csrf()))
                .andExpect(redirectedUrl("/housekeeping/dashboard"))
                .andExpect(flash().attributeExists("cleaningError"));
        }
        assertThat(rooms.findById(otherBranch.getId()).orElseThrow().getCleaningStatus())
            .isEqualTo(CleaningStatus.CLEANING);
    }

    @Test
    @WithUserDetails(value = "customer1", userDetailsServiceBeanName = "customUserDetailsService")
    void customerCannotAccessHousekeeping() throws Exception {
        mvc.perform(get("/housekeeping/dashboard")).andExpect(status().isForbidden());
        mvc.perform(post("/housekeeping/rooms/1/clean").with(csrf())).andExpect(status().isForbidden());
    }

    private String cleaningAction(Room room) {
        return "/housekeeping/rooms/" + room.getId() + "/clean";
    }
}
