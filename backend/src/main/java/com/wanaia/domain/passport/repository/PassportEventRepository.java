package com.wanaia.domain.passport.repository;

import com.wanaia.domain.passport.model.EventVisibility;
import com.wanaia.domain.passport.model.PassportEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PassportEventRepository extends JpaRepository<PassportEvent, Long> {
    List<PassportEvent> findByPassportIdOrderByEventDateDesc(Long passportId);
    List<PassportEvent> findByPassportIdAndVisibilityOrderByEventDateDesc(Long passportId, EventVisibility visibility);
    List<PassportEvent> findByPassportIdAndVisibilityInOrderByEventDateDesc(Long passportId, List<EventVisibility> visibilities);
}
