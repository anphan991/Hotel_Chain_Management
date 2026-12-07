package com.hotel.chain.controller;

import com.hotel.chain.entity.Account;
import com.hotel.chain.entity.enums.Role;
import com.hotel.chain.repository.AccountRepository;
import com.hotel.chain.security.CustomUserDetails;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ManagerStaffControllerTest {
    private static final String STAFF = "/manager/staff";
    private static final String USERNAME = "new-staff";
    private static final String PASSWORD = "TemporaryPassword70";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private AccountRepository accounts;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    @WithUserDetails("manager_hn")
    void rendersListAndFormsForOwnBranch() throws Exception {
        Account staff = account("reception_hn");
        mvc.perform(get(STAFF).param("branchId", account("reception_dn").getBranch().getId().toString()))
            .andExpect(status().isOk())
            .andExpect(view().name("manager/staff/list"))
            .andExpect(content().string(containsString("reception_hn")))
            .andExpect(content().string(not(containsString("reception_dn"))));

        mvc.perform(get(STAFF + "/new"))
            .andExpect(status().isOk())
            .andExpect(view().name("manager/staff/form"))
            .andExpect(content().string(containsString("ROLE_RECEPTIONIST")))
            .andExpect(content().string(not(containsString("value=\"ROLE_ADMIN\""))));

        mvc.perform(get(STAFF + "/{id}/edit", staff.getId()))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("reception_hn")))
            .andExpect(content().string(not(containsString(staff.getPasswordHash()))));
    }

    @Test
    @WithUserDetails("manager_hn")
    void createsStaffInManagersBranchAndHashesPassword() throws Exception {
        mvc.perform(staffForm(post(STAFF), USERNAME, Role.ROLE_RECEPTIONIST)
                .param("branchId", account("reception_dn").getBranch().getId().toString())
                .param("initialPassword", PASSWORD))
            .andExpect(redirectedUrl(STAFF));

        Account staff = account(USERNAME);
        assertThat(staff.getBranch().getId()).isEqualTo(account("manager_hn").getBranch().getId());
        assertThat(staff.getRole()).isEqualTo(Role.ROLE_RECEPTIONIST);
        assertThat(passwordEncoder.matches(PASSWORD, staff.getPasswordHash())).isTrue();
    }

    @Test
    @WithUserDetails("manager_hn")
    void editsStaffAndCanResetPassword() throws Exception {
        Account staff = account("reception_hn");
        Long branchId = staff.getBranch().getId();
        mvc.perform(staffForm(post(STAFF + "/{id}/edit", staff.getId()), staff.getUsername(), Role.ROLE_HOUSEKEEPER)
                .param("initialPassword", PASSWORD))
            .andExpect(redirectedUrl(STAFF));

        Account updated = account(staff.getUsername());
        assertThat(updated.getFullName()).isEqualTo("Nhân viên UC21");
        assertThat(updated.getRole()).isEqualTo(Role.ROLE_HOUSEKEEPER);
        assertThat(updated.getBranch().getId()).isEqualTo(branchId);
        assertThat(passwordEncoder.matches(PASSWORD, updated.getPasswordHash())).isTrue();
    }

    @Test
    @WithUserDetails("manager_hn")
    void locksAndUnlocksStaff() throws Exception {
        Account staff = account("reception_hn");
        mvc.perform(post(STAFF + "/{id}/toggle-active", staff.getId()).with(csrf()))
            .andExpect(redirectedUrl(STAFF));
        assertThat(account(staff.getUsername()).getIsActive()).isFalse();

        mvc.perform(post(STAFF + "/{id}/toggle-active", staff.getId()).with(csrf()))
            .andExpect(redirectedUrl(STAFF));
        assertThat(account(staff.getUsername()).getIsActive()).isTrue();
    }

    @Test
    void lockedStaffLosesExistingSessionOnNextRequest() throws Exception {
        Account staff = account("reception_hn");
        MockHttpSession session = sessionFor(staff);
        mvc.perform(get("/reception/dashboard").session(session)).andExpect(status().isOk());

        staff.setIsActive(false);
        accounts.flush();
        mvc.perform(get("/reception/dashboard").session(session))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrlPattern("**/login"));
        assertThat(session.isInvalid()).isTrue();
    }

    @Test
    void roleChangeInvalidatesStaffSessionOnNextRequest() throws Exception {
        Account staff = account("reception_hn");
        MockHttpSession session = sessionFor(staff);

        staff.setRole(Role.ROLE_HOUSEKEEPER);
        accounts.flush();
        mvc.perform(get("/reception/dashboard").session(session))
            .andExpect(redirectedUrlPattern("**/login"));
        assertThat(session.isInvalid()).isTrue();
        mvc.perform(get("/reception/dashboard").session(sessionFor(staff))).andExpect(status().isForbidden());
        mvc.perform(get("/housekeeping/dashboard").session(sessionFor(staff))).andExpect(status().isOk());
    }

    @Test
    void branchReassignmentInvalidatesManagerSessionOnNextRequest() throws Exception {
        Account manager = account("manager_hn");
        MockHttpSession session = sessionFor(manager);
        mvc.perform(get(STAFF).session(session)).andExpect(status().isOk());

        manager.setBranch(account("manager_dn").getBranch());
        accounts.flush();
        mvc.perform(get(STAFF).session(session)).andExpect(redirectedUrlPattern("**/login"));
        assertThat(session.isInvalid()).isTrue();
        mvc.perform(get(STAFF).session(sessionFor(manager)))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("reception_dn")))
            .andExpect(content().string(not(containsString("reception_hn"))));
    }

    @Test
    @WithUserDetails("manager_hn")
    void deniesCrossBranchAndProtectedAccounts() throws Exception {
        Long otherStaffId = account("reception_dn").getId();
        mvc.perform(get(STAFF + "/{id}/edit", otherStaffId)).andExpect(status().isForbidden());
        mvc.perform(post(STAFF + "/{id}/edit", otherStaffId).with(csrf()))
            .andExpect(status().isForbidden());
        mvc.perform(post(STAFF + "/{id}/toggle-active", otherStaffId).with(csrf()))
            .andExpect(status().isForbidden());
        mvc.perform(post(STAFF + "/{id}/toggle-active", account("manager_hn").getId()).with(csrf()))
            .andExpect(status().isForbidden());
        assertThat(account("reception_dn").getIsActive()).isTrue();
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = {"ROLE_ADMIN", "ROLE_MANAGER", "ROLE_CUSTOMER"})
    @WithUserDetails("manager_hn")
    void rejectsPrivilegedAndNonStaffRolesOnCreateAndUpdate(Role role) throws Exception {
        mvc.perform(staffForm(post(STAFF), USERNAME, role).param("initialPassword", PASSWORD))
            .andExpect(status().isForbidden());
        Account staff = account("reception_hn");
        mvc.perform(staffForm(post(STAFF + "/{id}/edit", staff.getId()), staff.getUsername(), role))
            .andExpect(status().isForbidden());
        assertThat(accounts.findByUsername(USERNAME)).isEmpty();
        assertThat(account("reception_hn").getRole()).isEqualTo(Role.ROLE_RECEPTIONIST);
    }

    @Test
    @WithUserDetails("manager_hn")
    void reportsDuplicateUsernameAndEmailWithoutExposingPassword() throws Exception {
        mvc.perform(staffForm(post(STAFF), "RECEPTION_HN", Role.ROLE_RECEPTIONIST)
                .param("initialPassword", PASSWORD))
            .andExpect(model().attributeHasFieldErrors("staffForm", "username"))
            .andExpect(content().string(not(containsString(PASSWORD))));

        mvc.perform(post(STAFF).with(csrf())
                .param("username", USERNAME)
                .param("fullName", "Nhân viên UC21")
                .param("email", account("reception_dn").getEmail())
                .param("role", Role.ROLE_HOUSEKEEPER.name())
                .param("initialPassword", PASSWORD))
            .andExpect(model().attributeHasFieldErrors("staffForm", "email"));
    }

    @Test
    @WithUserDetails("reception_hn")
    void deniesStaffAccessToManagementPage() throws Exception {
        mvc.perform(get(STAFF)).andExpect(status().isForbidden());
    }

    @Test
    @WithUserDetails("manager_hn")
    void rejectsStateChangesWithoutCsrfAndRequiresInitialPassword() throws Exception {
        Account staff = account("reception_hn");
        mvc.perform(post(STAFF + "/{id}/toggle-active", staff.getId())).andExpect(status().isForbidden());
        assertThat(account(staff.getUsername()).getIsActive()).isTrue();

        mvc.perform(staffForm(post(STAFF), USERNAME, Role.ROLE_RECEPTIONIST))
            .andExpect(status().isOk())
            .andExpect(model().attributeHasErrors("staffForm"));
        assertThat(accounts.findByUsername(USERNAME)).isEmpty();
    }

    private MockHttpSession sessionFor(Account account) {
        CustomUserDetails principal = new CustomUserDetails(account);
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
            new SecurityContextImpl(UsernamePasswordAuthenticationToken.authenticated(
                principal, null, principal.getAuthorities())));
        return session;
    }

    private Account account(String username) {
        return accounts.findByUsername(username).orElseThrow();
    }

    private MockHttpServletRequestBuilder staffForm(MockHttpServletRequestBuilder request, String username, Role role) {
        return request.with(csrf())
            .param("username", username)
            .param("fullName", "Nhân viên UC21")
            .param("email", "staff-uc21@example.com")
            .param("role", role.name())
            .param("isActive", "true");
    }
}
