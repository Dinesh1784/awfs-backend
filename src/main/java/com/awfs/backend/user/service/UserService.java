package com.awfs.backend.user.service;

import com.awfs.backend.common.exception.BadRequestException;
import com.awfs.backend.common.exception.ConflictException;
import com.awfs.backend.common.exception.NotFoundException;
import com.awfs.backend.user.domain.Role;
import com.awfs.backend.user.domain.User;
import com.awfs.backend.user.domain.UserStatus;
import com.awfs.backend.user.dto.CreateUserRequest;
import com.awfs.backend.user.dto.UserDetailsRequest;
import com.awfs.backend.user.dto.UserResponse;
import com.awfs.backend.user.dto.UserStatsResponse;
import com.awfs.backend.user.repository.UserPhotoRepository;
import com.awfs.backend.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Locale;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class UserService {

    public static final Sort NEWEST_FIRST = Sort.by(Sort.Direction.DESC, "createdAt", "id");

    /** Placeholder for unused search params; never matches a mobile (digits only). */
    private static final String NO_MATCH = "#";
    private static final Pattern DIGITS = Pattern.compile("^[0-9]+$");
    private static final Pattern LABEL_PREFIX = Pattern.compile("^(MEM|STF|TRA)-", Pattern.CASE_INSENSITIVE);

    private final UserRepository userRepository;
    private final UserPhotoRepository userPhotoRepository;
    private final PersonCodeGenerator personCodeGenerator;
    private final Clock clock;

    @Transactional
    public UserResponse create(CreateUserRequest request) {
        UserDetailsRequest d = request.details();
        if (userRepository.existsByMobile(d.mobile())) {
            throw new ConflictException("Mobile number already registered: " + d.mobile());
        }
        User user = new User();
        user.setRole(request.role());
        user.setStatus(UserStatus.ACTIVE);
        apply(user, d);
        user.setPersonCode(personCodeGenerator.nextCode());
        return toResponse(userRepository.save(user));
    }

    @Transactional
    public UserResponse update(String personCode, UserDetailsRequest d) {
        User user = getByCode(personCode);
        if (userRepository.existsByMobileAndIdNot(d.mobile(), user.getId())) {
            throw new ConflictException("Mobile number already registered: " + d.mobile());
        }
        apply(user, d);
        return toResponse(user);
    }

    @Transactional
    public UserResponse updateStatus(String personCode, UserStatus status) {
        User user = getByCode(personCode);
        user.setStatus(status);
        return toResponse(user);
    }

    @Transactional(readOnly = true)
    public UserResponse get(String personCode) {
        return toResponse(getByCode(personCode));
    }

    @Transactional(readOnly = true)
    public Page<UserResponse> list(Role role, UserStatus status, int page, int size) {
        return userRepository.findAllFiltered(role, status, pageable(page, size)).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public UserStatsResponse stats() {
        return new UserStatsResponse(
                userRepository.count(),
                userRepository.countByRole(Role.MEMBER),
                userRepository.countByRole(Role.STAFF),
                userRepository.countByRole(Role.TRAINER),
                userRepository.countByStatus(UserStatus.INACTIVE));
    }

    /**
     * Accepts full mobile, last 4+ digits of mobile, person code with/without label
     * (26A001 / MEM-26A001) or part of a name. Includes inactive users.
     */
    @Transactional(readOnly = true)
    public Page<UserResponse> search(String q, Role role, int page, int size) {
        if (q == null || q.isBlank()) {
            throw new BadRequestException("Search term is required");
        }
        String term = q.trim();
        String digits = DIGITS.matcher(term).matches() && term.length() >= 4 ? term : NO_MATCH;
        String code = normalizeCode(term);
        return userRepository.search(term, digits, code, role, pageable(page, size)).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public User getByCode(String personCode) {
        String code = normalizeCode(personCode);
        return userRepository.findByPersonCode(code)
                .orElseThrow(() -> new NotFoundException("User not found: " + personCode));
    }

    /** Strips MEM-/STF-/TRA- label and uppercases: "mem-26a001" -> "26A001". */
    public static String normalizeCode(String personCode) {
        if (personCode == null) {
            return "";
        }
        return LABEL_PREFIX.matcher(personCode.trim()).replaceFirst("").toUpperCase(Locale.ROOT);
    }

    private void apply(User user, UserDetailsRequest d) {
        user.setNamePrefix(d.namePrefix());
        user.setName(d.name().trim());
        user.setGender(d.gender());
        user.setBloodGroup(d.bloodGroup());
        user.setDateOfBirth(d.dateOfBirth());
        user.setMobile(d.mobile());
        user.setEmail(blankToNull(d.email()));
        user.setDoorNo(blankToNull(d.doorNo()));
        user.setAddressLine1(d.addressLine1().trim());
        user.setAddressLine2(blankToNull(d.addressLine2()));
        user.setLandmark(blankToNull(d.landmark()));
        user.setCity(d.city().trim());
        user.setState(d.state().trim());
        user.setPincode(d.pincode());
        user.setEmergencyContactName(d.emergencyContactName().trim());
        user.setEmergencyContactMobile(d.emergencyContactMobile());
        user.setJoiningDate(d.joiningDate() != null ? d.joiningDate()
                : user.getJoiningDate() != null ? user.getJoiningDate() : LocalDate.now(clock));

        boolean member = user.getRole() == Role.MEMBER;
        user.setOccupation(member ? blankToNull(d.occupation()) : null);
        user.setOrganization(member ? blankToNull(d.organization()) : null);
        user.setSourceOfDiscovery(member ? blankToNull(d.sourceOfDiscovery()) : null);
        user.setReferredByName(member ? blankToNull(d.referredByName()) : null);
        user.setReferredBy(member && d.referredByPersonCode() != null && !d.referredByPersonCode().isBlank()
                ? resolveReferrer(user, d.referredByPersonCode()) : null);

        user.setSpecialization(user.getRole() == Role.TRAINER ? blankToNull(d.specialization()) : null);
    }

    private User resolveReferrer(User user, String referrerCode) {
        String code = normalizeCode(referrerCode);
        if (code.equals(user.getPersonCode())) {
            throw new BadRequestException("A user cannot refer themselves");
        }
        return userRepository.findByPersonCode(code)
                .orElseThrow(() -> new BadRequestException("Referrer not found: " + referrerCode));
    }

    private UserResponse toResponse(User user) {
        var photoId = userPhotoRepository.findCurrentId(user.getPersonCode()).orElse(null);
        return UserResponse.from(user, photoId, LocalDate.now(clock));
    }

    private static Pageable pageable(int page, int size) {
        return PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), NEWEST_FIRST);
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
