package com.texcompiler.controller;

import com.texcompiler.dto.UserRegistrationDto;
import com.texcompiler.service.UserService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class AuthController {

  @Autowired private UserService userService;

  @GetMapping("/login")
  public String showLoginForm() {
    return "login";
  }

  @GetMapping("/register")
  public String showRegistrationForm(Model model) {
    model.addAttribute("user", new UserRegistrationDto());
    return "register";
  }

  @PostMapping("/register")
  public String registerUser(
      @Valid @ModelAttribute("user") UserRegistrationDto registrationDto,
      BindingResult result,
      Model model) {
    if (result.hasErrors()) {
      return "register";
    }

    if (!registrationDto.getPassword().equals(registrationDto.getConfirmPassword())) {
      result.rejectValue("confirmPassword", "error.user", "Passwords do not match");
      return "register";
    }

    try {
      userService.registerUser(
          registrationDto.getUsername(), registrationDto.getEmail(), registrationDto.getPassword());
      return "redirect:/login?success";
    } catch (RuntimeException e) {
      model.addAttribute("error", e.getMessage());
      return "register";
    }
  }
}
