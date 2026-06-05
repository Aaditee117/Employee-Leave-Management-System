package com.leavemanagement.service.impl;

import com.leavemanagement.dto.LeaveTypeDTO;
import com.leavemanagement.model.LeaveType;
import com.leavemanagement.repository.LeaveTypeRepository;
import com.leavemanagement.service.LeaveTypeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class LeaveTypeServiceImpl implements LeaveTypeService {

    private final LeaveTypeRepository leaveTypeRepository;

    @Override
    public LeaveType save(LeaveTypeDTO leaveTypeDTO) {
        if (leaveTypeRepository.existsByName(leaveTypeDTO.getName())) {
            throw new RuntimeException("Leave type with this name already exists");
        }

        LeaveType leaveType = LeaveType.builder()
                .name(leaveTypeDTO.getName())
                .description(leaveTypeDTO.getDescription())
                .defaultDays(leaveTypeDTO.getDefaultDays())
                .isPaid(leaveTypeDTO.getIsPaid() != null ? leaveTypeDTO.getIsPaid() : true)
                .isCarryForward(leaveTypeDTO.getIsCarryForward() != null ? leaveTypeDTO.getIsCarryForward() : false)
                .maxCarryForwardDays(leaveTypeDTO.getMaxCarryForwardDays() != null ? leaveTypeDTO.getMaxCarryForwardDays() : 0)
                .isActive(true)
                .build();

        log.info("Leave type created: {}", leaveTypeDTO.getName());
        return leaveTypeRepository.save(leaveType);
    }

    @Override
    public LeaveType update(LeaveTypeDTO leaveTypeDTO) {
        LeaveType leaveType = leaveTypeRepository.findById(leaveTypeDTO.getId())
                .orElseThrow(() -> new RuntimeException("Leave type not found"));

        // Check if name is being changed and new name already exists
        if (!leaveType.getName().equals(leaveTypeDTO.getName()) 
                && leaveTypeRepository.existsByName(leaveTypeDTO.getName())) {
            throw new RuntimeException("Leave type with this name already exists");
        }

        leaveType.setName(leaveTypeDTO.getName());
        leaveType.setDescription(leaveTypeDTO.getDescription());
        leaveType.setDefaultDays(leaveTypeDTO.getDefaultDays());
        leaveType.setIsPaid(leaveTypeDTO.getIsPaid());
        leaveType.setIsCarryForward(leaveTypeDTO.getIsCarryForward());
        leaveType.setMaxCarryForwardDays(leaveTypeDTO.getMaxCarryForwardDays());

        log.info("Leave type updated: {}", leaveTypeDTO.getName());
        return leaveTypeRepository.save(leaveType);
    }

    @Override
    public Optional<LeaveType> findById(Long id) {
        return leaveTypeRepository.findById(id);
    }

    @Override
    public List<LeaveType> findAll() {
        return leaveTypeRepository.findAll();
    }

    @Override
    public List<LeaveType> findAllActive() {
        return leaveTypeRepository.findByIsActiveTrue();
    }

    @Override
    public void delete(Long id) {
        LeaveType leaveType = leaveTypeRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Leave type not found"));
        leaveTypeRepository.delete(leaveType);
        log.info("Leave type deleted: {}", leaveType.getName());
    }

    @Override
    public void toggleStatus(Long id) {
        LeaveType leaveType = leaveTypeRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Leave type not found"));
        leaveType.setIsActive(!leaveType.getIsActive());
        leaveTypeRepository.save(leaveType);
        log.info("Leave type status toggled: {} - Active: {}", leaveType.getName(), leaveType.getIsActive());
    }

    @Override
    public boolean existsByName(String name) {
        return leaveTypeRepository.existsByName(name);
    }

    @Override
    public LeaveTypeDTO convertToDTO(LeaveType leaveType) {
        return LeaveTypeDTO.builder()
                .id(leaveType.getId())
                .name(leaveType.getName())
                .description(leaveType.getDescription())
                .defaultDays(leaveType.getDefaultDays())
                .isPaid(leaveType.getIsPaid())
                .isCarryForward(leaveType.getIsCarryForward())
                .maxCarryForwardDays(leaveType.getMaxCarryForwardDays())
                .isActive(leaveType.getIsActive())
                .build();
    }

    @Override
    public long getTotalCount() {
        return leaveTypeRepository.count();
    }

    @Override
    public long getActiveCount() {
        return leaveTypeRepository.findByIsActiveTrue().size();
    }
}
