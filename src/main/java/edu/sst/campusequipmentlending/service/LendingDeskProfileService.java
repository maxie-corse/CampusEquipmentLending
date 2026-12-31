package edu.sst.campusequipmentlending.service;

import edu.sst.campusequipmentlending.dto.LendingDeskProfileCreateRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfilePageResponse;
import edu.sst.campusequipmentlending.dto.LendingDeskProfilePatchRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfileReplaceRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfileResponse;
import edu.sst.campusequipmentlending.entity.LendingDeskProfile;
import edu.sst.campusequipmentlending.exception.DuplicateLendingDeskProfileEmailException;
import edu.sst.campusequipmentlending.exception.InvalidRequestException;
import edu.sst.campusequipmentlending.exception.LendingDeskProfileNotFoundException;
import edu.sst.campusequipmentlending.repository.LendingDeskProfileRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class LendingDeskProfileService {

    private final LendingDeskProfileRepository profileRepository;

    public LendingDeskProfileService(LendingDeskProfileRepository profileRepository) {
        this.profileRepository = profileRepository;
    }

    @Transactional
    public LendingDeskProfileResponse create(LendingDeskProfileCreateRequest request) {
        String deskName = requireTrimmedLength(request.deskName(), "deskName", 2, 100);
        String email = requireTrimmedEmail(request.email());
        String equipmentSummary = requireTrimmedLength(request.equipmentSummary(), "equipmentSummary", 5, 1000);
        Set<String> categories = normalizeCategories(request.supportedCategories());

        ensureEmailAvailable(email, null);

        LendingDeskProfile profile = new LendingDeskProfile();
        profile.setDeskName(deskName);
        profile.setEmail(email);
        profile.setEquipmentSummary(equipmentSummary);
        profile.setSupportedCategories(categories);

        return toResponse(saveProfile(profile, email));
    }

    public LendingDeskProfilePageResponse findAll(int page, int size) {
        Pageable pageable = buildPageable(page, size);
        return toPageResponse(profileRepository.findAll(pageable));
    }

    public LendingDeskProfileResponse findById(Long id) {
        requirePositiveId(id, "id");
        return toResponse(getProfileOrThrow(id));
    }

    @Transactional
    public LendingDeskProfileResponse replace(Long id, LendingDeskProfileReplaceRequest request) {
        requirePositiveId(id, "id");
        LendingDeskProfile profile = getProfileOrThrow(id);

        String deskName = requireTrimmedLength(request.deskName(), "deskName", 2, 100);
        String email = requireTrimmedEmail(request.email());
        String equipmentSummary = requireTrimmedLength(request.equipmentSummary(), "equipmentSummary", 5, 1000);
        Set<String> categories = normalizeCategories(request.supportedCategories());

        ensureEmailAvailable(email, id);

        profile.setDeskName(deskName);
        profile.setEmail(email);
        profile.setEquipmentSummary(equipmentSummary);
        profile.setSupportedCategories(categories);

        return toResponse(saveProfile(profile, email));
    }

    @Transactional
    public LendingDeskProfileResponse patch(Long id, LendingDeskProfilePatchRequest request) {
        requirePositiveId(id, "id");
        LendingDeskProfile profile = getProfileOrThrow(id);

        if (request.isDeskNameProvided()) {
            if (request.getDeskName() == null) {
                throw new InvalidRequestException("deskName must not be null");
            }
            profile.setDeskName(requireTrimmedLength(request.getDeskName(), "deskName", 2, 100));
        }
        if (request.isEmailProvided()) {
            if (request.getEmail() == null) {
                throw new InvalidRequestException("email must not be null");
            }
            String email = requireTrimmedEmail(request.getEmail());
            ensureEmailAvailable(email, id);
            profile.setEmail(email);
        }
        if (request.isEquipmentSummaryProvided()) {
            if (request.getEquipmentSummary() == null) {
                throw new InvalidRequestException("equipmentSummary must not be null");
            }
            profile.setEquipmentSummary(
                    requireTrimmedLength(request.getEquipmentSummary(), "equipmentSummary", 5, 1000)
            );
        }
        if (request.isSupportedCategoriesProvided()) {
            if (request.getSupportedCategories() == null) {
                throw new InvalidRequestException("supportedCategories must not be null");
            }
            profile.setSupportedCategories(normalizeCategories(request.getSupportedCategories()));
        }

        return toResponse(saveProfile(profile, profile.getEmail()));
    }

    public LendingDeskProfilePageResponse searchByTag(String tag, int page, int size) {
        String normalizedTag = requireTrimmedLength(tag, "tag", 1, 40);
        Pageable pageable = buildPageable(page, size);
        return toPageResponse(profileRepository.findDistinctByTag(normalizedTag, pageable));
    }

    private LendingDeskProfile getProfileOrThrow(Long id) {
        return profileRepository.findById(id)
                .orElseThrow(() -> new LendingDeskProfileNotFoundException(id));
    }

    private LendingDeskProfile saveProfile(LendingDeskProfile profile, String email) {
        try {
            return profileRepository.saveAndFlush(profile);
        } catch (DataIntegrityViolationException ex) {
            throw new DuplicateLendingDeskProfileEmailException(email, ex);
        }
    }

    private void ensureEmailAvailable(String email, Long currentProfileId) {
        profileRepository.findByEmailIgnoreCase(email).ifPresent(existing -> {
            if (currentProfileId == null || !existing.getId().equals(currentProfileId)) {
                throw new DuplicateLendingDeskProfileEmailException(email);
            }
        });
    }

    private Pageable buildPageable(int page, int size) {
        if (page < 0) {
            throw new InvalidRequestException("page must be 0 or greater");
        }
        if (size < 1 || size > 100) {
            throw new InvalidRequestException("size must be between 1 and 100");
        }
        return PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id"));
    }

    private void requirePositiveId(Long id, String fieldName) {
        if (id == null || id <= 0) {
            throw new InvalidRequestException(fieldName + " must be a positive integer");
        }
    }

    private String requireTrimmedEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new InvalidRequestException("email is required");
        }
        String trimmed = email.trim();
        if (trimmed.length() > 254) {
            throw new InvalidRequestException("email must be at most 254 characters");
        }
        return trimmed;
    }

    private String requireTrimmedLength(String value, String fieldName, int min, int max) {
        if (value == null || value.isBlank()) {
            throw new InvalidRequestException(fieldName + " must not be blank");
        }
        String trimmed = value.trim();
        if (trimmed.length() < min || trimmed.length() > max) {
            throw new InvalidRequestException(
                    fieldName + " must be between " + min + " and " + max + " characters"
            );
        }
        return trimmed;
    }

    private Set<String> normalizeCategories(List<String> categories) {
        if (categories == null) {
            throw new InvalidRequestException("supportedCategories is required");
        }
        if (categories.size() > 10) {
            throw new InvalidRequestException("supportedCategories must contain at most 10 tags");
        }
        Set<String> normalized = new LinkedHashSet<>();
        for (String category : categories) {
            normalized.add(requireTrimmedLength(category, "category", 1, 40));
        }
        return normalized;
    }

    private LendingDeskProfileResponse toResponse(LendingDeskProfile profile) {
        return new LendingDeskProfileResponse(
                profile.getId(),
                profile.getDeskName(),
                profile.getEmail(),
                profile.getEquipmentSummary(),
                List.copyOf(profile.getSupportedCategories())
        );
    }

    private LendingDeskProfilePageResponse toPageResponse(Page<LendingDeskProfile> pageResult) {
        List<LendingDeskProfileResponse> content = pageResult.getContent().stream()
                .map(this::toResponse)
                .toList();
        boolean noMatches = pageResult.getTotalElements() == 0;
        return new LendingDeskProfilePageResponse(
                content,
                pageResult.getNumber(),
                pageResult.getSize(),
                pageResult.getTotalElements(),
                pageResult.getTotalPages(),
                noMatches || pageResult.isFirst(),
                noMatches || pageResult.isLast()
        );
    }
}
