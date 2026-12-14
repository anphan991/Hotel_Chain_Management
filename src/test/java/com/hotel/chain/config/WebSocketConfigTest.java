package com.hotel.chain.config;

import com.hotel.chain.entity.Account;
import com.hotel.chain.entity.HotelBranch;
import com.hotel.chain.entity.enums.Role;
import com.hotel.chain.security.CustomUserDetails;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class WebSocketConfigTest {
    @Test
    void receptionCanSubscribeOnlyToItsOwnBranch() {
        ChannelRegistration registration = mock(ChannelRegistration.class);
        new WebSocketConfig().configureClientInboundChannel(registration);
        var captor = org.mockito.ArgumentCaptor.forClass(ChannelInterceptor.class);
        verify(registration).interceptors(captor.capture());
        ChannelInterceptor guard = captor.getValue();

        HotelBranch branch = new HotelBranch();
        branch.setId(7L);
        Account account = Account.builder().username("reception")
            .role(Role.ROLE_RECEPTIONIST).branch(branch).isActive(true).build();
        account.setId(42L);
        CustomUserDetails user = new CustomUserDetails(account);
        var authentication = new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities());
        MessageChannel channel = mock(MessageChannel.class);

        assertThatCode(() -> guard.preSend(subscribe("/topic/branch/7/rooms", authentication), channel))
            .doesNotThrowAnyException();
        assertThatThrownBy(() -> guard.preSend(subscribe("/topic/branch/8/rooms", authentication), channel))
            .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> guard.preSend(subscribe("/topic/branch/7/notifications", null), channel))
            .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void housekeeperCanSubscribeOnlyToOwnBranchRooms() {
        ChannelRegistration registration = mock(ChannelRegistration.class);
        new WebSocketConfig().configureClientInboundChannel(registration);
        var captor = org.mockito.ArgumentCaptor.forClass(ChannelInterceptor.class);
        verify(registration).interceptors(captor.capture());
        ChannelInterceptor guard = captor.getValue();

        HotelBranch branch = new HotelBranch();
        branch.setId(7L);
        Account account = Account.builder().username("housekeeper")
            .role(Role.ROLE_HOUSEKEEPER).branch(branch).isActive(true).build();
        account.setId(43L);
        CustomUserDetails user = new CustomUserDetails(account);
        var authentication = new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities());
        MessageChannel channel = mock(MessageChannel.class);

        assertThatCode(() -> guard.preSend(subscribe("/topic/branch/7/rooms", authentication), channel))
            .doesNotThrowAnyException();
        assertThatThrownBy(() -> guard.preSend(subscribe("/topic/branch/8/rooms", authentication), channel))
            .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> guard.preSend(subscribe("/topic/branch/7/notifications", authentication), channel))
            .isInstanceOf(AccessDeniedException.class);
    }

    private Message<byte[]> subscribe(String destination, UsernamePasswordAuthenticationToken user) {
        StompHeaderAccessor headers = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
        headers.setDestination(destination);
        headers.setUser(user);
        return MessageBuilder.createMessage(new byte[0], headers.getMessageHeaders());
    }
}
