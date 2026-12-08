package com.wanaia.domain.profile.service;

import com.wanaia.domain.profile.dto.MobilityProfileDto;
import com.wanaia.domain.profile.model.MobilityProfile;
import com.wanaia.domain.profile.port.inbound.MobilityProfilePort;
import com.wanaia.domain.profile.repository.MobilityProfileRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@Transactional
public class MobilityProfileService implements MobilityProfilePort {

    private final MobilityProfileRepository profileRepository;

    public MobilityProfileService(MobilityProfileRepository profileRepository) {
        this.profileRepository = profileRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<MobilityProfileDto> getProfileByUserId(Long userId) {
        if (userId == null) {
            throw new AccessDeniedException("Authenticated user required to view mobility profile.");
        }
        return profileRepository.findByUserId(userId)
            .map(this::toDto);
    }

    @Override
    public MobilityProfileDto saveOrUpdateProfile(Long userId, MobilityProfileDto dto) {
        if (userId == null) {
            throw new AccessDeniedException("Authenticated user required to save mobility profile.");
        }

        MobilityProfile profile = profileRepository.findByUserId(userId)
            .orElseGet(() -> {
                MobilityProfile p = new MobilityProfile();
                p.setUserId(userId);
                return p;
            });

        if (dto.countryCode() != null) profile.setCountryCode(dto.countryCode());
        if (dto.city() != null) profile.setCity(dto.city());
        if (dto.preferredCurrency() != null) profile.setPreferredCurrency(dto.preferredCurrency());
        if (dto.budgetMin() != null) profile.setBudgetMin(dto.budgetMin());
        if (dto.budgetMax() != null) profile.setBudgetMax(dto.budgetMax());
        if (dto.maxMonthlyPayment() != null) profile.setMaxMonthlyPayment(dto.maxMonthlyPayment());
        if (dto.conditionPreference() != null) profile.setConditionPreference(dto.conditionPreference());
        if (dto.ownershipHorizonYears() != null) profile.setOwnershipHorizonYears(dto.ownershipHorizonYears());
        if (dto.dailyMileageKm() != null) profile.setDailyMileageKm(dto.dailyMileageKm());
        if (dto.annualMileageKm() != null) profile.setAnnualMileageKm(dto.annualMileageKm());
        if (dto.cityDrivingPct() != null) profile.setCityDrivingPct(dto.cityDrivingPct());
        if (dto.highwayDrivingPct() != null) profile.setHighwayDrivingPct(dto.highwayDrivingPct());
        if (dto.primaryUsage() != null) profile.setPrimaryUsage(dto.primaryUsage());
        if (dto.typicalPassengerCount() != null) profile.setTypicalPassengerCount(dto.typicalPassengerCount());
        if (dto.isofixSeatsRequired() != null) profile.setIsofixSeatsRequired(dto.isofixSeatsRequired());
        if (dto.hasHomeCharging() != null) profile.setHasHomeCharging(dto.hasHomeCharging());
        if (dto.hasWorkCharging() != null) profile.setHasWorkCharging(dto.hasWorkCharging());
        if (dto.parkingType() != null) profile.setParkingType(dto.parkingType());
        if (dto.roughRoadNeeds() != null) profile.setRoughRoadNeeds(dto.roughRoadNeeds());
        if (dto.priorityReliability() != null) profile.setPriorityReliability(dto.priorityReliability());
        if (dto.priorityFuelEconomy() != null) profile.setPriorityFuelEconomy(dto.priorityFuelEconomy());
        if (dto.priorityComfort() != null) profile.setPriorityComfort(dto.priorityComfort());
        if (dto.priorityPerformance() != null) profile.setPriorityPerformance(dto.priorityPerformance());
        if (dto.prioritySafety() != null) profile.setPrioritySafety(dto.prioritySafety());
        if (dto.priorityResale() != null) profile.setPriorityResale(dto.priorityResale());

        MobilityProfile saved = profileRepository.save(profile);
        return toDto(saved);
    }

    private MobilityProfileDto toDto(MobilityProfile p) {
        return new MobilityProfileDto(
            p.getId(),
            p.getUserId(),
            p.getCountryCode(),
            p.getCity(),
            p.getPreferredCurrency(),
            p.getBudgetMin(),
            p.getBudgetMax(),
            p.getMaxMonthlyPayment(),
            p.getConditionPreference(),
            p.getOwnershipHorizonYears(),
            p.getDailyMileageKm(),
            p.getAnnualMileageKm(),
            p.getCityDrivingPct(),
            p.getHighwayDrivingPct(),
            p.getPrimaryUsage(),
            p.getTypicalPassengerCount(),
            p.getIsofixSeatsRequired(),
            p.getHasHomeCharging(),
            p.getHasWorkCharging(),
            p.getParkingType(),
            p.getRoughRoadNeeds(),
            p.getPriorityReliability(),
            p.getPriorityFuelEconomy(),
            p.getPriorityComfort(),
            p.getPriorityPerformance(),
            p.getPrioritySafety(),
            p.getPriorityResale()
        );
    }
}
