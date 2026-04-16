package com.bugtracker.config;

import com.bugtracker.model.Bug;
import com.bugtracker.model.Developer;
import com.bugtracker.repository.BugRepository;
import com.bugtracker.repository.DeveloperRepository;
import com.bugtracker.service.AiSuggestionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.util.List;

/**
 * Seeds sample data into an empty database on startup.
 * Skipped if data already exists. Disabled in the "test" profile.
 */
@Slf4j
@Configuration
public class DataInitializer {

    @Bean
    @Profile("!test")
    public CommandLineRunner seedData(
            DeveloperRepository developerRepo,
            BugRepository bugRepo,
            AiSuggestionService aiService) {

        return args -> {
            if (developerRepo.count() > 0) {
                log.info("Database already has data — skipping seed.");
                return;
            }

            log.info("Seeding sample data...");

            Developer alice = developerRepo.save(Developer.builder()
                    .name("Alice Johnson").email("alice@example.com")
                    .team("Backend").jiraAccountId("jira-alice-001").build());

            Developer bob = developerRepo.save(Developer.builder()
                    .name("Bob Smith").email("bob@example.com")
                    .team("Frontend").jiraAccountId("jira-bob-002").build());

            Developer carol = developerRepo.save(Developer.builder()
                    .name("Carol Williams").email("carol@example.com")
                    .team("DevOps").jiraAccountId("jira-carol-003").build());

            developerRepo.save(Developer.builder()
                    .name("David Lee").email("david@example.com")
                    .team("Backend").jiraAccountId("jira-david-004").build());

            // Create sample bugs
            List<Object[]> samples = List.of(
                new Object[]{"NullPointerException on user login",
                    "When a user tries to log in with an account that has no profile image set, " +
                    "a NullPointerException is thrown in UserService.getProfileImage().",
                    Bug.Priority.CRITICAL, Bug.Status.OPEN, alice, "BUG-1001"},
                new Object[]{"Dashboard loads slowly for large datasets",
                    "The dashboard takes over 10 seconds to load when there are more than 500 bugs. " +
                    "The query fetches all records without pagination.",
                    Bug.Priority.HIGH, Bug.Status.IN_PROGRESS, bob, "BUG-1002"},
                new Object[]{"Email notifications not sent after assignment",
                    "After assigning a bug to a developer, the email notification is not dispatched. " +
                    "The SMTP logs show no outgoing connections.",
                    Bug.Priority.MEDIUM, Bug.Status.OPEN, null, "BUG-1003"},
                new Object[]{"CSS layout broken on mobile screens",
                    "The bug list table overflows horizontally on screens smaller than 480px, " +
                    "making the Actions column inaccessible.",
                    Bug.Priority.LOW, Bug.Status.RESOLVED, bob, "BUG-1004"},
                new Object[]{"Jira ticket not created on bug creation",
                    "When a new bug is submitted through the API, the Jira ticket creation step " +
                    "silently fails. The bug is saved but jira_ticket_id remains null.",
                    Bug.Priority.HIGH, Bug.Status.OPEN, carol, "BUG-1005"},
                new Object[]{"Race condition in concurrent bug updates",
                    "When two users update the same bug status simultaneously, one update is silently " +
                    "lost. No optimistic locking is in place.",
                    Bug.Priority.HIGH, Bug.Status.OPEN, alice, "BUG-1006"},
                new Object[]{"SQL query timeout on report generation",
                    "Generating the monthly bug report times out after 30s for datasets larger than " +
                    "10,000 rows. The query has no indexes on created_at.",
                    Bug.Priority.MEDIUM, Bug.Status.IN_PROGRESS, carol, "BUG-1007"}
            );

            for (Object[] s : samples) {
                String title       = (String) s[0];
                String description = (String) s[1];
                Bug.Priority priority = (Bug.Priority) s[2];
                Bug.Status status    = (Bug.Status) s[3];
                Developer dev        = (Developer) s[4];
                String jiraId        = (String) s[5];

                Bug bug = Bug.builder()
                        .title(title)
                        .description(description)
                        .priority(priority)
                        .status(status)
                        .assignedDeveloper(dev)
                        .jiraTicketId(jiraId)
                        .jiraTicketUrl("https://your-domain.atlassian.net/browse/" + jiraId)
                        .aiSuggestion(aiService.generateSuggestion(title, description))
                        .build();
                bugRepo.save(bug);
            }

            log.info("Seeded {} developers and {} bugs.", developerRepo.count(), bugRepo.count());
        };
    }
}
