package info.tomacla.biketeam.domain;

import info.tomacla.biketeam.domain.team.SearchTeamSpecification;
import info.tomacla.biketeam.domain.team.Team;
import info.tomacla.biketeam.domain.team.TeamRepository;
import info.tomacla.biketeam.domain.user.User;
import info.tomacla.biketeam.domain.user.UserRepository;
import info.tomacla.biketeam.domain.userrole.Role;
import info.tomacla.biketeam.domain.userrole.UserRole;
import info.tomacla.biketeam.domain.userrole.UserRoleRepository;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Team.roles et User.roles charges d'avance tous les deux parcouraient tout le graphe
 * groupes / utilisateurs, a raison d'une requete par utilisateur.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
public class RolesFetchTest extends AbstractDBTest {

    private static final int USERS = 30;

    @Autowired
    private TeamRepository teamRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserRoleRepository userRoleRepository;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    private String userId;

    @BeforeAll
    public void createGraph() {
        final Team first = createTeam("rolesfetch-1");
        final Team second = createTeam("rolesfetch-2");
        final List<User> users = new ArrayList<>();
        for (int i = 0; i < USERS; i++) {
            final User user = new User();
            user.setStravaId(880000L + i);
            user.setFirstName("foo");
            user.setLastName("bar");
            users.add(userRepository.save(user));
        }
        users.forEach(user -> userRoleRepository.save(new UserRole(first, user, Role.MEMBER)));
        userRoleRepository.save(new UserRole(second, users.get(0), Role.ADMIN));
        userId = users.get(0).getId();
    }

    @Test
    public void loadingATeamDoesNotLoadEveryMemberOneByOne() {
        final Statistics statistics = statistics();

        final Team team = teamRepository.findById("rolesfetch-1").orElseThrow();

        assertEquals(USERS, team.getRoles().size());
        assertTrue(team.isMember(userRepository.findById(userId).orElseThrow()));
        assertTrue(statistics.getPrepareStatementCount() < 10, "requetes : " + statistics.getPrepareStatementCount());
    }

    @Test
    public void listingTeamsDoesNotDependOnTheNumberOfUsers() {
        final Statistics statistics = statistics();

        final int teams = teamRepository.findAll(SearchTeamSpecification.all()).size();

        assertTrue(statistics.getPrepareStatementCount() <= 1 + 5L * teams,
                "requetes : " + statistics.getPrepareStatementCount() + " pour " + teams + " groupes");
    }

    /** La connexion construit les autorites hors session JPA : les roles doivent rester lisibles. */
    @Test
    public void rolesOfAUserAreReadableOutsideASession() {
        final User user = userRepository.findById(userId).orElseThrow();

        assertEquals(List.of("rolesfetch-1", "rolesfetch-2"), user.getRoles().stream()
                .map(role -> role.getTeam().getId()).sorted().collect(Collectors.toList()));
    }

    /** ensureAuthTokenSeed enregistre un compte detache avant la lecture des roles. */
    @Test
    public void savingADetachedUserKeepsItsRoles() {
        final User user = userRepository.findById(userId).orElseThrow();
        user.setCity("Rennes");
        final User saved = userRepository.save(user);

        assertEquals(2, saved.getRoles().size());
        assertEquals(2, userRepository.findById(userId).orElseThrow().getRoles().size());
    }

    private Statistics statistics() {
        final Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
        statistics.clear();
        return statistics;
    }

    private Team createTeam(String id) {
        final Team team = new Team();
        team.setId(id);
        team.setCity("City");
        team.getDescription().setDescription("Description");
        team.setName("Test");
        return teamRepository.save(team);
    }

}
