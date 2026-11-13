package com.hotel.chain.controller.web.pub;

import com.hotel.chain.repository.HotelBranchRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    private final HotelBranchRepository branchRepository;

    public HomeController(HotelBranchRepository branchRepository) {
        this.branchRepository = branchRepository;
    }

    @GetMapping({"/", "/index", "/home"})
    public String home(Model model) {
        model.addAttribute("pageTitle", "Hệ Thống Chuỗi Khách Sạn Cao Cấp");
        model.addAttribute("branches", branchRepository.findByIsActiveTrue());
        return "public/index";
    }
}
