package com.awfs.backend.user.controller;

import com.awfs.backend.user.domain.Role;
import com.awfs.backend.user.domain.UserPhoto;
import com.awfs.backend.user.domain.UserStatus;
import com.awfs.backend.user.dto.CreateUserRequest;
import com.awfs.backend.user.dto.PhotoInfoResponse;
import com.awfs.backend.user.dto.UpdateStatusRequest;
import com.awfs.backend.user.dto.UserDetailsRequest;
import com.awfs.backend.user.dto.UserResponse;
import com.awfs.backend.user.dto.UserStatsResponse;
import com.awfs.backend.user.service.UserPhotoService;
import com.awfs.backend.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final UserPhotoService photoService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse create(@Valid @RequestBody CreateUserRequest request) {
        return userService.create(request);
    }

    @GetMapping("/{personCode}")
    public UserResponse get(@PathVariable String personCode) {
        return userService.get(personCode);
    }

    @GetMapping
    public Page<UserResponse> list(@RequestParam(required = false) Role role,
                                   @RequestParam(required = false) UserStatus status,
                                   @RequestParam(defaultValue = "0") int page,
                                   @RequestParam(defaultValue = "20") int size) {
        return userService.list(role, status, page, size);
    }

    @GetMapping("/stats")
    public UserStatsResponse stats() {
        return userService.stats();
    }

    @GetMapping("/search")
    public Page<UserResponse> search(@RequestParam String q,
                                     @RequestParam(required = false) Role role,
                                     @RequestParam(defaultValue = "0") int page,
                                     @RequestParam(defaultValue = "20") int size) {
        return userService.search(q, role, page, size);
    }

    @PutMapping("/{personCode}")
    public UserResponse update(@PathVariable String personCode, @Valid @RequestBody UserDetailsRequest request) {
        return userService.update(personCode, request);
    }

    @PatchMapping("/{personCode}/status")
    public UserResponse updateStatus(@PathVariable String personCode, @Valid @RequestBody UpdateStatusRequest request) {
        return userService.updateStatus(personCode, request.status());
    }

    @PostMapping(value = "/{personCode}/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public PhotoInfoResponse uploadPhoto(@PathVariable String personCode,
                                         @RequestParam("file") MultipartFile file) throws IOException {
        return photoService.upload(personCode, file);
    }

    @GetMapping("/{personCode}/photo")
    public ResponseEntity<byte[]> getPhoto(@PathVariable String personCode) {
        UserPhoto photo = photoService.getCurrent(personCode);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(photo.getContentType()))
                .cacheControl(CacheControl.noCache())
                .body(photo.getImageData());
    }

    @GetMapping("/{personCode}/photos/{photoId}")
    public ResponseEntity<byte[]> getPhotoById(@PathVariable String personCode, @PathVariable UUID photoId) {
        UserPhoto photo = photoService.getById(personCode, photoId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(photo.getContentType()))
                .cacheControl(CacheControl.maxAge(java.time.Duration.ofDays(30)))
                .body(photo.getImageData());
    }

    @GetMapping("/{personCode}/photos")
    public List<PhotoInfoResponse> photoHistory(@PathVariable String personCode) {
        return photoService.history(personCode);
    }
}
