package com.bugtracker;

import com.bugtracker.dto.BugDTO;
import com.bugtracker.dto.DeveloperDTO;
import com.bugtracker.exception.BugNotFoundException;
import com.bugtracker.model.Bug;
import com.bugtracker.model.Developer;
import com.bugtracker.notification.EmailNotificationService;
import com.bugtracker.notification.GoogleChatNotificationService;
import com.bugtracker.repository.BugRepository;
import com.bugtracker.repository.DeveloperRepository;
import com.bugtracker.service.AiSuggestionService;
import com.bugtracker.service.BugService;
import com.bugtracker.service.DeveloperService;
import com.bugtracker.service.JiraService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BugServiceTest {

    @Mock BugRepository bugRepository;
    @Mock DeveloperRepository developerRepository;
    @Mock JiraService jiraService;
    @Mock EmailNotificationService emailService;
    @Mock GoogleChatNotificationService chatService;
    @Mock AiSuggestionService aiSuggestionService;

    @InjectMocks BugService bugService;

    private Developer developer;
    private Bug bug;

    @BeforeEach
    void setUp() {
        developer = Developer.builder()
                .id(1L).name("Alice").email("alice@example.com").team("Backend")
                .build();

        bug = Bug.builder()
                .id(1L).title("Test Bug").description("Test description")
                .priority(Bug.Priority.HIGH).status(Bug.Status.OPEN)
                .createdAt(LocalDateTime.now()).updatedAt(LocalDateTime.now())
                .build();
    }

    @Test
    void createBug_savesAndCreatesJiraTicket() {
        BugDTO dto = BugDTO.builder()
                .title("Test Bug").description("Test description")
                .priority(Bug.Priority.HIGH).build();

        when(aiSuggestionService.generateSuggestion(any(), any())).thenReturn("Fix suggestion");
        when(bugRepository.save(any())).thenReturn(bug);
        when(jiraService.createJiraTicket(any())).thenReturn("BUG-100");
        when(jiraService.buildTicketUrl("BUG-100")).thenReturn("https://jira/browse/BUG-100");
        doNothing().when(chatService).sendNewBugNotification(any());

        BugDTO result = bugService.createBug(dto);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        verify(jiraService, times(1)).createJiraTicket(any());
    }

    @Test
    void getBugById_throwsWhenNotFound() {
        when(bugRepository.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> bugService.getBugById(99L))
                .isInstanceOf(BugNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void getBugById_returnsCorrectBug() {
        when(bugRepository.findById(1L)).thenReturn(Optional.of(bug));
        BugDTO result = bugService.getBugById(1L);
        assertThat(result.getTitle()).isEqualTo("Test Bug");
        assertThat(result.getPriority()).isEqualTo(Bug.Priority.HIGH);
    }

    @Test
    void assignBug_sendsNotifications() {
        bug.setAssignedDeveloper(null);
        when(bugRepository.findById(1L)).thenReturn(Optional.of(bug));
        when(developerRepository.findById(1L)).thenReturn(Optional.of(developer));
        when(bugRepository.save(any())).thenReturn(bug);
        doNothing().when(emailService).sendBugAssignmentEmail(any(), any());
        doNothing().when(chatService).sendBugAssignmentNotification(any(), any());

        bugService.assignBug(1L, 1L);

        verify(emailService).sendBugAssignmentEmail(any(), any());
        verify(chatService).sendBugAssignmentNotification(any(), any());
    }

    @Test
    void getAllBugs_returnsAllBugs() {
        when(bugRepository.findAll()).thenReturn(List.of(bug));
        List<BugDTO> result = bugService.getAllBugs();
        assertThat(result).hasSize(1);
        assertThat(result.get(0).getTitle()).isEqualTo("Test Bug");
    }

    @Test
    void deleteBug_throwsWhenNotFound() {
        when(bugRepository.existsById(99L)).thenReturn(false);
        assertThatThrownBy(() -> bugService.deleteBug(99L))
                .isInstanceOf(BugNotFoundException.class);
    }

    @Test
    void updateStatus_changesStatusAndNotifies() {
        when(bugRepository.findById(1L)).thenReturn(Optional.of(bug));
        when(bugRepository.save(any())).thenReturn(bug);
        doNothing().when(chatService).sendStatusUpdateNotification(any(), any(), any());

        bugService.updateStatus(1L, Bug.Status.IN_PROGRESS);

        verify(bugRepository).save(any());
        verify(chatService).sendStatusUpdateNotification(any(), eq("OPEN"), eq("IN_PROGRESS"));
    }

    @Test
    void aiSuggestion_isGeneratedOnCreate() {
        BugDTO dto = BugDTO.builder()
                .title("NullPointerException login")
                .description("NPE thrown at UserService line 42")
                .priority(Bug.Priority.CRITICAL).build();

        when(aiSuggestionService.generateSuggestion(any(), any()))
                .thenReturn("Check for null values before dereferencing.");
        when(bugRepository.save(any())).thenReturn(bug);
        when(jiraService.createJiraTicket(any())).thenReturn("BUG-200");
        when(jiraService.buildTicketUrl(any())).thenReturn("https://jira/BUG-200");
        doNothing().when(chatService).sendNewBugNotification(any());

        bugService.createBug(dto);

        verify(aiSuggestionService).generateSuggestion("NullPointerException login",
                "NPE thrown at UserService line 42");
    }
}
