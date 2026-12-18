package edu.sst.campusequipmentlending.repository;

import edu.sst.campusequipmentlending.entity.EquipmentItem;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EquipmentItemRepository extends JpaRepository<EquipmentItem, Long> {

    @Query("""
            select distinct i from EquipmentItem i
            join i.categories category
            where lower(category) = lower(:tag)
            order by i.id
            """)
    List<EquipmentItem> findDistinctByTag(@Param("tag") String tag);

    @Query("select i from EquipmentItem i where i.owner.id = :ownerId order by i.id")
    List<EquipmentItem> findByOwner_Id(@Param("ownerId") Long ownerId);
}
