package edu.sst.campusequipmentlending.repository;

import edu.sst.campusequipmentlending.entity.LendingDeskProfile;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LendingDeskProfileRepository extends JpaRepository<LendingDeskProfile, Long> {

    Optional<LendingDeskProfile> findByEmailIgnoreCase(String email);

    @Query("""
            select distinct p from LendingDeskProfile p
            join p.supportedCategories category
            where lower(category) = lower(:tag)
            order by p.id
            """)
    List<LendingDeskProfile> findDistinctByTag(@Param("tag") String tag);
}
