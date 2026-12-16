package info.tomacla.biketeam.web.closure;

import info.tomacla.biketeam.domain.team.PedalonsState;
import info.tomacla.biketeam.domain.team.Team;
import info.tomacla.biketeam.domain.user.User;
import info.tomacla.biketeam.domain.userrole.Role;
import info.tomacla.biketeam.domain.userrole.UserRole;
import info.tomacla.biketeam.security.completion.AccountCompletionService;
import info.tomacla.biketeam.security.passkey.PasskeySuggestionService;
import info.tomacla.biketeam.service.NotificationService;
import info.tomacla.biketeam.service.SiteClosure;
import info.tomacla.biketeam.service.TeamService;
import info.tomacla.biketeam.service.UserService;
import info.tomacla.biketeam.service.pedalons.PedalonsProperties;
import info.tomacla.biketeam.service.url.UrlService;
import info.tomacla.biketeam.web.ControllerTestSupport;
import info.tomacla.biketeam.web.pedalons.PedalonsModelAdvice;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.view.freemarker.FreeMarkerConfigurer;
import org.springframework.web.servlet.view.freemarker.FreeMarkerView;

import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Rendu reel de la page /fermeture et du bandeau de fermeture : le bandeau ne doit apparaitre
 * qu'aux administrateurs d'un groupe qui n'a pas bascule vers Pedalons.
 */
public class SiteClosureTemplateTest {

    private static final String BANNER = "id=\"closure-banner\"";

    private TeamService teamService;
    private UserService userService;
    private PedalonsProperties pedalonsProperties;
    private User user;

    @BeforeEach
    public void setUp() {
        teamService = mock(TeamService.class);
        userService = mock(UserService.class);
        pedalonsProperties = mock(PedalonsProperties.class);
        when(pedalonsProperties.isEnabled()).thenReturn(true);
        when(pedalonsProperties.getUrl()).thenReturn("https://www.pedalons.fr");

        user = new User();
        user.setId("user-1");
        user.setFirstName("Ada");
        user.setLastName("Lovelace");
        when(userService.get("user-1")).thenReturn(Optional.of(user));
    }

    private MockMvc mockMvc(String closureDate) throws Exception {

        SiteClosure siteClosure = new SiteClosure(closureDate);

        SiteClosureController controller = new SiteClosureController();
        ReflectionTestUtils.setField(controller, "siteClosure", siteClosure);
        ReflectionTestUtils.setField(controller, "pedalonsProperties", pedalonsProperties);
        ReflectionTestUtils.setField(controller, "contactEmail", "contact@example.org");
        ReflectionTestUtils.setField(controller, "teamService", teamService);
        ReflectionTestUtils.setField(controller, "userService", userService);
        ReflectionTestUtils.setField(controller, "notificationService", mock(NotificationService.class));
        ReflectionTestUtils.setField(controller, "passkeySuggestionService", mock(PasskeySuggestionService.class));
        ReflectionTestUtils.setField(controller, "accountCompletionService", mock(AccountCompletionService.class));
        ReflectionTestUtils.setField(controller, "siteName", "BikeTeam");
        UrlService urlService = mock(UrlService.class);
        when(urlService.getSiteUrl()).thenReturn("http://localhost:8080");
        ReflectionTestUtils.setField(controller, "urlService", urlService);

        SiteClosureModelAdvice closureAdvice = new SiteClosureModelAdvice();
        ReflectionTestUtils.setField(closureAdvice, "siteClosure", siteClosure);
        PedalonsModelAdvice pedalonsAdvice = new PedalonsModelAdvice();
        ReflectionTestUtils.setField(pedalonsAdvice, "pedalonsProperties", pedalonsProperties);

        FreeMarkerConfigurer configurer = new FreeMarkerConfigurer();
        configurer.setTemplateLoaderPath("classpath:/templates/");
        configurer.setDefaultEncoding("UTF-8");
        configurer.afterPropertiesSet();

        return MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(closureAdvice, pedalonsAdvice)
                .setViewResolvers((viewName, locale) -> {
                    FreeMarkerView view = new FreeMarkerView();
                    view.setUrl(viewName + ".ftlh");
                    view.setConfiguration(configurer.getConfiguration());
                    view.setContentType("text/html;charset=UTF-8");
                    view.setExposeSpringMacroHelpers(true);
                    view.setApplicationContext(new org.springframework.web.context.support.StaticWebApplicationContext() {{
                        setServletContext(new org.springframework.mock.web.MockServletContext());
                        refresh();
                    }});
                    return view;
                })
                .build();
    }

    private Team team(String id, String name, Role role, PedalonsState state) {
        Team team = new Team();
        team.setId(id);
        team.setName(name);
        team.setPedalonsState(state);
        user.getRoles().add(new UserRole(team, user, role));
        return team;
    }

    @Test
    public void testNotFoundWithoutClosureDate() throws Exception {
        mockMvc("").perform(get("/fermeture")).andExpect(status().isNotFound());
    }

    @Test
    public void testAnonymousReadsThePageWithoutBanner() throws Exception {
        mockMvc("2027-06-09").perform(get("/fermeture"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("BikeTeam ferme le 9 juin 2027")))
                .andExpect(content().string(containsString("https://www.pedalons.fr")))
                .andExpect(content().string(containsString("mailto:contact@example.org")))
                .andExpect(content().string(containsString("Ne pas migrer : exporter les données du groupe")))
                .andExpect(content().string(not(containsString("Vos groupes à"))))
                .andExpect(content().string(not(containsString(BANNER))));
    }

    @Test
    public void testAdminSeesBannerAndItsTeamsToMigrate() throws Exception {
        Team admin = team("n-peloton", "N'Peloton", Role.ADMIN, null);
        Team member = team("autre", "Simple membre", Role.MEMBER, null);
        Team migrated = team("parti", "Deja parti", Role.ADMIN, PedalonsState.MIGRATED);
        when(teamService.getUserTeams(user)).thenReturn(List.of(admin, member, migrated));

        mockMvc("2027-06-09").perform(get("/fermeture").principal(ControllerTestSupport.authentication(user)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(BANNER)))
                .andExpect(content().string(containsString("ou exportez ses données avant cette date")))
                .andExpect(content().string(containsString("Vos groupes à migrer ou à exporter")))
                // nom echappe : la page est en output_format HTML
                .andExpect(content().string(containsString("N&#39;Peloton")))
                .andExpect(content().string(containsString("/n-peloton/admin/pedalons")))
                .andExpect(content().string(containsString("/n-peloton/admin/export")))
                .andExpect(content().string(not(containsString("/autre/admin"))))
                .andExpect(content().string(not(containsString("/parti/admin"))));
    }

    @Test
    public void testMemberAndAdminOfMigratedTeamGetNoBanner() throws Exception {
        Team member = team("autre", "Simple membre", Role.MEMBER, null);
        Team migrated = team("parti", "Deja parti", Role.ADMIN, PedalonsState.MIGRATED);
        when(teamService.getUserTeams(user)).thenReturn(List.of(member, migrated));

        mockMvc("2027-06-09").perform(get("/fermeture").principal(ControllerTestSupport.authentication(user)))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString(BANNER))))
                .andExpect(content().string(not(containsString("Vos groupes à"))));
    }

    @Test
    public void testWithoutPedalonsThePageOnlyOffersTheExport() throws Exception {
        when(pedalonsProperties.isEnabled()).thenReturn(false);
        Team admin = team("n-peloton", "N'Peloton", Role.ADMIN, null);
        when(teamService.getUserTeams(user)).thenReturn(List.of(admin));

        mockMvc("2027-06-09").perform(get("/fermeture").principal(ControllerTestSupport.authentication(user)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(BANNER)))
                .andExpect(content().string(containsString("Exportez les données de votre groupe")))
                .andExpect(content().string(containsString("Vos groupes à exporter")))
                .andExpect(content().string(containsString("/n-peloton/admin/export")))
                .andExpect(content().string(not(containsString("Pédalons"))));
    }

}
