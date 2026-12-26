package info.tomacla.biketeam.domain.ride;

import info.tomacla.biketeam.common.data.PublishedStatus;
import info.tomacla.biketeam.domain.AbstractDBTest;
import info.tomacla.biketeam.domain.team.Team;
import info.tomacla.biketeam.domain.team.TeamRepository;
import info.tomacla.biketeam.domain.user.User;
import info.tomacla.biketeam.domain.user.UserRepository;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
public class RideTest extends AbstractDBTest {

    @Autowired
    private TeamRepository teamRepository;

    @Autowired
    private RideRepository rideRepository;

    @Autowired
    private UserRepository userRepository;

    @Test
    public void rideTest() {

        List<Ride> rides = rideRepository.findAll(new SearchRideSpecification(
                false, null, null, null, null, Set.of("ridetest-team"), PublishedStatus.PUBLISHED,
                null, ZonedDateTime.now(), null, null
        ));

        assertEquals(0, rides.size());

        User u1 = createUser(2343L);
        User u2 = createUser(2345L);

        Ride r1 = createRide(ZonedDateTime.now().minus(1, ChronoUnit.DAYS), PublishedStatus.PUBLISHED, Set.of(u1));
        Ride r2 = createRide(ZonedDateTime.now().minus(1, ChronoUnit.DAYS), PublishedStatus.UNPUBLISHED, Set.of(u2));
        Ride r3 = createRide(ZonedDateTime.now().plus(1, ChronoUnit.DAYS), PublishedStatus.PUBLISHED, new HashSet<>());
        Ride r4 = createRide(ZonedDateTime.now().minus(1, ChronoUnit.DAYS), PublishedStatus.PUBLISHED, Set.of(u1, u2));
        Ride r5 = createRide(ZonedDateTime.now().minus(1, ChronoUnit.DAYS), PublishedStatus.PUBLISHED, Set.of(u1));

        rides = rideRepository.findAll(new SearchRideSpecification(
                false, null, null, null, null, Set.of("ridetest-team"), PublishedStatus.PUBLISHED,
                null, ZonedDateTime.now(), null, null
        ));

        assertEquals(3, rides.size());

        List<Ride> rides2 = rideRepository.findAll(new SearchRideSpecification(
                false, null, null, null, u1, Set.of("ridetest-team"), PublishedStatus.PUBLISHED,
                null, null, ZonedDateTime.now().minus(1, ChronoUnit.DAYS).toLocalDate(), null
        ));

        assertEquals(3, rides2.size());

        List<Ride> rides3 = rideRepository.findAll(new SearchRideSpecification(
                false, null, null, null, u2, Set.of("ridetest-team"), PublishedStatus.PUBLISHED,
                null, null, ZonedDateTime.now().minus(1, ChronoUnit.DAYS).toLocalDate(), null
        ));

        assertEquals(1, rides3.size());

        r1.setDeletion(true);
        rideRepository.save(r1);

        rides = rideRepository.findAll(new SearchRideSpecification(
                false, null, null, null, null, Set.of("ridetest-team"), PublishedStatus.PUBLISHED,
                null, ZonedDateTime.now(), null, null
        ));

        assertEquals(2, rides.size());


    }

    /** La publication planifiee compare des instants : le fuseau dans lequel "maintenant" est exprime ne compte pas. */
    @Test
    public void publishedDateIsComparedAsAnInstant() {
        final ZonedDateTime now = ZonedDateTime.now(ZoneId.of("UTC"));
        final Ride due = createRide(now.minusMinutes(10), PublishedStatus.UNPUBLISHED, new HashSet<>());
        final Ride later = createRide(now.plusMinutes(10).withZoneSameInstant(ZoneId.of("Pacific/Auckland")), PublishedStatus.UNPUBLISHED, new HashSet<>());

        for (String zone : List.of("UTC", "Europe/Paris", "Pacific/Auckland", "America/Los_Angeles")) {
            final List<String> found = rideRepository.findAll(new SearchRideSpecification(
                    false, null, null, null, null, null, PublishedStatus.UNPUBLISHED,
                    null, now.withZoneSameInstant(ZoneId.of(zone)), null, null
            )).stream().map(Ride::getId).toList();
            assertTrue(found.contains(due.getId()), zone);
            assertFalse(found.contains(later.getId()), zone);
        }

        rideRepository.delete(due);
        rideRepository.delete(later);
    }

    private Ride createRide(ZonedDateTime publishedAt, PublishedStatus status, Set<User> participants) {
        Ride ride = new Ride();
        ride.setTeamId("ridetest-team");
        ride.setTitle("test-ride");
        ride.setListedInFeed(true);
        ride.setDate(LocalDate.now());
        ride.setDescription("description");
        ride.setType(RideType.REGULAR);
        ride.setPublishedAt(publishedAt);
        ride.setPublishedStatus(status);

        RideGroup rr = new RideGroup();
        rr.setName("G1");
        rr.setRide(ride);
        rr.setMeetingTime(LocalTime.MIDNIGHT);
        rr.setParticipants(participants);
        ride.addGroup(rr);

        rideRepository.save(ride);
        return ride;
    }

    @BeforeAll
    public void createTeam() {
        final Team team = new Team();
        team.setId("ridetest-team");
        team.setCity("City");
        team.getDescription().setDescription("Description");
        team.setName("Test");
        teamRepository.save(team);
    }

    private User createUser(Long stravaId) {
        User user = new User();
        user.setEmail("foo" + stravaId + "@bar.com");
        user.setStravaId(stravaId);
        user.setFirstName("foo");
        user.setLastName("bar");
        userRepository.save(user);
        return user;
    }

}
