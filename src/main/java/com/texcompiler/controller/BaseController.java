package com.texcompiler.controller;

import org.springframework.security.core.Authentication;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ModelAttribute;

public class BaseController {

  @ModelAttribute
  public void addCommonAttributes(Model model, Authentication authentication) {
    if (authentication != null && authentication.isAuthenticated()) {
      model.addAttribute("username", authentication.getName());
      model.addAttribute("isAuthenticated", true);
    } else {
      model.addAttribute("username", "Guest");
      model.addAttribute("isAuthenticated", false);
    }
  }
}
