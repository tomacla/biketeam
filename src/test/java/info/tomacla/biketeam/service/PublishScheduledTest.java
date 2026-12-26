package info.tomacla.biketeam.service;

import info.tomacla.biketeam.common.amqp.Exchanges;
import info.tomacla.biketeam.common.data.PublishedStatus;
import info.tomacla.biketeam.domain.publication.Publication;
import info.tomacla.biketeam.domain.publication.PublicationRepository;
import info.tomacla.biketeam.domain.publication.SearchPublicationSpecification;
import info.tomacla.biketeam.domain.ride.Ride;
import info.tomacla.biketeam.domain.ride.RideRepository;
import info.tomacla.biketeam.domain.ride.SearchRideSpecification;
import info.tomacla.biketeam.domain.trip.SearchTripSpecification;
import info.tomacla.biketeam.domain.trip.Trip;
import info.tomacla.biketeam.domain.trip.TripRepository;
import info.tomacla.biketeam.service.amqp.BrokerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** Taches de publication, executees chaque minute : elles ne doivent pas charger tous les groupes. */
public class PublishScheduledTest {

    private final TeamService teamService = mock(TeamService.class);
    private final BrokerService brokerService = mock(BrokerService.class);

    @BeforeEach
    void setUp() {
        when(teamService.isActive("actif")).thenReturn(true);
        when(teamService.isActive("supprime")).thenReturn(false);
    }

    @Test
    void ridesOfActiveTeamsArePublished() {
        final RideRepository repository = mock(RideRepository.class);
        final Ride active = ride("actif");
        final Ride deleted = ride("supprime");
        when(repository.findAll(any(SearchRideSpecification.class))).thenReturn(List.of(active, deleted));

        new RideService(null, repository, teamService, brokerService, null).publishRides();

        assertEquals(PublishedStatus.PUBLISHED, active.getPublishedStatus());
        assertEquals(PublishedStatus.UNPUBLISHED, deleted.getPublishedStatus());
        verify(brokerService, times(1)).sendToBroker(eq(Exchanges.PUBLISH_RIDE), any());
        verify(teamService, never()).list();
    }

    @Test
    void tripsOfActiveTeamsArePublished() {
        final TripRepository repository = mock(TripRepository.class);
        final Trip active = trip("actif");
        final Trip deleted = trip("supprime");
        when(repository.findAll(any(SearchTripSpecification.class))).thenReturn(List.of(active, deleted));

        new TripService(null, repository, teamService, brokerService, null).publishTrips();

        assertEquals(PublishedStatus.PUBLISHED, active.getPublishedStatus());
        assertEquals(PublishedStatus.UNPUBLISHED, deleted.getPublishedStatus());
        verify(brokerService, times(1)).sendToBroker(eq(Exchanges.PUBLISH_TRIP), any());
        verify(teamService, never()).list();
    }

    @Test
    void publicationsOfActiveTeamsArePublished() {
        final PublicationRepository repository = mock(PublicationRepository.class);
        final Publication active = publication("actif");
        final Publication deleted = publication("supprime");
        when(repository.findAll(any(SearchPublicationSpecification.class))).thenReturn(List.of(active, deleted));

        new PublicationService(repository, teamService, null, brokerService, null).publishPublications();

        assertEquals(PublishedStatus.PUBLISHED, active.getPublishedStatus());
        assertEquals(PublishedStatus.UNPUBLISHED, deleted.getPublishedStatus());
        verify(brokerService, times(1)).sendToBroker(eq(Exchanges.PUBLISH_PUBLICATION), any());
        verify(teamService, never()).list();
    }

    private Ride ride(String teamId) {
        final Ride ride = new Ride();
        ride.setTeamId(teamId);
        ride.setListedInFeed(true);
        ride.setPublishedStatus(PublishedStatus.UNPUBLISHED);
        return ride;
    }

    private Trip trip(String teamId) {
        final Trip trip = new Trip();
        trip.setTeamId(teamId);
        trip.setListedInFeed(true);
        trip.setPublishedStatus(PublishedStatus.UNPUBLISHED);
        return trip;
    }

    private Publication publication(String teamId) {
        final Publication publication = new Publication();
        publication.setTeamId(teamId);
        publication.setPublishedStatus(PublishedStatus.UNPUBLISHED);
        return publication;
    }

}
