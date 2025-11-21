package ca.yorku.itec4020.auth.controller;

import ca.yorku.itec4020.auth.dto.*;
import ca.yorku.itec4020.auth.service.AuthService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class AuthPageController {
    private final AuthService authService;

    public AuthPageController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/signup")
    public String showSignupForm(Model model) {
        if (!model.containsAttribute("form")) {
            model.addAttribute("form", new SignupForm());
        }
        return "signup";
    }

    @PostMapping("/signup")
    public String handleSignup(@Valid @ModelAttribute("form") SignupForm form,
                               BindingResult bindingResult,
                               Model model) {
        if (bindingResult.hasErrors()) {
            return "signup";
        }
        try {
            SignupRequest req = new SignupRequest(
                    form.getUsername(),
                    form.getPassword(),
                    form.getFirstName(),
                    form.getLastName(),
                    form.getStreet(),
                    form.getStreetNumber(),
                    form.getCity(),
                    form.getCountry(),
                    form.getPostalCode()
            );
            authService.signup(req);
            return "redirect:/signup-success";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("error", ex.getMessage());
            return "signup";
        }
    }

    @GetMapping("/signup-success")
    public String signupSuccess() {
        return "signup-success";
    }

    @GetMapping("/signin")
    public String showSigninForm(Model model) {
        if (!model.containsAttribute("signin")) {
            model.addAttribute("signin", new SigninForm());
        }
        if (!model.containsAttribute("forgot")) {
            model.addAttribute("forgot", new ForgotPasswordForm());
        }
        return "signin";
    }

    @PostMapping("/signin")
    public String handleSignin(@Valid @ModelAttribute("signin") SigninForm form,
                               BindingResult bindingResult,
                               Model model,
                               HttpSession session) {
        model.addAttribute("forgot", new ForgotPasswordForm());
        if (bindingResult.hasErrors()) {
            return "signin";
        }
        try {
            SigninRequest req = new SigninRequest(form.getUsername(), form.getPassword());
            AuthResponse res = authService.signin(req);
            session.setAttribute("username", res.username());
            session.setAttribute("userId", res.userId());
            session.setAttribute("role", res.role());
            session.setAttribute("token", res.token());
            return "redirect:/signin-success";
        } catch (BadCredentialsException ex) {
            model.addAttribute("error", ex.getMessage());
            return "signin";
        }
    }

    @GetMapping("/signin-success")
    public String signinSuccess() {
        return "signin-success";
    }

    @PostMapping("/forgot-password")
    public String handleForgotPassword(@Valid @ModelAttribute("forgot") ForgotPasswordForm form,
                                       BindingResult bindingResult,
                                       Model model) {
        model.addAttribute("signin", new SigninForm());
        if (bindingResult.hasErrors()) {
            return "signin";
        }
        if (!form.getNewPassword().equals(form.getConfirmPassword())) {
            bindingResult.rejectValue("confirmPassword", "mismatch", "Passwords do not match");
            return "signin";
        }
        try {
            authService.resetPassword(form.getUsername(), form.getNewPassword());
            model.addAttribute("success", "Password updated. You can sign in now.");
            model.addAttribute("forgot", new ForgotPasswordForm());
        } catch (IllegalArgumentException ex) {
            model.addAttribute("error", ex.getMessage());
        }
        return "signin";
    }
}
