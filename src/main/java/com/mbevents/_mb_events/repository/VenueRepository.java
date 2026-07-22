package com.mbevents._mb_events.repository;

import com.mbevents._mb_events.entity.Venue;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface VenueRepository extends JpaRepository<Venue, UUID> {

    List<Venue> findByCityIgnoreCase(String city);
}
