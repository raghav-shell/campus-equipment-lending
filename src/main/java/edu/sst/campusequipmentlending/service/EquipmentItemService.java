package edu.sst.campusequipmentlending.service;

import edu.sst.campusequipmentlending.dto.EquipmentItemCreateRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemPatchRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemReplaceRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemResponse;
import edu.sst.campusequipmentlending.entity.EquipmentItem;
import edu.sst.campusequipmentlending.entity.LendingDeskProfile;
import edu.sst.campusequipmentlending.repository.EquipmentItemRepository;
import edu.sst.campusequipmentlending.repository.LendingDeskProfileRepository;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class EquipmentItemService {

    private final EquipmentItemRepository itemRepository;
    private final LendingDeskProfileRepository profileRepository;

    public EquipmentItemService(
            EquipmentItemRepository itemRepository, LendingDeskProfileRepository profileRepository) {
        this.itemRepository = itemRepository;
        this.profileRepository = profileRepository;
    }

    @Transactional
    public EquipmentItemResponse create(EquipmentItemCreateRequest request) {
        EquipmentItem item = new EquipmentItem();
        item.setOwner(getOwner(request.ownerId()));
        item.setAssetName(request.assetName().strip());
        item.setDescription(request.description().strip());
        item.setCategories(Tags.normalize(request.categories()));
        return toResponse(itemRepository.save(item));
    }

    public List<EquipmentItemResponse> findAll() {
        return toResponses(itemRepository.findAll(Sort.by("id")));
    }

    public EquipmentItemResponse findById(Long id) {
        return toResponse(getItem(id));
    }

    @Transactional
    public EquipmentItemResponse replace(Long id, EquipmentItemReplaceRequest request) {
        EquipmentItem item = getItem(id);
        item.setOwner(getOwner(request.ownerId()));
        item.setAssetName(request.assetName().strip());
        item.setDescription(request.description().strip());
        item.setCategories(Tags.normalize(request.categories()));
        return toResponse(itemRepository.save(item));
    }

    @Transactional
    public EquipmentItemResponse patch(Long id, EquipmentItemPatchRequest request) {
        EquipmentItem item = getItem(id);
        if (request.ownerId() != null) {
            item.setOwner(getOwner(request.ownerId()));
        }
        if (request.assetName() != null) {
            item.setAssetName(request.assetName().strip());
        }
        if (request.description() != null) {
            item.setDescription(request.description().strip());
        }
        if (request.categories() != null) {
            item.setCategories(Tags.normalize(request.categories()));
        }
        return toResponse(itemRepository.save(item));
    }

    public List<EquipmentItemResponse> searchByTag(String tag) {
        return toResponses(itemRepository.findDistinctByTag(Tags.requireSearchTag(tag)));
    }

    public List<EquipmentItemResponse> findByOwnerId(Long ownerId) {
        getOwner(ownerId);
        return toResponses(itemRepository.findByOwner_Id(ownerId));
    }

    private EquipmentItem getItem(Long id) {
        return itemRepository.findById(id).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Equipment item " + id + " not found"));
    }

    private LendingDeskProfile getOwner(Long ownerId) {
        return profileRepository.findById(ownerId).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Owner profile " + ownerId + " not found"));
    }

    private static List<EquipmentItemResponse> toResponses(List<EquipmentItem> items) {
        return items.stream().map(EquipmentItemService::toResponse).toList();
    }

    private static EquipmentItemResponse toResponse(EquipmentItem item) {
        return new EquipmentItemResponse(
                item.getId(),
                item.getAssetName(),
                item.getDescription(),
                Tags.sorted(item.getCategories()),
                item.getOwner().getId());
    }
}
