package edu.sst.campusequipmentlending.service;

import edu.sst.campusequipmentlending.dto.EquipmentItemCreateRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemPageResponse;
import edu.sst.campusequipmentlending.dto.EquipmentItemPatchRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemReplaceRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemResponse;
import edu.sst.campusequipmentlending.entity.EquipmentItem;
import edu.sst.campusequipmentlending.entity.LendingDeskProfile;
import edu.sst.campusequipmentlending.exception.EquipmentItemNotFoundException;
import edu.sst.campusequipmentlending.exception.InvalidRequestException;
import edu.sst.campusequipmentlending.exception.LendingDeskProfileNotFoundException;
import edu.sst.campusequipmentlending.repository.EquipmentItemRepository;
import edu.sst.campusequipmentlending.repository.LendingDeskProfileRepository;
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
public class EquipmentItemService {

    private final EquipmentItemRepository itemRepository;
    private final LendingDeskProfileRepository profileRepository;

    public EquipmentItemService(
            EquipmentItemRepository itemRepository,
            LendingDeskProfileRepository profileRepository
    ) {
        this.itemRepository = itemRepository;
        this.profileRepository = profileRepository;
    }

    @Transactional
    public EquipmentItemResponse create(EquipmentItemCreateRequest request) {
        String assetName = requireTrimmedLength(request.assetName(), "assetName", 2, 100);
        String description = requireTrimmedLength(request.description(), "description", 5, 1000);
        Set<String> categories = normalizeCategories(request.categories());
        requirePositiveId(request.ownerId(), "ownerId");
        LendingDeskProfile owner = getOwnerOrThrow(request.ownerId());

        EquipmentItem item = new EquipmentItem();
        item.setAssetName(assetName);
        item.setDescription(description);
        item.setCategories(categories);
        item.setOwner(owner);

        return toResponse(itemRepository.save(item));
    }

    public EquipmentItemPageResponse findAll(int page, int size) {
        Pageable pageable = buildPageable(page, size);
        return toPageResponse(itemRepository.findAll(pageable));
    }

    public EquipmentItemResponse findById(Long id) {
        requirePositiveId(id, "id");
        return toResponse(getItemOrThrow(id));
    }

    @Transactional
    public EquipmentItemResponse replace(Long id, EquipmentItemReplaceRequest request) {
        requirePositiveId(id, "id");
        EquipmentItem item = getItemOrThrow(id);

        String assetName = requireTrimmedLength(request.assetName(), "assetName", 2, 100);
        String description = requireTrimmedLength(request.description(), "description", 5, 1000);
        Set<String> categories = normalizeCategories(request.categories());
        requirePositiveId(request.ownerId(), "ownerId");
        LendingDeskProfile owner = getOwnerOrThrow(request.ownerId());

        item.setAssetName(assetName);
        item.setDescription(description);
        item.setCategories(categories);
        item.setOwner(owner);

        return toResponse(itemRepository.save(item));
    }

    @Transactional
    public EquipmentItemResponse patch(Long id, EquipmentItemPatchRequest request) {
        requirePositiveId(id, "id");
        EquipmentItem item = getItemOrThrow(id);

        if (request.isAssetNameProvided()) {
            if (request.getAssetName() == null) {
                throw new InvalidRequestException("assetName must not be null");
            }
            item.setAssetName(requireTrimmedLength(request.getAssetName(), "assetName", 2, 100));
        }
        if (request.isDescriptionProvided()) {
            if (request.getDescription() == null) {
                throw new InvalidRequestException("description must not be null");
            }
            item.setDescription(requireTrimmedLength(request.getDescription(), "description", 5, 1000));
        }
        if (request.isCategoriesProvided()) {
            if (request.getCategories() == null) {
                throw new InvalidRequestException("categories must not be null");
            }
            item.setCategories(normalizeCategories(request.getCategories()));
        }
        if (request.isOwnerIdProvided()) {
            if (request.getOwnerId() == null) {
                throw new InvalidRequestException("ownerId must not be null");
            }
            requirePositiveId(request.getOwnerId(), "ownerId");
            item.setOwner(getOwnerOrThrow(request.getOwnerId()));
        }

        return toResponse(itemRepository.save(item));
    }

    public EquipmentItemPageResponse searchByTag(String tag, int page, int size) {
        String normalizedTag = requireTrimmedLength(tag, "tag", 1, 40);
        Pageable pageable = buildPageable(page, size);
        return toPageResponse(itemRepository.findDistinctByTag(normalizedTag, pageable));
    }

    public EquipmentItemPageResponse findByOwnerId(Long ownerId, int page, int size) {
        requirePositiveId(ownerId, "ownerId");
        Pageable pageable = buildPageable(page, size);
        if (!profileRepository.existsById(ownerId)) {
            throw new LendingDeskProfileNotFoundException(ownerId);
        }
        return toPageResponse(itemRepository.findByOwner_Id(ownerId, pageable));
    }

    private EquipmentItem getItemOrThrow(Long id) {
        return itemRepository.findById(id)
                .orElseThrow(() -> new EquipmentItemNotFoundException(id));
    }

    private LendingDeskProfile getOwnerOrThrow(Long ownerId) {
        return profileRepository.findById(ownerId)
                .orElseThrow(() -> new LendingDeskProfileNotFoundException(ownerId));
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
            throw new InvalidRequestException("categories is required");
        }
        if (categories.size() > 10) {
            throw new InvalidRequestException("categories must contain at most 10 tags");
        }
        Set<String> normalized = new LinkedHashSet<>();
        for (String category : categories) {
            normalized.add(requireTrimmedLength(category, "category", 1, 40));
        }
        return normalized;
    }

    private EquipmentItemResponse toResponse(EquipmentItem item) {
        return new EquipmentItemResponse(
                item.getId(),
                item.getAssetName(),
                item.getDescription(),
                List.copyOf(item.getCategories()),
                item.getOwner().getId()
        );
    }

    private EquipmentItemPageResponse toPageResponse(Page<EquipmentItem> pageResult) {
        List<EquipmentItemResponse> content = pageResult.getContent().stream()
                .map(this::toResponse)
                .toList();
        boolean noMatches = pageResult.getTotalElements() == 0;
        return new EquipmentItemPageResponse(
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
