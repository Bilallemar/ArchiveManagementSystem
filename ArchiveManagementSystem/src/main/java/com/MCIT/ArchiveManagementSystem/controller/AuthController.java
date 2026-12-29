
package com.MCIT.ArchiveManagementSystem.controller;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.MCIT.ArchiveManagementSystem.dtos.UserDTO;
import com.MCIT.ArchiveManagementSystem.models.AppRole;
import com.MCIT.ArchiveManagementSystem.models.Management;
import com.MCIT.ArchiveManagementSystem.models.Role;
import com.MCIT.ArchiveManagementSystem.models.User;
import com.MCIT.ArchiveManagementSystem.repositories.ManagementRepository;
import com.MCIT.ArchiveManagementSystem.repositories.RoleRepository;
import com.MCIT.ArchiveManagementSystem.repositories.UserRepository;
import com.MCIT.ArchiveManagementSystem.security.LoginAttemptService;
import com.MCIT.ArchiveManagementSystem.security.jwt.JwtUtils;
import com.MCIT.ArchiveManagementSystem.security.request.LoginRequest;
import com.MCIT.ArchiveManagementSystem.security.request.SignupRequest;
import com.MCIT.ArchiveManagementSystem.security.response.MessageResponse;
import com.MCIT.ArchiveManagementSystem.security.response.UserInfoResponse;
import com.MCIT.ArchiveManagementSystem.security.services.UserDetailsImpl;
import com.MCIT.ArchiveManagementSystem.services.TotpService;
import com.MCIT.ArchiveManagementSystem.services.UserService;
import com.MCIT.ArchiveManagementSystem.util.AuthUtil;
import com.warrenstrange.googleauth.GoogleAuthenticatorKey;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@CrossOrigin(origins = "*", maxAge = 3600)
@RequestMapping("/api/auth")
public class AuthController {
    private static final Logger logger = LoggerFactory.getLogger(FileController.class);

    @Autowired
    JwtUtils jwtUtils;

    @Autowired
    AuthenticationManager authenticationManager;

    @Autowired
    UserRepository userRepository;

    @Autowired
    RoleRepository roleRepository;

    @Autowired
    ManagementRepository managementRepository;

    @Autowired
    PasswordEncoder encoder;

    @Autowired
    UserService userService;

    @Autowired
    AuthUtil authUtil;

    @Autowired
    TotpService totpService;

    @Autowired
    LoginAttemptService loginAttempts;

    @PostMapping("/public/signin")
    public ResponseEntity<?> authenticateUser(@RequestBody LoginRequest loginRequest,
            HttpServletRequest request) {
        String attemptKey = String.valueOf(loginRequest.getUsername()).toLowerCase()
                + "|" + request.getRemoteAddr();
        if (loginAttempts.isBlocked(attemptKey)) {
            return tooManyAttempts();
        }

        Authentication authentication;
        try {
            authentication = authenticationManager
                    .authenticate(new UsernamePasswordAuthenticationToken(
                            loginRequest.getUsername(),
                            loginRequest.getPassword()));
        } catch (AuthenticationException exception) {
            loginAttempts.loginFailed(attemptKey);
            Map<String, Object> map = new HashMap<>();
            map.put("message", "Bad credentials");
            map.put("status", false);
            return new ResponseEntity<Object>(map, HttpStatus.NOT_FOUND);
        }

        loginAttempts.loginSucceeded(attemptKey);
        SecurityContextHolder.getContext().setAuthentication(authentication);

        UserDetailsImpl userDetails = (UserDetailsImpl) authentication.getPrincipal();

        // Get user from database to access management
        User user = userRepository.findByUserName(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));
        if (!user.isEnabled()) {
            Map<String, Object> map = new HashMap<>();
            map.put("message", "ستاسو حساب غیر فعال شوی دی. د مدیر سره اړیکه ونیسئ");
            map.put("status", false);
            return new ResponseEntity<Object>(map, HttpStatus.FORBIDDEN);
        }
        // Check if user has management assigned (except for ADMIN)
        boolean isAdmin = user.getRole().getRoleName().equals(AppRole.ROLE_ADMIN);

        if (user.getManagement() == null && !isAdmin) {
            Map<String, Object> map = new HashMap<>();
            map.put("message", "User is not assigned to any management department");
            map.put("status", false);
            return new ResponseEntity<Object>(map, HttpStatus.FORBIDDEN);
        }

        // 2FA users get only a temporary token until the code is verified
        if (user.isTwoFactorEnabled()) {
            return ResponseEntity.ok(Map.of(
                    "is2faRequired", true,
                    "tempToken", jwtUtils.generateTwoFactorToken(user.getUserName())));
        }

        return ResponseEntity.ok(buildLoginResponse(userDetails, user));
    }

    private ResponseEntity<?> tooManyAttempts() {
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .body(new MessageResponse("ډېرې ناسمې هڅې وشوې. ۱۵ دقیقې وروسته بیا هڅه وکړئ"));
    }

    private Map<String, Object> buildLoginResponse(UserDetailsImpl userDetails, User user) {
        // Generate JWT with management information
        String jwtToken = jwtUtils.generateTokenFromUsername(userDetails);

        List<String> roles = userDetails.getAuthorities().stream()
                .map(item -> item.getAuthority())
                .collect(Collectors.toList());

        // Build comprehensive response
        Map<String, Object> response = new HashMap<>();
        response.put("jwtToken", jwtToken);
        response.put("username", userDetails.getUsername());
        response.put("email", userDetails.getEmail());
        response.put("roles", roles);
        response.put("is2faEnabled", user.isTwoFactorEnabled());

        // Add management information if available
        if (user.getManagement() != null) {
            Map<String, Object> managementInfo = new HashMap<>();
            managementInfo.put("managementId", user.getManagement().getManagementId());
            managementInfo.put("managementName", user.getManagement().getManagementName());
            response.put("management", managementInfo);

            System.out.println("✅ Login successful for: " + user.getUserName() +
                    " | Management: " + user.getManagement().getManagementName());
        } else {
            response.put("management", null);
            System.out.println("⚠️ Login successful for ADMIN: " + user.getUserName() +
                    " | No management required");
        }

        return response;
    }

    @PostMapping("/public/signup")
    public ResponseEntity<?> registerUser(@Valid @RequestBody SignupRequest signUpRequest) {
        if (userRepository.existsByUserName(signUpRequest.getUsername())) {
            return ResponseEntity.badRequest()
                    .body(new MessageResponse("Error: Username is already taken!"));
        }

        if (userRepository.existsByEmail(signUpRequest.getEmail())) {
            return ResponseEntity.badRequest()
                    .body(new MessageResponse("Error: Email is already in use!"));
        }

        User user = new User(
                signUpRequest.getUsername(),
                signUpRequest.getEmail(),
                encoder.encode(signUpRequest.getPassword()));

        Set<String> strRoles = signUpRequest.getRole();
        Role role;

        if (strRoles == null || strRoles.isEmpty()) {
            role = roleRepository.findByRoleName(AppRole.ROLE_USER)
                    .orElseThrow(() -> new RuntimeException("Error: Role is not found."));
        } else {
            String roleStr = strRoles.iterator().next();
            if (roleStr.equals("admin")) {
                role = roleRepository.findByRoleName(AppRole.ROLE_ADMIN)
                        .orElseThrow(() -> new RuntimeException("Error: Role is not found."));
            } else {
                role = roleRepository.findByRoleName(AppRole.ROLE_USER)
                        .orElseThrow(() -> new RuntimeException("Error: Role is not found."));
            }
        }

        user.setRole(role);
        user.setAccountNonLocked(true);
        user.setAccountNonExpired(true);
        user.setCredentialsNonExpired(true);
        user.setEnabled(true);
        user.setCredentialsExpiryDate(LocalDate.now().plusYears(1));
        user.setAccountExpiryDate(LocalDate.now().plusYears(1));
        user.setTwoFactorEnabled(false);
        user.setSignUpMethod("email");

        // Assign management based on email domain or managementId
        if (signUpRequest.getManagementId() != null) {
            Management management = managementRepository.findById(signUpRequest.getManagementId())
                    .orElseThrow(() -> new RuntimeException("Error: Management not found."));
            user.setManagement(management);
        } else {
            // Optional: Auto-assign based on email domain
            String emailDomain = signUpRequest.getEmail().substring(
                    signUpRequest.getEmail().indexOf("@") + 1);

            // You can create a mapping table or use naming convention
            // Example: finance@company.com -> Finance Management
            Management management = managementRepository
                    .findByManagementName(emailDomain)
                    .orElse(null);

            if (management != null) {
                user.setManagement(management);
            }
        }

        userRepository.save(user);

        return ResponseEntity.ok(new MessageResponse("User registered successfully!"));
    }

    @GetMapping("/user")
    public ResponseEntity<?> getUserDetails(@AuthenticationPrincipal UserDetails userDetails) {
        User user = userService.findByUsername(userDetails.getUsername());

        List<String> roles = userDetails.getAuthorities().stream()
                .map(item -> item.getAuthority())
                .collect(Collectors.toList());

        UserInfoResponse response = new UserInfoResponse(
                user.getUserId(),
                user.getUserName(),
                user.getEmail(),
                user.isAccountNonLocked(),
                user.isAccountNonExpired(),
                user.isCredentialsNonExpired(),
                user.isEnabled(),
                user.getCredentialsExpiryDate(),
                user.getAccountExpiryDate(),
                user.isTwoFactorEnabled(),
                roles);

        return ResponseEntity.ok().body(response);
    }

    @GetMapping("/username")
    public String currentUserName(@AuthenticationPrincipal UserDetails userDetails) {
        return (userDetails != null) ? userDetails.getUsername() : "";
    }

    @PostMapping("/public/forgot-password")
    public ResponseEntity<?> forgotPassword(@RequestParam String email) {
        try {
            userService.generatePasswordResetToken(email);
            return ResponseEntity.ok(new MessageResponse("Password reset email sent!"));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new MessageResponse("Error sending password reset email"));
        }
    }

    @PostMapping("/public/reset-password")
    public ResponseEntity<?> resetPassword(@RequestParam String token,
            @RequestParam String newPassword) {
        if (newPassword.length() < 8) {
            return ResponseEntity.badRequest()
                    .body(new MessageResponse("پاسورډ باید لږ تر لږه ۸ توري ولري"));
        }
        try {
            userService.resetPassword(token, newPassword);
            return ResponseEntity.ok(new MessageResponse("Password reset successful"));
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new MessageResponse(e.getMessage()));
        }
    }

    // Step 1: create a new secret. 2FA is not active until verify-2fa succeeds.
    @PostMapping("/enable-2fa")
    public ResponseEntity<?> enable2FA() {
        User user = authUtil.loggedInUser();
        if (user.isTwoFactorEnabled()) {
            return ResponseEntity.badRequest()
                    .body(new MessageResponse("دوه مرحلې تصدیق لا دمخه فعال دی"));
        }
        GoogleAuthenticatorKey secret = userService.generate2FASecret(user.getUserId());
        return ResponseEntity.ok(Map.of(
                "secret", secret.getKey(),
                "otpAuthUrl", totpService.getQrCodeUrl(secret, user.getUserName())));
    }

    // Step 2: the user proves that the phone shows the right code
    @PostMapping("/verify-2fa")
    public ResponseEntity<?> verify2FA(@RequestParam int code) {
        User user = authUtil.loggedInUser();
        ResponseEntity<?> error = check2FACode(user, code);
        if (error != null) {
            return error;
        }
        userService.enable2FA(user.getUserId());
        return ResponseEntity.ok(new MessageResponse("2FA Verified"));
    }

    // A valid code is needed, so an open computer is not enough to turn 2FA off
    @PostMapping("/disable-2fa")
    public ResponseEntity<?> disable2FA(@RequestParam int code) {
        User user = authUtil.loggedInUser();
        ResponseEntity<?> error = check2FACode(user, code);
        if (error != null) {
            return error;
        }
        userService.disable2FA(user.getUserId());
        return ResponseEntity.ok(new MessageResponse("2FA disabled"));
    }

    // Returns null when the code is right
    private ResponseEntity<?> check2FACode(User user, int code) {
        String attemptKey = "2fa|" + user.getUserId();
        if (loginAttempts.isBlocked(attemptKey)) {
            return tooManyAttempts();
        }
        if (user.getTwoFactorSecret() == null
                || !userService.validate2FACode(user.getUserId(), code)) {
            loginAttempts.loginFailed(attemptKey);
            return ResponseEntity.badRequest().body(new MessageResponse("کوډ ناسم دی"));
        }
        loginAttempts.loginSucceeded(attemptKey);
        return null;
    }

    @GetMapping("/user/2fa-status")
    public ResponseEntity<?> get2FAStatus() {
        User user = authUtil.loggedInUser();
        if (user != null) {
            return ResponseEntity.ok().body(Map.of("is2faEnabled", user.isTwoFactorEnabled()));
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("User not found");
        }
    }

    @PostMapping("/public/verify-2fa-login")
    public ResponseEntity<?> verify2FALogin(@RequestParam int code,
            @RequestParam String jwtToken) {
        if (!jwtUtils.validateJwtToken(jwtToken) || !jwtUtils.isTwoFactorToken(jwtToken)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new MessageResponse("Login expired. Please sign in again."));
        }

        User user = userService.findByUsername(jwtUtils.getUserNameFromJwtToken(jwtToken));
        // Separate counter, so a correct password does not reset wrong 2FA codes
        String attemptKey = "2fa|" + user.getUserId();
        if (loginAttempts.isBlocked(attemptKey)) {
            return tooManyAttempts();
        }

        if (!user.isEnabled() || !userService.validate2FACode(user.getUserId(), code)) {
            loginAttempts.loginFailed(attemptKey);
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new MessageResponse("Invalid 2FA Code"));
        }

        loginAttempts.loginSucceeded(attemptKey);
        return ResponseEntity.ok(buildLoginResponse(UserDetailsImpl.build(user), user));
    }

    @GetMapping("/profile")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> getCurrentUser(@AuthenticationPrincipal UserDetails userDetails) {
        logger.info("📋 /api/auth/profile called");
        logger.info("👤 UserDetails: {}", userDetails != null ? userDetails.getUsername() : "null");

        if (userDetails == null) {
            logger.error("❌ UserDetails is null - user not authenticated!");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Not authenticated"));
        }

        User user = userRepository.findByUserName(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));

        logger.info("✅ User found: {}", user.getUserName());

        UserDTO userDTO = convertToDto(user);
        return ResponseEntity.ok(userDTO);
    }

    private UserDTO convertToDto(User user) {
        return new UserDTO(
                user.getUserId(),
                user.getUserName(),
                user.getEmail(),
                user.getProfileImage(),
                user.isAccountNonLocked(),
                user.isAccountNonExpired(),
                user.isCredentialsNonExpired(),
                user.isEnabled(),
                user.getCredentialsExpiryDate(),
                user.getAccountExpiryDate(),
                user.getTwoFactorSecret(),
                user.isTwoFactorEnabled(),
                user.getSignUpMethod(),
                user.getRole(),
                user.getCreatedDate(),
                user.getUpdatedDate());
    }

    @PostMapping("/change-password")
    public ResponseEntity<?> changePassword(@RequestParam String currentPassword,
            @RequestParam String newPassword) {
        if (newPassword == null || newPassword.length() < 8) {
            return ResponseEntity.badRequest()
                    .body("Password must be at least 8 characters");
        }
        try {
            Long userId = authUtil.loggedInUserId();
            userService.changePassword(userId, currentPassword, newPassword);
            return ResponseEntity.ok("Password changed");
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }
}
