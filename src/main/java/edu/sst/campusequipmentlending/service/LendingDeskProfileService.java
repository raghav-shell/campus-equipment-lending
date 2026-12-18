package edu.sst.campusequipmentlending.service;

import edu.sst.campusequipmentlending.dto.LendingDeskProfileCreateRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfilePatchRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfileReplaceRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfileResponse;
import edu.sst.campusequipmentlending.entity.LendingDeskProfile;
import edu.sst.campusequipmentlending.repository.LendingDeskProfileRepository;
import java.util.List;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class LendingDeskProfileService {

    private final LendingDeskProfileRepository profileRepository;

    public LendingDeskProfileService(LendingDeskProfileRepository profileRepository) {
        this.profileRepository = profileRepository;
    }

    @Transactional
    public LendingDeskProfileResponse create(LendingDeskProfileCreateRequest request) {
        String email = normalizeEmail(request.email());
        requireEmailAvailable(email, null);

        LendingDeskProfile profile = new LendingDeskProfile();
        profile.setDeskName(request.deskName().strip());
        profile.setEmail(email);
        profile.setEquipmentSummary(request.equipmentSummary().strip());
        profile.setSupportedCategories(Tags.normalize(request.supportedCategories()));
        return save(profile);
    }

    public List<LendingDeskProfileResponse> findAll() {
        return toResponses(profileRepository.findAll(Sort.by("id")));
    }

    public LendingDeskProfileResponse findById(Long id) {
        return toResponse(getProfile(id));
    }

    @Transactional
    public LendingDeskProfileResponse replace(Long id, LendingDeskProfileReplaceRequest request) {
        LendingDeskProfile profile = getProfile(id);
        String email = normalizeEmail(request.email());
        requireEmailAvailable(email, id);

        profile.setDeskName(request.deskName().strip());
        profile.setEmail(email);
        profile.setEquipmentSummary(request.equipmentSummary().strip());
        profile.setSupportedCategories(Tags.normalize(request.supportedCategories()));
        return save(profile);
    }

    @Transactional
    public LendingDeskProfileResponse patch(Long id, LendingDeskProfilePatchRequest request) {
        LendingDeskProfile profile = getProfile(id);

        if (request.email() != null) {
            String email = normalizeEmail(request.email());
            requireEmailAvailable(email, id);
            profile.setEmail(email);
        }
        if (request.deskName() != null) {
            profile.setDeskName(request.deskName().strip());
        }
        if (request.equipmentSummary() != null) {
            profile.setEquipmentSummary(request.equipmentSummary().strip());
        }
        if (request.supportedCategories() != null) {
            profile.setSupportedCategories(Tags.normalize(request.supportedCategories()));
        }
        return save(profile);
    }

    public List<LendingDeskProfileResponse> searchByTag(String tag) {
        return toResponses(profileRepository.findDistinctByTag(Tags.requireSearchTag(tag)));
    }

    private LendingDeskProfile getProfile(Long id) {
        return profileRepository.findById(id).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Lending desk profile " + id + " not found"));
    }

    private void requireEmailAvailable(String email, Long currentProfileId) {
        profileRepository.findByEmailIgnoreCase(email)
                .filter(existing -> !existing.getId().equals(currentProfileId))
                .ifPresent(existing -> {
                    throw emailConflict();
                });
    }

    /**
     * Flushes immediately so that two simultaneous requests for the same email, which can both pass
     * requireEmailAvailable, still end in a 409 from the unique constraint rather than a 500.
     */
    private LendingDeskProfileResponse save(LendingDeskProfile profile) {
        try {
            LendingDeskProfile saved = profileRepository.save(profile);
            profileRepository.flush();
            return toResponse(saved);
        } catch (DataIntegrityViolationException exception) {
            throw emailConflict();
        }
    }

    private static ResponseStatusException emailConflict() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "Contact email is already in use");
    }

    private static String normalizeEmail(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    private static List<LendingDeskProfileResponse> toResponses(List<LendingDeskProfile> profiles) {
        return profiles.stream().map(LendingDeskProfileService::toResponse).toList();
    }

    private static LendingDeskProfileResponse toResponse(LendingDeskProfile profile) {
        return new LendingDeskProfileResponse(
                profile.getId(),
                profile.getDeskName(),
                profile.getEmail(),
                profile.getEquipmentSummary(),
                Tags.sorted(profile.getSupportedCategories()));
    }
}
