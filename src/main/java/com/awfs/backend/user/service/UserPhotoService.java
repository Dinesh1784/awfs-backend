package com.awfs.backend.user.service;

import com.awfs.backend.common.exception.BadRequestException;
import com.awfs.backend.common.exception.NotFoundException;
import com.awfs.backend.user.domain.User;
import com.awfs.backend.user.domain.UserPhoto;
import com.awfs.backend.user.dto.PhotoInfoResponse;
import com.awfs.backend.user.repository.UserPhotoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserPhotoService {

    private static final long MAX_BYTES = 2L * 1024 * 1024;
    private static final Set<String> ALLOWED_TYPES = Set.of("image/jpeg", "image/png");

    private final UserService userService;
    private final UserPhotoRepository photoRepository;

    /** Stores a new photo as current; previous photos are kept as history. */
    @Transactional
    public PhotoInfoResponse upload(String personCode, MultipartFile file) throws IOException {
        User user = userService.getByCode(personCode);
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Photo file is required");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_TYPES.contains(contentType)) {
            throw new BadRequestException("Only JPEG or PNG images are allowed");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new BadRequestException("Photo exceeds 2 MB limit");
        }

        photoRepository.clearCurrent(user.getPersonCode());

        UserPhoto photo = new UserPhoto();
        photo.setPersonCode(user.getPersonCode());
        photo.setImageData(file.getBytes());
        photo.setContentType(contentType);
        photo.setSizeBytes((int) file.getSize());
        photo.setCurrent(true);
        return PhotoInfoResponse.from(photoRepository.save(photo));
    }

    @Transactional(readOnly = true)
    public UserPhoto getCurrent(String personCode) {
        User user = userService.getByCode(personCode);
        UserPhoto photo = photoRepository.findByPersonCodeAndCurrentTrue(user.getPersonCode())
                .orElseThrow(() -> new NotFoundException("No photo for user: " + personCode));
        photo.getImageData(); // initialise lazy bytes inside the transaction
        return photo;
    }

    /** A specific photo (current or historical) belonging to the user. */
    @Transactional(readOnly = true)
    public UserPhoto getById(String personCode, UUID photoId) {
        User user = userService.getByCode(personCode);
        UserPhoto photo = photoRepository.findByIdAndPersonCode(photoId, user.getPersonCode())
                .orElseThrow(() -> new NotFoundException("Photo " + photoId + " not found for user: " + personCode));
        photo.getImageData(); // initialise lazy bytes inside the transaction
        return photo;
    }

    @Transactional(readOnly = true)
    public List<PhotoInfoResponse> history(String personCode) {
        User user = userService.getByCode(personCode);
        return photoRepository.findByPersonCodeOrderByCreatedAtDesc(user.getPersonCode())
                .stream().map(PhotoInfoResponse::from).toList();
    }
}
