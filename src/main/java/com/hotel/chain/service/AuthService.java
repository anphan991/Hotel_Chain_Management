package com.hotel.chain.service;

import com.hotel.chain.dto.request.RegisterRequest;
import com.hotel.chain.entity.Account;

public interface AuthService {
    Account registerCustomer(RegisterRequest request);
}
