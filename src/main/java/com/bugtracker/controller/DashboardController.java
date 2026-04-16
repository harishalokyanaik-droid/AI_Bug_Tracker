package com.bugtracker.controller;

import com.bugtracker.dto.BugDTO;
import com.bugtracker.dto.DeveloperDTO;
import com.bugtracker.model.Bug;
import com.bugtracker.service.BugService;
import com.bugtracker.service.DeveloperService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@Slf4j
@Controller
@RequiredArgsConstructor
public class DashboardController {

    private final BugService bugService;
    private final DeveloperService developerService;

    @GetMapping({"/", "/dashboard"})
    public String dashboard(
            @RequestParam(required = false) Long developerId,
            @RequestParam(required = false) Bug.Status status,
            Model model) {

        List<BugDTO> bugs;
        String filterDesc = "All Bugs";

        if (developerId != null) {
            bugs = bugService.getBugsByDeveloper(developerId);
            DeveloperDTO dev = developerService.getDeveloperById(developerId);
            filterDesc = "Bugs assigned to " + dev.getName();
            model.addAttribute("selectedDeveloper", developerId);
        } else if (status != null) {
            bugs = bugService.getBugsByStatus(status);
            filterDesc = status.name() + " Bugs";
            model.addAttribute("selectedStatus", status);
        } else {
            bugs = bugService.getAllBugs();
        }

        Map<String, Object> stats = bugService.getDashboardStats();
        List<DeveloperDTO> developers = developerService.getDevelopersWithBugCounts();

        model.addAttribute("bugs", bugs);
        model.addAttribute("stats", stats);
        model.addAttribute("developers", developers);
        model.addAttribute("filterDesc", filterDesc);
        model.addAttribute("statuses", Bug.Status.values());
        model.addAttribute("priorities", Bug.Priority.values());

        return "dashboard";
    }

    @GetMapping("/bugs/new")
    public String newBugForm(Model model) {
        model.addAttribute("bug", new BugDTO());
        model.addAttribute("developers", developerService.getAllDevelopers());
        model.addAttribute("priorities", Bug.Priority.values());
        return "bug-form";
    }

    @GetMapping("/bugs/{id}")
    public String bugDetail(@PathVariable Long id, Model model) {
        BugDTO bug = bugService.getBugById(id);
        model.addAttribute("bug", bug);
        model.addAttribute("developers", developerService.getAllDevelopers());
        model.addAttribute("statuses", Bug.Status.values());
        return "bug-detail";
    }

    @GetMapping("/developers")
    public String developersList(Model model) {
        model.addAttribute("developers", developerService.getDevelopersWithBugCounts());
        return "developers";
    }

    @GetMapping("/audit")
    public String auditLog() {
        return "audit";
    }
}
