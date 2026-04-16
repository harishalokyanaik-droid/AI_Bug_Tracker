package com.bugtracker.service;

import com.bugtracker.dto.DeveloperDTO;
import com.bugtracker.exception.DeveloperNotFoundException;
import com.bugtracker.model.Developer;
import com.bugtracker.repository.BugRepository;
import com.bugtracker.repository.DeveloperRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class DeveloperService {

    private final DeveloperRepository developerRepository;
    private final BugRepository bugRepository;

    public DeveloperDTO createDeveloper(DeveloperDTO dto) {
        log.info("Creating developer: {}", dto.getEmail());

        if (developerRepository.existsByEmail(dto.getEmail())) {
            throw new IllegalArgumentException("Developer with email '" + dto.getEmail() + "' already exists.");
        }

        Developer developer = Developer.builder()
                .name(dto.getName())
                .email(dto.getEmail())
                .team(dto.getTeam())
                .jiraAccountId(dto.getJiraAccountId())
                .build();

        Developer saved = developerRepository.save(developer);
        log.info("Developer created with ID: {}", saved.getId());
        return mapToDTO(saved);
    }

    @Transactional(readOnly = true)
    public List<DeveloperDTO> getAllDevelopers() {
        log.debug("Fetching all developers");
        return developerRepository.findAll().stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public DeveloperDTO getDeveloperById(Long id) {
        Developer developer = developerRepository.findById(id)
                .orElseThrow(() -> new DeveloperNotFoundException(id));
        return mapToDTO(developer);
    }

    @Transactional(readOnly = true)
    public DeveloperDTO getDeveloperByEmail(String email) {
        Developer developer = developerRepository.findByEmail(email)
                .orElseThrow(() -> new DeveloperNotFoundException("Developer not found with email: " + email));
        return mapToDTO(developer);
    }

    public DeveloperDTO updateDeveloper(Long id, DeveloperDTO dto) {
        log.info("Updating developer ID: {}", id);
        Developer developer = developerRepository.findById(id)
                .orElseThrow(() -> new DeveloperNotFoundException(id));

        if (!developer.getEmail().equals(dto.getEmail())
                && developerRepository.existsByEmail(dto.getEmail())) {
            throw new IllegalArgumentException("Email '" + dto.getEmail() + "' is already in use.");
        }

        developer.setName(dto.getName());
        developer.setEmail(dto.getEmail());
        developer.setTeam(dto.getTeam());
        if (dto.getJiraAccountId() != null) {
            developer.setJiraAccountId(dto.getJiraAccountId());
        }

        Developer updated = developerRepository.save(developer);
        return mapToDTO(updated);
    }

    public void deleteDeveloper(Long id) {
        log.info("Deleting developer ID: {}", id);
        if (!developerRepository.existsById(id)) {
            throw new DeveloperNotFoundException(id);
        }
        developerRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public List<DeveloperDTO> getDevelopersWithBugCounts() {
        List<Developer> developers = developerRepository.findAll();
        return developers.stream().map(dev -> {
            DeveloperDTO dto = mapToDTO(dev);
            dto.setBugCount(bugRepository.countByAssignedDeveloper_Id(dev.getId()));
            return dto;
        }).collect(Collectors.toList());
    }

    // Internal helper — returns entity for use in other services
    public Developer getDeveloperEntityById(Long id) {
        return developerRepository.findById(id)
                .orElseThrow(() -> new DeveloperNotFoundException(id));
    }

    private DeveloperDTO mapToDTO(Developer developer) {
        DeveloperDTO dto = DeveloperDTO.fromDeveloper(developer);
        dto.setBugCount(bugRepository.countByAssignedDeveloper_Id(developer.getId()));
        return dto;
    }
}
